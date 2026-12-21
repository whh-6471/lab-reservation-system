package com.campus.lab.vo;

import com.campus.lab.entity.User;
import lombok.Getter;

/**
 * 用户信息出参：只暴露可公开字段，绝不包含密码
 */
@Getter
public class UserVO {

    private final Long id;
    private final String username;
    private final String realName;
    private final String role;
    private final String department;

    public UserVO(Long id, String username, String realName, String role, String department) {
        this.id = id;
        this.username = username;
        this.realName = realName;
        this.role = role;
        this.department = department;
    }

    public static UserVO from(User user) {
        return new UserVO(user.getId(), user.getUsername(), user.getRealName(),
                user.getRole(), user.getDepartment());
    }
}
