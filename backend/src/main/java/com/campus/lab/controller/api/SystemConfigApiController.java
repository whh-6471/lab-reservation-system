package com.campus.lab.controller.api;

import com.campus.lab.common.ApiResult;
import com.campus.lab.form.ConfigForm;
import com.campus.lab.security.AuthenticatedUser;
import com.campus.lab.service.SystemConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 预约规则配置接口。
 */
@RestController
@RequiredArgsConstructor
public class SystemConfigApiController {

    private final SystemConfigService systemConfigService;

    @PreAuthorize("hasAuthority('config:read')")
    @GetMapping({"/api/v1/config", "/api/v1/configs/reservation-rules"})
    public ApiResult<ConfigForm> get() {
        return ApiResult.ok(systemConfigService.toForm(systemConfigService.get()));
    }

    @PreAuthorize("hasAuthority('config:manage')")
    @PutMapping({"/api/v1/admin/config", "/api/v1/admin/configs/reservation-rules"})
    public ApiResult<Void> save(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                @Valid @RequestBody ConfigForm form) {
        systemConfigService.save(form, currentUser);
        return ApiResult.ok(null);
    }
}
