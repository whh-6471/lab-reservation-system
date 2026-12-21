package com.campus.lab.common;

import java.time.LocalDate;

/**
 * 接口通用参数工具。
 * 登录态与权限点校验已统一迁移到 Spring Security + @PreAuthorize。
 */
public final class ApiGuard {

    private ApiGuard() {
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
