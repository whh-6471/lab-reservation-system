package com.campus.lab.security;

import com.campus.lab.common.LoginUser;
import com.campus.lab.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 放入 SecurityContext 的登录主体：用户 id、角色与权限点。
 * 继承 LoginUser，便于服务层沿用现有“当前登录人”参数约定。
 */
public class AuthenticatedUser extends LoginUser implements UserDetails {

    private final List<String> permissions;
    private final List<GrantedAuthority> authorities;

    private AuthenticatedUser(Long id, String username, String realName, String role,
                              String department, List<String> permissions) {
        setId(id);
        setUsername(username);
        setRealName(realName);
        setRole(role);
        setDepartment(department);
        this.permissions = permissions == null ? List.of() : List.copyOf(permissions);

        List<GrantedAuthority> granted = new ArrayList<>();
        if (role != null && !role.isBlank()) {
            granted.add(new SimpleGrantedAuthority("ROLE_" + role));
        }
        for (String permission : this.permissions) {
            if (permission != null && !permission.isBlank()) {
                granted.add(new SimpleGrantedAuthority(permission));
            }
        }
        this.authorities = List.copyOf(granted);
    }

    public static AuthenticatedUser from(User user, List<String> permissions) {
        return new AuthenticatedUser(user.getId(), user.getUsername(), user.getRealName(),
                user.getRole(), user.getDepartment(), permissions);
    }

    public List<String> getPermissions() {
        return permissions;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return null;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
