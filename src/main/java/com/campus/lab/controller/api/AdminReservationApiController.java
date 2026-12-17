package com.campus.lab.controller.api;

import com.campus.lab.common.ApiException;
import com.campus.lab.common.ApiGuard;
import com.campus.lab.common.ApiResult;
import com.campus.lab.entity.Reservation;
import com.campus.lab.form.BatchCancelForm;
import com.campus.lab.interceptor.TokenInterceptor;
import com.campus.lab.service.ReservationService;
import com.campus.lab.util.JwtUtil;
import com.campus.lab.vo.PageVO;
import com.campus.lab.vo.ReservationVO;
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

import java.util.Map;

/**
 * 管理员预约管理：全量列表、强制取消、批量强制取消
 */
@RestController
@RequestMapping("/api/v1/admin/reservations")
@RequiredArgsConstructor
public class AdminReservationApiController {

    private final ReservationService reservationService;

    @GetMapping
    public ApiResult<PageVO<ReservationVO>> list(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long labId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        ApiGuard.requireAdmin(payload);
        int pageNo = ApiGuard.safePage(page);
        int pageSize = ApiGuard.safeSize(size);
        Page<Reservation> data = reservationService.allPage(status, labId, keyword, ApiGuard.parseDate(date),
                pageNo, pageSize);
        return ApiResult.ok(PageVO.of(data.getContent().stream().map(ReservationVO::from).toList(),
                data.getTotalElements(), pageNo, pageSize));
    }

    /** 强制取消：只看状态，不看是否已开始 */
    @PostMapping("/{id}/force-cancel")
    public ApiResult<Void> forceCancel(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        ApiGuard.requireAdmin(payload);
        reservationService.find(id).orElseThrow(() -> new ApiException(40401, "预约记录不存在"));
        reservationService.forceCancel(id, body == null ? null : body.get("reason"));
        return ApiResult.ok(null);
    }

    /** 批量强制取消，返回实际取消条数 */
    @PostMapping("/batch-cancel")
    public ApiResult<BatchResultVO> batchCancel(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @RequestBody BatchCancelForm form) {
        ApiGuard.requireAdmin(payload);
        int count = reservationService.batchCancel(form.getIds(), form.getReason());
        return ApiResult.ok(new BatchResultVO(count));
    }

    public record BatchResultVO(int cancelled) {
    }
}
