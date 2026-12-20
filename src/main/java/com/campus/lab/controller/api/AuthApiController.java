package com.campus.lab.controller.api;

import com.campus.lab.common.ApiResult;
import com.campus.lab.form.AuthLoginForm;
import com.campus.lab.form.AuthRegisterForm;
import com.campus.lab.security.AuthenticatedUser;
import com.campus.lab.service.AuthService;
import com.campus.lab.vo.AuthUserVO;
import com.campus.lab.vo.LoginVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：注册、登录与当前用户
 * 注册和登录为公开接口；当前用户接口需要 Bearer Token
 * 同时保留 /api/auth 与 RULES 约定的 /api/v1/auth 两个前缀
 */
@RestController
@RequestMapping({"/api/auth", "/api/v1/auth"})
@RequiredArgsConstructor
public class AuthApiController {

    private final AuthService authService;

    /** 学生注册 */
    @PostMapping("/register")
    public ApiResult<AuthUserVO> register(@Valid @RequestBody AuthRegisterForm form) {
        return ApiResult.ok(authService.apiRegister(form));
    }

    /** 登录，成功返回 JWT */
    @PostMapping("/login")
    public ApiResult<LoginVO> login(@Valid @RequestBody AuthLoginForm form) {
        return ApiResult.ok(authService.tokenLogin(form));
    }

    /** 当前登录用户，用于验证 Token 是否有效 */
    @PreAuthorize("hasAuthority('account:read')")
    @GetMapping("/me")
    public ApiResult<AuthUserVO> me(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ApiResult.ok(authService.getAuthUserVO(currentUser.getId()));
    }
}
