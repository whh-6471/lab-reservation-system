package com.campus.lab.controller.api;

import com.campus.lab.common.ApiException;
import com.campus.lab.common.ApiResult;
import com.campus.lab.common.BizException;
import com.campus.lab.common.BusinessException;
import com.campus.lab.common.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Objects;

/**
 * 接口异常处理：只作用于 controller.api 包，保证 /api 永远返回 JSON，不返回错误页
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.campus.lab.controller.api")
public class ApiExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResult<Void>> handleApiException(ApiException e) {
        return ResponseEntity.status(statusOf(e.getCode()))
                .body(ApiResult.<Void>error(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResult<Void>> handleInvalid(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse("参数校验失败");
        return ResponseEntity.badRequest().body(ApiResult.<Void>error(40001, message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResult<Void>> handleUnreadable() {
        return ResponseEntity.badRequest().body(ApiResult.<Void>error(40001, "请求体格式不正确"));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResult<Void>> handleMediaType() {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(ApiResult.<Void>error(40001, "请求体需为 application/json"));
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResult<Void>> handleBusiness(BusinessException e) {
        return ResponseEntity.badRequest().body(ApiResult.<Void>error(40001, e.getMessage()));
    }

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResult<Void>> handleBiz(BizException e) {
        return ResponseEntity.status(e.getStatus())
                .body(ApiResult.<Void>error(e.getCode(), e.getMessage()));
    }

    /**
     * @PreAuthorize 在方法调用时抛出的 AccessDeniedException 会先进入这里，
     * 返回与 RestAccessDeniedHandler 一致的 403 / 1003。
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResult<Void>> handleAccessDenied(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long userId = null;
        String username = "anonymous";
        if (authentication != null) {
            username = authentication.getName();
            if (authentication.getPrincipal() instanceof LoginUser loginUser) {
                userId = loginUser.getId();
                username = loginUser.getUsername();
            }
        }
        log.warn("权限被拒绝 userId={} username={} method={} uri={}",
                userId, username, request.getMethod(), request.getRequestURI());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiResult.<Void>error(1003, "无权限访问"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResult<Void>> handleOther(Exception e) {
        // 完整堆栈只写服务端日志；响应中绝不包含异常信息或堆栈
        log.error("未处理异常", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResult.<Void>error(5000, "服务器内部错误"));
    }

    private HttpStatus statusOf(int code) {
        return switch (code) {
            case 40001 -> HttpStatus.BAD_REQUEST;
            case 40101 -> HttpStatus.UNAUTHORIZED;
            case 40301 -> HttpStatus.FORBIDDEN;
            case 40401 -> HttpStatus.NOT_FOUND;
            case 40901 -> HttpStatus.CONFLICT;
            case 41301 -> HttpStatus.PAYLOAD_TOO_LARGE;
            case 42901 -> HttpStatus.TOO_MANY_REQUESTS;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
