package com.campus.lab.interceptor;

import com.campus.lab.common.LoginUser;
import com.campus.lab.common.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.util.UrlPathHelper;

/**
 * 登录与角色权限拦截器（Thymeleaf 页面会话认证）。
 * 权限判断必须使用解码并规范化后的应用内路径，不能直接比较原始 requestURI，
 * 否则 %61dmin 一类编码路径可绕过前缀判断。
 */
@Slf4j
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String SESSION_KEY = "loginUser";

    private static final UrlPathHelper PATH_HELPER = new UrlPathHelper();

    static {
        PATH_HELPER.setUrlDecode(true);
        PATH_HELPER.setRemoveSemicolonContent(true);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        HttpSession session = request.getSession(false);
        LoginUser loginUser = session == null ? null : (LoginUser) session.getAttribute(SESSION_KEY);
        if (loginUser == null) {
            response.sendRedirect("/login");
            return false;
        }

        String uri = PATH_HELPER.getPathWithinApplication(request);
        if (uri.startsWith("/admin") && !Role.ADMIN.equals(loginUser.getRole())) {
            deny(request, uri, loginUser);
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        if (uri.startsWith("/teacher") && !Role.TEACHER.equals(loginUser.getRole())
                && !Role.ADMIN.equals(loginUser.getRole())) {
            deny(request, uri, loginUser);
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        if (uri.startsWith("/student") && !Role.STUDENT.equals(loginUser.getRole())) {
            deny(request, uri, loginUser);
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        // 管理员和教师不参与预约：页面入口同样限制为学生
        if (isStudentOnlyReservationEntry(request, uri) && !Role.STUDENT.equals(loginUser.getRole())) {
            deny(request, uri, loginUser);
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        return true;
    }

    private void deny(HttpServletRequest request, String uri, LoginUser loginUser) {
        log.warn("权限被拒绝 userId={} username={} role={} method={} path={}",
                loginUser.getId(), loginUser.getUsername(), loginUser.getRole(),
                request.getMethod(), uri);
    }

    private boolean isStudentOnlyReservationEntry(HttpServletRequest request, String uri) {
        if (uri.equals("/reservations/new")) {
            return true;
        }
        return uri.equals("/reservations") || uri.equals("/reservations/")
                ? "POST".equalsIgnoreCase(request.getMethod())
                : false;
    }
}
