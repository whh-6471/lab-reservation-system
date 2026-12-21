package com.campus.lab.controller.api;

import com.campus.lab.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 系统接口：健康检查
 * 供前端骨架验证前后端连通性，不鉴权、不参与 /api/v1 版本
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @GetMapping("/health")
    public ApiResult<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("service", "lab-reservation-system");
        data.put("time", LocalDateTime.now().format(TIME_FORMAT));
        return ApiResult.ok(data);
    }
}
