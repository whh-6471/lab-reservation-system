package com.campus.lab.service;

import com.campus.lab.common.ApiException;
import com.campus.lab.common.BizException;
import com.campus.lab.common.BusinessException;
import com.campus.lab.common.LoginUser;
import com.campus.lab.common.ReservationStatus;
import com.campus.lab.common.Role;
import com.campus.lab.entity.AuditRecord;
import com.campus.lab.entity.Lab;
import com.campus.lab.entity.Reservation;
import com.campus.lab.entity.User;
import com.campus.lab.form.AuditForm;
import com.campus.lab.form.ReservationForm;
import com.campus.lab.repository.AuditRecordRepository;
import com.campus.lab.repository.LabRepository;
import com.campus.lab.repository.ReservationRepository;
import com.campus.lab.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 预约全流程业务：提交、查询、审核、取消、过期
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final LabRepository labRepository;
    private final UserRepository userRepository;
    private final AuditRecordRepository auditRecordRepository;
    private final SystemConfigService systemConfigService;
    private final AuditLogService auditLogService;

    /**
     * 提交预约，提交后状态为待审核
     */
    @Transactional
    public Long create(ReservationForm form, LoginUser loginUser) {
        // 管理端、教师端均不得参与预约；页面和 API 两条入口都在 Service 再兜底一次
        if (!Role.STUDENT.equals(loginUser.getRole())) {
            throw new BusinessException("仅学生可以提交预约");
        }
        // 先锁实验室行，保证同一实验室的并发提交串行执行，冲突检测才可靠
        Lab lab = labRepository.findByIdForUpdate(form.getLabId())
                .orElseThrow(() -> new BusinessException("实验室不存在"));
        if (!lab.isAvailable()) {
            throw new BusinessException("该实验室当前" + lab.getStatusText() + "，暂不可预约");
        }
        var config = systemConfigService.get();
        LocalDate date = form.getReservationDate();
        LocalDate today = LocalDate.now();
        if (date.isBefore(today)) {
            throw new BusinessException("预约日期不能早于今天");
        }
        if (date.isAfter(today.plusDays(config.getAdvanceDays()))) {
            throw new BusinessException("最多只能提前 " + config.getAdvanceDays() + " 天预约");
        }
        LocalTime start = form.getStartTime();
        LocalTime end = form.getEndTime();
        if (end.isBefore(start) || end.equals(start)) {
            throw new BusinessException("结束时间必须晚于开始时间");
        }
        if (start.isBefore(lab.getOpenStart()) || end.isAfter(lab.getOpenEnd())) {
            throw new BusinessException("预约时段需在实验室开放时间 " + lab.getOpenRangeText() + " 内");
        }
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes > config.getMaxDurationHours() * 60L) {
            throw new BusinessException("单次预约时长不能超过 " + config.getMaxDurationHours() + " 小时");
        }
        if (date.equals(today) && !start.isAfter(LocalTime.now())) {
            throw new BusinessException("该时段已经开始，请选择更晚的时段");
        }
        if (form.getParticipantCount() > lab.getCapacity()) {
            throw new BusinessException("参与人数超过实验室容量（" + lab.getCapacity() + " 人）");
        }
        if (reservationRepository.countConflict(lab.getId(), date, start, end) > 0) {
            throw new ApiException(40901, "该时段已被预约，请选择其他时段");
        }
        User applicant = userRepository.findById(loginUser.getId())
                .orElseThrow(() -> new BusinessException("登录信息已失效，请重新登录"));

        Reservation reservation = new Reservation();
        reservation.setLabId(lab.getId());
        reservation.setApplicantId(applicant.getId());
        reservation.setApplicantName(applicant.getRealName());
        reservation.setApplicantRole(applicant.getRole());
        reservation.setReservationDate(date);
        reservation.setStartTime(start);
        reservation.setEndTime(end);
        reservation.setTitle(form.getTitle().trim());
        reservation.setPurpose(form.getPurpose().trim());
        reservation.setParticipantCount(form.getParticipantCount());
        reservation.setRemark(form.getRemark());
        reservation.setStatus(ReservationStatus.PENDING);

        // 自动审批只在全部业务校验通过后执行；冲突、容量、开放时间、角色等规则均不绕过。
        boolean autoApprove = config.isAutoApproveEnabled();
        if (autoApprove) {
            LocalDateTime approvedAt = LocalDateTime.now();
            reservation.setStatus(ReservationStatus.APPROVED);
            reservation.setAuditUserId(0L);
            reservation.setAuditUserName("系统自动审批");
            reservation.setAuditTime(approvedAt);
        }
        reservationRepository.save(reservation);

        if (autoApprove) {
            AuditRecord record = new AuditRecord();
            record.setReservationId(reservation.getId());
            record.setAuditorId(0L);
            record.setAuditorName("系统自动审批");
            record.setAction("APPROVE");
            record.setReason("符合当前自动审批规则");
            auditRecordRepository.save(record);
            auditLogService.record(null, AuditLogService.ACTION_RESERVATION_AUTO_APPROVE,
                    AuditLogService.TARGET_RESERVATION, reservation.getId(),
                    "autoApprove=true,from=PENDING,to=" + ReservationStatus.APPROVED);
        }

        log.info("预约提交成功 reservationId={} applicantId={} labId={} status={} autoApprove={}",
                reservation.getId(), applicant.getId(), lab.getId(), reservation.getStatus(), autoApprove);
        return reservation.getId();
    }

    public Page<Reservation> myPage(LoginUser user, String status, Long labId, String keyword,
                                    LocalDate date, int pageNo, int size) {
        Page<Reservation> page = reservationRepository.findAll(
                buildSpec(user.getId(), null, status, labId, keyword, date),
                PageRequest.of(pageNo, size, Sort.by(Sort.Order.desc("createTime"), Sort.Order.desc("id"))));
        fillLabNames(page.getContent());
        return page;
    }

    public Page<Reservation> allPage(String status, Long labId, String keyword, LocalDate date,
                                     int pageNo, int size) {
        Page<Reservation> page = reservationRepository.findAll(
                buildSpec(null, null, status, labId, keyword, date),
                PageRequest.of(pageNo, size, Sort.by(Sort.Order.desc("createTime"), Sort.Order.desc("id"))));
        fillLabNames(page.getContent());
        return page;
    }

    public Page<Reservation> auditedPage(LoginUser teacher, String status, Long labId, String keyword,
                                         LocalDate date, int pageNo, int size) {
        Page<Reservation> page = reservationRepository.findAll(
                buildSpec(null, teacher.getId(), status, labId, keyword, date),
                PageRequest.of(pageNo, size, Sort.by(Sort.Order.desc("auditTime"), Sort.Order.desc("id"))));
        fillLabNames(page.getContent());
        return page;
    }

    private Specification<Reservation> buildSpec(Long applicantId, Long auditorId, String status,
                                                 Long labId, String keyword, LocalDate date) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (applicantId != null) {
                predicates.add(cb.equal(root.get("applicantId"), applicantId));
            }
            if (auditorId != null) {
                predicates.add(cb.equal(root.get("auditUserId"), auditorId));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (labId != null) {
                predicates.add(cb.equal(root.get("labId"), labId));
            }
            if (date != null) {
                predicates.add(cb.equal(root.get("reservationDate"), date));
            }
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("applicantName")), like),
                        cb.like(cb.lower(root.get("purpose")), like)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public Reservation get(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("预约记录不存在"));
    }

    public Optional<Reservation> find(Long id) {
        return reservationRepository.findById(id);
    }

    /**
     * 数据权限：学生只能查看自己的预约，教师和管理员可以查看全部。
     */
    public Reservation getVisible(Long id, LoginUser currentUser) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ApiException(40401, "预约记录不存在"));
        boolean staff = Role.ADMIN.equals(currentUser.getRole())
                || Role.TEACHER.equals(currentUser.getRole());
        if (!staff && !Objects.equals(reservation.getApplicantId(), currentUser.getId())) {
            log.warn("权限被拒绝 userId={} username={} role={} reservationId={} reason=DATA_OWNERSHIP_VIEW",
                    currentUser.getId(), currentUser.getUsername(), currentUser.getRole(), id);
            throw new BizException(403, 1003, "无权查看该预约记录");
        }
        // 详情页需要实验室名称和位置；列表分页会统一填充，单条详情单独补齐
        fillLabNames(List.of(reservation));
        return reservation;
    }

    /**
     * 详情页“是否可取消”标记，只根据当前用户和预约状态计算，不做权限放行。
     */
    public boolean canCancel(Reservation reservation, Long currentUserId) {
        boolean cancellableStatus = ReservationStatus.PENDING.equals(reservation.getStatus())
                || ReservationStatus.APPROVED.equals(reservation.getStatus());
        return cancellableStatus
                && Objects.equals(reservation.getApplicantId(), currentUserId)
                && !reservation.isStarted();
    }

    /**
     * 教师审核：通过或驳回，已审核的预约不可重复审核
     */
    @Transactional
    public void audit(Long id, LoginUser auditor, AuditForm form) {
        String action = form.getAction();
        if (!"APPROVE".equals(action) && !"REJECT".equals(action)) {
            throw new BusinessException("审核操作不合法");
        }
        if ("REJECT".equals(action) && (form.getReason() == null || form.getReason().isBlank())) {
            throw new BusinessException("驳回预约必须填写驳回理由");
        }
        Reservation reservation = get(id);
        if (!ReservationStatus.PENDING.equals(reservation.getStatus())) {
            throw new ApiException(40901, "该预约已审核，不能重复审核");
        }
        // 审核人姓名以库中数据为准，接口调用方可能只带 id
        User auditorUser = userRepository.findById(auditor.getId())
                .orElseThrow(() -> new BusinessException("登录信息已失效，请重新登录"));
        String nextStatus = "APPROVE".equals(action)
                ? ReservationStatus.APPROVED : ReservationStatus.REJECTED;
        int updated = reservationRepository.auditReservation(id, nextStatus, auditorUser.getId(),
                auditorUser.getRealName(), LocalDateTime.now(),
                "REJECT".equals(action) ? form.getReason().trim() : null);
        if (updated == 0) {
            throw new ApiException(40901, "该预约已被其他教师审核，请刷新页面");
        }
        AuditRecord record = new AuditRecord();
        record.setReservationId(id);
        record.setAuditorId(auditorUser.getId());
        record.setAuditorName(auditorUser.getRealName());
        record.setAction(action);
        record.setReason("REJECT".equals(action) ? form.getReason().trim() : null);
        auditRecordRepository.save(record);
        auditLogService.record(auditor, AuditLogService.ACTION_RESERVATION_AUDIT,
                AuditLogService.TARGET_RESERVATION, id,
                "action=" + action + ",from=PENDING,to=" + nextStatus);
        log.info("预约审核完成 reservationId={} action={} from=PENDING to={} auditorId={}",
                id, action, nextStatus, auditorUser.getId());
    }

    /**
     * 用户取消自己的预约：仅待审核 / 已通过且尚未开始
     */
    @Transactional
    public void cancel(Long id, LoginUser user, String reason) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ApiException(40401, "预约记录不存在"));
        // 数据权限：申请人与当前登录用户不一致时，统一按 403 / 1003 拒绝
        if (!Objects.equals(reservation.getApplicantId(), user.getId())) {
            log.warn("权限被拒绝 userId={} username={} role={} reservationId={} reason=DATA_OWNERSHIP_CANCEL",
                    user.getId(), user.getUsername(), user.getRole(), id);
            throw new BizException(403, 1003, "只能取消自己的预约");
        }
        if (!ReservationStatus.PENDING.equals(reservation.getStatus())
                && !ReservationStatus.APPROVED.equals(reservation.getStatus())) {
            throw new ApiException(40901, "当前状态的预约不可取消");
        }
        if (!LocalDateTime.of(reservation.getReservationDate(), reservation.getStartTime())
                .isAfter(LocalDateTime.now())) {
            throw new ApiException(40901, "预约已经开始，无法取消");
        }
        String previousStatus = reservation.getStatus();
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setCancelReason(reason == null || reason.isBlank() ? "申请人主动取消" : reason.trim());
        reservationRepository.save(reservation);
        log.info("预约状态变更 reservationId={} from={} to={} operatorId={}",
                id, previousStatus, ReservationStatus.CANCELLED, user.getId());
    }

    /**
     * 管理员强制取消
     */
    @Transactional
    public void forceCancel(Long id, LoginUser operator, String reason) {
        Reservation reservation = get(id);
        if (!ReservationStatus.PENDING.equals(reservation.getStatus())
                && !ReservationStatus.APPROVED.equals(reservation.getStatus())) {
            throw new ApiException(40901, "只能取消待审核或已通过的预约");
        }
        String previousStatus = reservation.getStatus();
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setCancelReason(reason == null || reason.isBlank() ? "管理员强制取消" : reason.trim());
        reservationRepository.save(reservation);
        log.info("预约状态变更 reservationId={} from={} to={} operatorId={} type=FORCE_CANCEL",
                id, previousStatus, ReservationStatus.CANCELLED, operator.getId());
    }

    /**
     * 管理员批量强制取消
     */
    @Transactional
    public int batchCancel(List<Long> ids, LoginUser operator, String reason) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请先勾选需要取消的预约");
        }
        int count = 0;
        for (Long id : ids) {
            Reservation reservation = get(id);
            if (ReservationStatus.PENDING.equals(reservation.getStatus())
                    || ReservationStatus.APPROVED.equals(reservation.getStatus())) {
                String previousStatus = reservation.getStatus();
                reservation.setStatus(ReservationStatus.CANCELLED);
                reservation.setCancelReason(reason == null || reason.isBlank() ? "管理员批量强制取消" : reason.trim());
                reservationRepository.save(reservation);
                count++;
                log.info("预约状态变更 reservationId={} from={} to={} operatorId={} type=BATCH_CANCEL",
                        id, previousStatus, ReservationStatus.CANCELLED, operator.getId());
            }
        }
        if (count == 0) {
            throw new ApiException(40901, "所选预约均不是待审核或已通过状态");
        }
        return count;
    }

    public List<AuditRecord> auditRecords(Long reservationId) {
        return auditRecordRepository.findByReservationIdOrderByCreateTimeDesc(reservationId);
    }

    @Transactional
    public int expireFinished() {
        return reservationRepository.expireFinished();
    }

    public void fillLabNames(List<Reservation> reservations) {
        if (reservations == null || reservations.isEmpty()) {
            return;
        }
        Set<Long> labIds = reservations.stream().map(Reservation::getLabId).collect(Collectors.toSet());
        Map<Long, Lab> labMap = labRepository.findAllById(labIds).stream()
                .collect(Collectors.toMap(Lab::getId, Function.identity()));
        for (Reservation reservation : reservations) {
            Lab lab = labMap.get(reservation.getLabId());
            if (lab != null) {
                reservation.setLabName(lab.getName());
                reservation.setLabLocation(lab.getLocation());
            }
        }
    }
}
