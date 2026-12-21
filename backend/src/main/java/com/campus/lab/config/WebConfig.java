package com.campus.lab.config;

import com.campus.lab.interceptor.AuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * Web 配置：注册登录 / 权限拦截器
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    @Value("${app.upload.dir}")
    private String uploadDir;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        // 根路径只负责跳转到 Vue SPA，不参与旧版 Session 登录拦截
                        "/",
                        "/login", "/register", "/logout",
                        "/css/**", "/js/**", "/images/**",
                        "/error", "/error/**", "/favicon.ico",
                        "/api/**",
                        // 上传文件由独立上传接口保存，资源读取不要求 Session 登录
                        "/uploads/**",
                        // Vue SPA 使用独立的路由守卫与 JWT，不走服务端 Session 登录拦截
                        "/app", "/app/**"
                );
    }

    /**
     * 将上传目录映射为 /uploads/**，供 Vue 页面直接显示实验室封面图。
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Paths.get(uploadDir).toAbsolutePath().normalize().toUri().toString();
        if (!location.endsWith("/")) {
            location += "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }

    /**
     * 前后端分离过渡期：仅对 /api/** 放开跨域，便于本地独立前端直接调用
     * 上线前需收敛为具体的前端域名
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }
}
