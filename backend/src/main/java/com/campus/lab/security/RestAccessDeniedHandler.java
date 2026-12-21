package com.campus.lab.security;

import com.campus.lab.common.LoginUser;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 已登录但缺少权限点时返回 403 / 1003。
 */
@Slf4j
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException, ServletException {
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
        SecurityErrorWriter.write(response, HttpServletResponse.SC_FORBIDDEN, 1003,
                "无权限访问");
    }
}
