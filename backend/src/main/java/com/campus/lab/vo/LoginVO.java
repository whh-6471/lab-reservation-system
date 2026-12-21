package com.campus.lab.vo;

import lombok.Getter;

/**
 * 登录成功出参：Token 与过期秒数
 */
@Getter
public class LoginVO {

    private final String token;
    private final String tokenType;
    private final long expiresIn;
    private final AuthUserVO user;

    public LoginVO(String token, String tokenType, long expiresIn, AuthUserVO user) {
        this.token = token;
        this.tokenType = tokenType;
        this.expiresIn = expiresIn;
        this.user = user;
    }
}
