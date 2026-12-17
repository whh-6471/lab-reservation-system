package com.campus.lab.controller.api;

import com.campus.lab.common.ApiResult;
import com.campus.lab.form.LoginForm;
import com.campus.lab.form.RegisterForm;
import com.campus.lab.interceptor.TokenInterceptor;
import com.campus.lab.service.AuthService;
import com.campus.lab.util.JwtUtil;
import com.campus.lab.vo.LoginVO;
import com.campus.lab.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：注册与登录
 * 两个接口均为公开接口，不要求登录态
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthApiController {

    private final AuthService authService;

    /** 学生注册 */
    @PostMapping("/register")
    public ApiResult<UserVO> register(@Valid @RequestBody RegisterForm form) {
        return ApiResult.ok(authService.apiRegister(form));
    }

    /** 登录，成功返回 JWT */
    @PostMapping("/login")
    public ApiResult<LoginVO> login(@Valid @RequestBody LoginForm form) {
        return ApiResult.ok(authService.tokenLogin(form));
    }

    /** 当前登录用户，用于验证 Token 是否有效 */
    @GetMapping("/me")
    public ApiResult<UserVO> me(@RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload) {
        return ApiResult.ok(authService.getUserVO(payload.userId()));
    }
}
