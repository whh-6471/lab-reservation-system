package com.campus.lab.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 学生 API 注册入参
 */
@Data
public class AuthRegisterForm {

    @NotBlank(message = "请输入学号")
    @Pattern(regexp = "\\d{7,12}", message = "学号必须为 7-12 位数字")
    private String studentNo;

    @NotBlank(message = "请输入昵称")
    @Size(min = 2, max = 20, message = "昵称长度需为 2-20 个字")
    private String nickname;

    @NotBlank(message = "请输入密码")
    @Size(min = 8, message = "密码长度至少为 8 位")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "密码至少 8 位，且必须同时包含字母和数字")
    private String password;
}
