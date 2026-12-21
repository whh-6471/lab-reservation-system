package com.campus.lab.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Vue 前端 SPA 刷新回退。
 *
 * 后端仍保留 Thymeleaf 页面，因此 Vue 部署在 /app/ 下与既有页面共存；
 * 只转发 /app 下的前端路由，不拦截 /api 和带扩展名的静态资源。
 */
@Controller
public class SpaForwardController {

    @GetMapping({
            "/app",
            "/app/",
            // 当前 Vue 路由为 /app 下的一级路径；最后一段不含点，避免拦截 /app/assets/*.js 等静态资源
            "/app/{path:[^\\.]*}",
            "/app/{path:[^\\.]*}/",
            // 预留二级前端路由
            "/app/{section:[^\\.]*}/{page:[^\\.]*}",
            "/app/{section:[^\\.]*}/{page:[^\\.]*}/"
    })
    public String forwardToIndex() {
        return "forward:/app/index.html";
    }
}
