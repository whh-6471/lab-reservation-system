package com.campus.lab.service;

import com.campus.lab.common.ApiException;
import com.campus.lab.entity.Equipment;
import com.campus.lab.entity.Lab;
import com.campus.lab.entity.SystemConfig;
import com.campus.lab.form.AiRecommendForm;
import com.campus.lab.repository.ReservationRepository;
import com.campus.lab.security.AuthenticatedUser;
import com.campus.lab.vo.AiRecommendItemVO;
import com.campus.lab.vo.AiRecommendVO;
import com.campus.lab.vo.ScheduleVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * 实验室推荐：硬过滤和打分完全由 Java 规则完成，大模型只负责把候选结果解释成自然语言。
 * 这样模型不会凭空推荐不存在的实验室，也不会绕过容量、开放时间和冲突检查。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiRecommendService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final LabService labService;
    private final EquipmentService equipmentService;
    private final SystemConfigService systemConfigService;
    private final ReservationRepository reservationRepository;
    private final AiLlmClient llmClient;
    private final AiRateLimitService rateLimitService;

    @Transactional(readOnly = true)
    public AiRecommendVO recommend(AiRecommendForm form, AuthenticatedUser user) {
        rateLimitService.check(user.getId());

        LocalDate today = LocalDate.now();
        LocalDate date = form.getDate();
        SystemConfig config = systemConfigService.get();
        if (date.isBefore(today)) {
            throw new ApiException(40001, "预约日期不能早于今天");
        }
        if (date.isAfter(today.plusDays(config.getAdvanceDays()))) {
            throw new ApiException(40001, "最多只能提前 " + config.getAdvanceDays() + " 天预约");
        }

        LocalTime start = form.getStartTime();
        LocalTime end = form.getEndTime();
        boolean timeGiven = start != null || end != null;
        if (timeGiven && (start == null || end == null)) {
            throw new ApiException(40001, "开始时间和结束时间需同时填写");
        }
        if (timeGiven) {
            if (end.isBefore(start) || end.equals(start)) {
                throw new ApiException(40001, "结束时间必须晚于开始时间");
            }
            if (Duration.between(start, end).toMinutes() > config.getMaxDurationHours() * 60L) {
                throw new ApiException(40001, "单次预约时长不能超过 " + config.getMaxDurationHours() + " 小时");
            }
            if (date.equals(today) && !start.isAfter(LocalTime.now())) {
                throw new ApiException(40001, "该时段已经开始，请选择更晚的时段");
            }
        }

        List<String> keywords = keywords(form.getPreference());
        int participants = form.getParticipantCount();
        List<Candidate> candidates = new ArrayList<>();

        for (Lab lab : labService.listAvailable()) {
            if (lab.getCapacity() < participants) {
                continue;
            }
            if (timeGiven) {
                if (start.isBefore(lab.getOpenStart()) || end.isAfter(lab.getOpenEnd())) {
                    continue;
                }
                if (reservationRepository.countConflict(lab.getId(), date, start, end) > 0) {
                    continue;
                }
            }

            ScheduleVO schedule = labService.schedule(lab.getId(), date);
            List<AiRecommendItemVO.Slot> freeSlots = new ArrayList<>();
            for (ScheduleVO.Slot slot : schedule.getSlots()) {
                if (!slot.isOccupied() && !slot.isEnded()) {
                    freeSlots.add(new AiRecommendItemVO.Slot(
                            slot.getStart().format(TIME), slot.getEnd().format(TIME)));
                }
            }
            if (freeSlots.isEmpty()) {
                continue;
            }

            List<Equipment> equipment = equipmentService.listForLab(lab.getId());
            List<String> matched = matchKeywords(lab, equipment, keywords);
            int score = score(lab, participants, freeSlots.size(), matched, keywords, timeGiven);

            AiRecommendItemVO item = new AiRecommendItemVO();
            item.setLabId(lab.getId());
            item.setCode(lab.getCode());
            item.setName(lab.getName());
            item.setLocation(lab.getLocation());
            item.setCapacity(lab.getCapacity());
            item.setOpenStart(lab.getOpenStart().format(TIME));
            item.setOpenEnd(lab.getOpenEnd().format(TIME));
            item.setScore(score);
            if (timeGiven) {
                // 用户指定了时段时，只提供该时段，避免卡片把其他空闲时段误当成推荐时段
                item.setAvailableSlots(List.of(new AiRecommendItemVO.Slot(
                        start.format(TIME), end.format(TIME))));
            } else {
                item.setAvailableSlots(freeSlots.stream().limit(6).toList());
            }
            item.setReasons(reasons(lab, equipment, matched, keywords, participants,
                    freeSlots.size(), start, end, date));
            candidates.add(new Candidate(item, freeSlots.size()));
        }

        candidates.sort(Comparator.comparingInt((Candidate c) -> c.item().getScore()).reversed()
                .thenComparing(Comparator.comparingInt(Candidate::freeSlotCount).reversed())
                .thenComparing(c -> c.item().getCapacity()));
        List<AiRecommendItemVO> items = candidates.stream().limit(4).map(Candidate::item).toList();

        Optional<String> llmSummary = llmSummary(date, participants, form.getPreference(), items);
        String summary = llmSummary.orElseGet(() -> ruleSummary(items));
        boolean fallback = items.isEmpty() || llmSummary.isEmpty();
        log.info("AI 实验室推荐 userId={} candidates={} llm={}",
                user.getId(), items.size(), llmClient.isAvailable());
        return new AiRecommendVO(summary, fallback, items);
    }

    private List<String> keywords(String preference) {
        if (preference == null || preference.isBlank()) {
            return List.of();
        }
        return Arrays.stream(preference.toLowerCase(Locale.ROOT).split("[\\s,，、;；/|]+"))
                .map(String::trim)
                .filter(token -> !token.isEmpty())
                .distinct()
                .toList();
    }

    private List<String> matchKeywords(Lab lab, List<Equipment> equipment, List<String> keywords) {
        if (keywords.isEmpty()) {
            return List.of();
        }
        String equipmentText = equipment.stream()
                .map(item -> nullToEmpty(item.getName()) + " " + nullToEmpty(item.getCategory())
                        + " " + nullToEmpty(item.getModel()))
                .reduce("", (a, b) -> a + " " + b);
        String haystack = (nullToEmpty(lab.getName()) + " " + nullToEmpty(lab.getLocation())
                + " " + nullToEmpty(lab.getDescription()) + " " + equipmentText)
                .toLowerCase(Locale.ROOT);
        return keywords.stream().filter(haystack::contains).toList();
    }

    private int score(Lab lab, int participants, int freeSlotCount, List<String> matched,
                      List<String> keywords, boolean timeGiven) {
        int availability = timeGiven ? 40 : Math.min(8, freeSlotCount) * 5;
        int capacity = lab.getCapacity() <= participants * 2 ? 20 : 15;
        int equipment;
        if (keywords.isEmpty()) {
            equipment = 20;
        } else if (matched.isEmpty()) {
            equipment = 5;
        } else {
            equipment = Math.min(30, 10 + matched.size() * 5);
        }
        return availability + capacity + equipment + 10;
    }

    private List<String> reasons(Lab lab, List<Equipment> equipment, List<String> matched,
                                 List<String> keywords, int participants, int freeSlotCount,
                                 LocalTime start, LocalTime end, LocalDate date) {
        List<String> reasons = new ArrayList<>();
        reasons.add("可容纳 " + lab.getCapacity() + " 人，适配 " + participants + " 人参与");
        if (start != null && end != null) {
            reasons.add("指定时段 " + start.format(TIME) + "-" + end.format(TIME) + " 可预约");
        } else {
            reasons.add("当日还有 " + freeSlotCount + " 个可预约时段");
        }
        if (keywords.isEmpty()) {
            String equipmentText = equipment.stream().limit(3)
                    .map(Equipment::getName).reduce((a, b) -> a + "、" + b).orElse("暂无设备台账");
            reasons.add("设备：" + equipmentText);
        } else if (matched.isEmpty()) {
            reasons.add("偏好关键词未命中设备台账，建议查看设备明细");
        } else {
            reasons.add("设备匹配：" + String.join("、", matched));
        }
        reasons.add("开放时间 " + lab.getOpenRangeText() + "（" + date + "）");
        return reasons;
    }

    private Optional<String> llmSummary(LocalDate date, int participants, String preference,
                                        List<AiRecommendItemVO> items) {
        if (!llmClient.isAvailable() || items.isEmpty()) {
            return Optional.empty();
        }
        StringBuilder prompt = new StringBuilder();
        prompt.append("请根据以下候选实验室，用 100 字以内总结推荐理由。只能引用已给信息，")
                .append("不得编造实验室、时段或设备，也不得输出表格。\n")
                .append("日期：").append(date).append("；参与人数：").append(participants)
                .append("；偏好：").append(preference == null || preference.isBlank() ? "无" : preference).append('\n');
        for (AiRecommendItemVO item : items) {
            prompt.append("- ").append(item.getName()).append("，位置 ").append(item.getLocation())
                    .append("，容量 ").append(item.getCapacity()).append(" 人，匹配分 ").append(item.getScore())
                    .append("，理由：").append(String.join("；", item.getReasons())).append('\n');
        }
        return llmClient.chat("你是高校实验室推荐助手，回答简洁、诚实、只基于给定候选。", prompt.toString())
                .map(AiLlmClient.LlmAnswer::content);
    }

    private String ruleSummary(List<AiRecommendItemVO> items) {
        if (items.isEmpty()) {
            return "当前条件下没有合适的实验室，请调整日期、人数或时间范围后重试。";
        }
        String names = items.stream().limit(3).map(AiRecommendItemVO::getName)
                .reduce((a, b) -> a + "、" + b).orElse("");
        return "已按容量、可预约时段和设备偏好完成规则筛选，优先推荐：" + names
                + "。可在候选卡片中选择空闲时段后进入预约。";
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private record Candidate(AiRecommendItemVO item, int freeSlotCount) {
    }
}
