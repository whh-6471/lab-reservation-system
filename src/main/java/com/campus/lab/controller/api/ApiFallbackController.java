package com.campus.lab.controller.api;

import com.campus.lab.common.ApiResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * /api 兜底：未匹配到任何接口时返回 404 JSON，避免落到错误页面
 * 具体路径的映射优先级高于 /**，不会影响已有接口
 */
@RestController
@RequestMapping("/api")
public class ApiFallbackController {

    @RequestMapping("/**")
    public ResponseEntity<ApiResult<Void>> notFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResult.error(40401, "接口不存在"));
    }
}
