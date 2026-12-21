package com.campus.lab.controller.api;

import com.campus.lab.common.ApiResult;
import com.campus.lab.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理端数据看板接口。
 */
@RestController
@RequiredArgsConstructor
public class AdminStatsApiController {

    private final StatsService statsService;

    @PreAuthorize("hasAuthority('dashboard:view')")
    @GetMapping({"/api/v1/admin/stats", "/api/v1/admin/stats/overview"})
    public ApiResult<Map<String, Object>> overview() {
        return ApiResult.ok(statsService.overview());
    }
}
