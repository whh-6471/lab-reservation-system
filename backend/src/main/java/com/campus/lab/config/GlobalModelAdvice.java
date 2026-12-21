package com.campus.lab.config;

import com.campus.lab.common.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * 向所有页面注入登录用户与当前路径，供导航栏渲染
 */
@ControllerAdvice
public class GlobalModelAdvice {

    @ModelAttribute
    public void addCommonAttributes(Model model, HttpServletRequest request) {
        // 只读取已有 Session，不主动创建；否则 /api 的无状态请求也会收到 JSESSIONID
        HttpSession session = request.getSession(false);
        Object loginUser = session == null ? null : session.getAttribute("loginUser");
        if (loginUser instanceof LoginUser user) {
            model.addAttribute("loginUser", user);
        }
        model.addAttribute("currentUri", request.getRequestURI());
    }
}
