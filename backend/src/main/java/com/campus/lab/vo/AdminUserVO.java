package com.campus.lab.vo;

import com.campus.lab.common.Role;
import com.campus.lab.entity.User;
import com.campus.lab.util.Formats;
import lombok.Data;

/**
 * 管理端用户列表出参，不包含密码或密码哈希。
 */
@Data
public class AdminUserVO {

    private Long id;
    private String username;
    private String realName;
    private String role;
    private String roleText;
    private String studentNo;
    private String department;
    private String phone;
    private String email;
    private Integer status;
    private String createTime;

    public static AdminUserVO from(User user) {
        AdminUserVO vo = new AdminUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRole(user.getRole());
        vo.setRoleText(Role.label(user.getRole()));
        vo.setStudentNo(user.getStudentNo());
        vo.setDepartment(user.getDepartment());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime() == null ? null : user.getCreateTime().format(Formats.DATETIME));
        return vo;
    }
}
