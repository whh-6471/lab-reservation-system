package com.campus.lab.form;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * API 登录入参
 */
@Data
public class AuthLoginForm {

    @NotBlank(message = "请输入学号")
    private String studentNo;

    @NotBlank(message = "请输入密码")
    private String password;
}
