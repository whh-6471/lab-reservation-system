package com.campus.lab.common;

/**
 * 业务异常：同时携带 HTTP 状态码与业务码。
 * 用于需要明确 HTTP 语义的场景，例如数据归属校验失败返回 403 / 1003。
 */
public class BizException extends RuntimeException {

    private final int status;
    private final int code;

    public BizException(int status, int code) {
        this(status, code, "无权限");
    }

    public BizException(int status, int code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int getStatus() {
        return status;
    }

    public int getCode() {
        return code;
    }
}
