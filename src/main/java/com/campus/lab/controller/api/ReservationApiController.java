package com.campus.lab.controller.api;

import com.campus.lab.common.ApiException;
import com.campus.lab.common.ApiGuard;
import com.campus.lab.common.ApiResult;
import com.campus.lab.common.ReservationStatus;
import com.campus.lab.common.Role;
import com.campus.lab.entity.Reservation;
import com.campus.lab.entity.SystemConfig;
import com.campus.lab.form.ReservationForm;
import com.campus.lab.interceptor.TokenInterceptor;
import com.campus.lab.service.LabService;
import com.campus.lab.service.ReservationService;
import com.campus.lab.service.SystemConfigService;
import com.campus.lab.util.Formats;
import com.campus.lab.util.JwtUtil;
import com.campus.lab.vo.AuditRecordVO;
import com.campus.lab.vo.LabVO;
import com.campus.lab.vo.PageVO;
import com.campus.lab.vo.ReservationDetailVO;
import com.campus.lab.vo.ReservationOptionsVO;
import com.campus.lab.vo.ReservationVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 预约提交、我的预约、详情、审核流水、取消
 */
@RestController
@RequestMapping("/api/v1/reservations")
@RequiredArgsConstructor
public class ReservationApiController {

    private final ReservationService reservationService;
    private final LabService labService;
    private final SystemConfigService systemConfigService;

    /** 提交预约：仅学生 */
    @PostMapping
    public ApiResult<CreatedVO> create(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @Valid @RequestBody ReservationForm form) {
        ApiGuard.requireStudent(payload);
        Long id = reservationService.create(form, ApiGuard.asLoginUser(payload));
        return ApiResult.ok(new CreatedVO(id, ReservationStatus.PENDING));
    }

    /** 提交页所需的实验室、规则与可选日期，一次返回 */
    @GetMapping("/options")
    public ApiResult<ReservationOptionsVO> options() {
        SystemConfig config = systemConfigService.get();
        ReservationOptionsVO vo = new ReservationOptionsVO();
        vo.setLabs(labService.listAvailable().stream().map(LabVO::from).toList());

        ReservationOptionsVO.Rules rules = new ReservationOptionsVO.Rules();
        rules.setMaxDurationHours(config.getMaxDurationHours());
        rules.setAdvanceDays(config.getAdvanceDays());
        rules.setBookingRules(config.getBookingRules());
        vo.setRules(rules);

        LocalDate today = LocalDate.now();
        ReservationOptionsVO.DateRange range = new ReservationOptionsVO.DateRange();
        range.setMinDate(today.format(Formats.DATE));
        range.setMaxDate(today.plusDays(config.getAdvanceDays()).format(Formats.DATE));
        vo.setDateRange(range);
        return ApiResult.ok(vo);
    }

    /** 我的预约，只返回当前登录人的记录 */
    @GetMapping("/my")
    public ApiResult<PageVO<ReservationVO>> my(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long labId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int pageNo = ApiGuard.safePage(page);
        int pageSize = ApiGuard.safeSize(size);
        Page<Reservation> data = reservationService.myPage(ApiGuard.asLoginUser(payload), status, labId,
                keyword, ApiGuard.parseDate(date), pageNo, pageSize);
        return ApiResult.ok(toPageVO(data, pageNo, pageSize));
    }

    /** 预约详情：本人、教师、管理员可看 */
    @GetMapping("/{id}")
    public ApiResult<ReservationDetailVO> detail(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @PathVariable Long id) {
        Reservation reservation = visible(id, payload);
        ReservationDetailVO vo = new ReservationDetailVO();
        vo.setReservation(ReservationVO.from(reservation));
        vo.setLab(LabVO.from(labService.get(reservation.getLabId())));
        vo.setAudits(reservationService.auditRecords(id).stream().map(AuditRecordVO::from).toList());
        vo.setCanCancel(canCancel(reservation, payload));
        return ApiResult.ok(vo);
    }

    /** 审核流水，按时间倒序 */
    @GetMapping("/{id}/audits")
    public ApiResult<List<AuditRecordVO>> audits(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @PathVariable Long id) {
        visible(id, payload);
        return ApiResult.ok(reservationService.auditRecords(id).stream().map(AuditRecordVO::from).toList());
    }

    /** 取消预约：仅本人，且未开始 */
    @PostMapping("/{id}/cancel")
    public ApiResult<Void> cancel(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        Reservation reservation = visible(id, payload);
        if (!Objects.equals(reservation.getApplicantId(), payload.userId())) {
            throw new ApiException(40301, "只能取消自己的预约");
        }
        String reason = body == null ? null : body.get("reason");
        reservationService.cancel(id, ApiGuard.asLoginUser(payload), reason);
        return ApiResult.ok(null);
    }

    /** 取可见的预约：不存在 404，非本人且非教师、管理员 403 */
    private Reservation visible(Long id, JwtUtil.TokenPayload payload) {
        Reservation reservation = reservationService.find(id)
                .orElseThrow(() -> new ApiException(40401, "预约记录不存在"));
        boolean staff = Role.ADMIN.equals(payload.role()) || Role.TEACHER.equals(payload.role());
        if (!staff && !Objects.equals(reservation.getApplicantId(), payload.userId())) {
            throw new ApiException(40301, "无权查看该预约记录");
        }
        return reservation;
    }

    private boolean canCancel(Reservation reservation, JwtUtil.TokenPayload payload) {
        boolean cancellableStatus = ReservationStatus.PENDING.equals(reservation.getStatus())
                || ReservationStatus.APPROVED.equals(reservation.getStatus());
        return cancellableStatus
                && Objects.equals(reservation.getApplicantId(), payload.userId())
                && !reservation.isStarted();
    }

    private PageVO<ReservationVO> toPageVO(Page<Reservation> data, int page, int size) {
        return PageVO.of(data.getContent().stream().map(ReservationVO::from).toList(),
                data.getTotalElements(), page, size);
    }

    /** 提交成功的返回体 */
    public record CreatedVO(Long id, String status) {
    }
}
