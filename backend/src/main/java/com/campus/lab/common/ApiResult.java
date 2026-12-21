package com.campus.lab.common;

import lombok.Getter;

/**
 * 统一响应体：{ code, message, data }
 * 约定见 RULES.md 第 2 节
 */
@Getter
public class ApiResult<T> {

    /** 成功码 */
    public static final int CODE_OK = 0;

    private final int code;
    private final String message;
    private final T data;

    private ApiResult(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> ApiResult<T> ok(T data) {
        return new ApiResult<>(CODE_OK, "ok", data);
    }

    public static <T> ApiResult<T> error(int code, String message) {
        return new ApiResult<>(code, message, null);
    }
}
