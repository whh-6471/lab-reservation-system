package com.campus.lab.interceptor;

import com.campus.lab.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * 接口 Token 校验：只作用于 /api/**，失败返回 401 JSON 而不是跳转登录页
 */
@Component
@RequiredArgsConstructor
public class TokenInterceptor implements HandlerInterceptor {

    /** 校验通过后写入请求域，Controller 用 @RequestAttribute 取 */
    public static final String ATTR_LOGIN_USER = "loginUser";

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            writeUnauthorized(response);
            return false;
        }
        try {
            JwtUtil.TokenPayload payload = jwtUtil.verify(header.substring(BEARER_PREFIX.length()).trim());
            request.setAttribute(ATTR_LOGIN_USER, payload);
            return true;
        } catch (RuntimeException e) {
            writeUnauthorized(response);
            return false;
        }
    }

    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":40101,\"message\":\"未登录或登录已过期\",\"data\":null}");
    }
}
