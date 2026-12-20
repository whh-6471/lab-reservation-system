package com.campus.lab.controller.api;

import com.campus.lab.common.ApiException;
import com.campus.lab.common.ApiGuard;
import com.campus.lab.common.ApiResult;
import com.campus.lab.common.ReservationStatus;
import com.campus.lab.entity.Reservation;
import com.campus.lab.form.AuditForm;
import com.campus.lab.security.AuthenticatedUser;
import com.campus.lab.service.ReservationService;
import com.campus.lab.vo.PageVO;
import com.campus.lab.vo.ReservationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 教师端：待审核 / 已审核列表、审核操作、全部预约
 */
@RestController
@RequestMapping("/api/v1/teacher")
@RequiredArgsConstructor
public class TeacherAuditApiController {

    private final ReservationService reservationService;

    /** tab=pending 全站待审核；tab=audited 当前登录教师审核过的记录 */
    @PreAuthorize("hasAuthority('reservation:read-all')")
    @GetMapping("/audits")
    public ApiResult<PageVO<ReservationVO>> audits(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = "pending") String tab,
            @RequestParam(required = false) Long labId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int pageNo = ApiGuard.safePage(page);
        int pageSize = ApiGuard.safeSize(size);
        Page<Reservation> data = "audited".equals(tab)
                ? reservationService.auditedPage(currentUser, null, labId, keyword,
                        ApiGuard.parseDate(date), pageNo, pageSize)
                : reservationService.allPage(ReservationStatus.PENDING, labId, keyword,
                        ApiGuard.parseDate(date), pageNo, pageSize);
        return ApiResult.ok(PageVO.of(data.getContent().stream().map(ReservationVO::from).toList(),
                data.getTotalElements(), pageNo, pageSize));
    }

    /** 通过或驳回 */
    @PreAuthorize("hasAuthority('reservation:review')")
    @PostMapping("/audits/{id}")
    public ApiResult<Void> audit(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @RequestBody AuditForm form) {
        reservationService.find(id).orElseThrow(() -> new ApiException(40401, "预约记录不存在"));
        reservationService.audit(id, currentUser, form);
        return ApiResult.ok(null);
    }

    /** 全部预约（教师视角），与管理员列表同实现 */
    @PreAuthorize("hasAuthority('reservation:read-all')")
    @GetMapping("/reservations")
    public ApiResult<PageVO<ReservationVO>> all(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long labId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int pageNo = ApiGuard.safePage(page);
        int pageSize = ApiGuard.safeSize(size);
        Page<Reservation> data = reservationService.allPage(status, labId, keyword, ApiGuard.parseDate(date),
                pageNo, pageSize);
        return ApiResult.ok(PageVO.of(data.getContent().stream().map(ReservationVO::from).toList(),
                data.getTotalElements(), pageNo, pageSize));
    }
}
