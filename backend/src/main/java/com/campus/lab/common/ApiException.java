package com.campus.lab.common;

/**
 * 接口业务异常：携带错误码，由 ApiExceptionHandler 统一转成响应体
 * 错误码取值见 RULES.md 第 3 节
 */
public class ApiException extends RuntimeException {

    private final int code;

    public ApiException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
