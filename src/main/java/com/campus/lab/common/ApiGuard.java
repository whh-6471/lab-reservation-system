package com.campus.lab.common;

import com.campus.lab.util.JwtUtil;

import java.time.LocalDate;

/**
 * 接口侧角色校验：只判断登录人所持 Token 的角色，不查库
 * 数据归属校验由各接口自行完成
 */
public final class ApiGuard {

    private ApiGuard() {
    }

    public static void requireStudent(JwtUtil.TokenPayload payload) {
        if (!Role.STUDENT.equals(payload.role())) {
            throw new ApiException(40301, "仅学生可以提交预约");
        }
    }

    public static void requireTeacherOrAdmin(JwtUtil.TokenPayload payload) {
        if (!Role.TEACHER.equals(payload.role()) && !Role.ADMIN.equals(payload.role())) {
            throw new ApiException(40301, "无权访问该接口");
        }
    }

    public static void requireAdmin(JwtUtil.TokenPayload payload) {
        if (!Role.ADMIN.equals(payload.role())) {
            throw new ApiException(40301, "无权访问该接口");
        }
    }

    /** 供复用网页版 Service 使用的最小登录人信息 */
    public static LoginUser asLoginUser(JwtUtil.TokenPayload payload) {
        LoginUser user = new LoginUser();
        user.setId(payload.userId());
        user.setUsername(payload.username());
        user.setRole(payload.role());
        return user;
    }

    /** 分页参数兜底：页码不为负，每页 1-100 条 */
    public static int safePage(int page) {
        return Math.max(page, 0);
    }

    public static int safeSize(int size) {
        return Math.min(Math.max(size, 1), 100);
    }

    /** 日期参数解析，非法值按「不筛选」处理 */
    public static LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
