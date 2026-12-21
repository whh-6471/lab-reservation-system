package com.campus.lab.vo;

import com.campus.lab.entity.User;
import lombok.Getter;

import java.util.List;

/**
 * 认证接口用户信息出参：只暴露可公开字段，不含密码或密码哈希
 */
@Getter
public class AuthUserVO {

    private final Long id;
    private final String studentNo;
    private final String nickname;
    private final String role;
    private final List<String> permissions;

    public AuthUserVO(Long id, String studentNo, String nickname, String role, List<String> permissions) {
        this.id = id;
        this.studentNo = studentNo;
        this.nickname = nickname;
        this.role = role;
        this.permissions = permissions == null ? List.of() : List.copyOf(permissions);
    }

    public static AuthUserVO from(User user, List<String> permissions) {
        return new AuthUserVO(user.getId(), user.getStudentNo(), user.getRealName(),
                user.getRole(), permissions);
    }
}
