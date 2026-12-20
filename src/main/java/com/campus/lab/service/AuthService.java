package com.campus.lab.service;

import com.campus.lab.common.ApiException;
import com.campus.lab.common.BusinessException;
import com.campus.lab.common.LoginUser;
import com.campus.lab.common.Role;
import com.campus.lab.entity.User;
import com.campus.lab.form.AuthLoginForm;
import com.campus.lab.form.AuthRegisterForm;
import com.campus.lab.form.LoginForm;
import com.campus.lab.form.PasswordForm;
import com.campus.lab.form.ProfileForm;
import com.campus.lab.form.RegisterForm;
import com.campus.lab.repository.RolePermissionRepository;
import com.campus.lab.repository.UserRepository;
import com.campus.lab.security.AuthenticatedUser;
import com.campus.lab.util.JwtUtil;
import com.campus.lab.util.PasswordService;
import com.campus.lab.vo.AuthUserVO;
import com.campus.lab.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 登录、注册与个人中心业务
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String LOGIN_FAILED_MESSAGE = "学号或密码错误";

    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final JwtUtil jwtUtil;
    private final RolePermissionRepository rolePermissionRepository;

    public LoginUser login(LoginForm form) {
        User user = userRepository.findByUsername(form.getUsername().trim())
                .orElseThrow(() -> new BusinessException("账号或密码错误"));
        if (!passwordService.matches(form.getPassword(), user.getPassword())) {
            throw new BusinessException("账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException("该账号已被禁用，请联系管理员");
        }
        LoginUser loginUser = new LoginUser();
        loginUser.setId(user.getId());
        loginUser.setUsername(user.getUsername());
        loginUser.setRealName(user.getRealName());
        loginUser.setRole(user.getRole());
        loginUser.setDepartment(user.getDepartment());
        return loginUser;
    }

    @Transactional
    public void register(RegisterForm form) {
        String username = form.getUsername().trim();
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new BusinessException("两次输入的密码不一致");
        }
        if (userRepository.existsByUsername(username)) {
            throw new BusinessException("该账号已存在，请更换账号");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordService.encode(form.getPassword()));
        user.setRealName(form.getRealName().trim());
        user.setRole(Role.STUDENT);
        user.setStudentNo(form.getStudentNo());
        user.setDepartment(form.getDepartment());
        user.setPhone(form.getPhone());
        user.setEmail(form.getEmail());
        user.setStatus(1);
        userRepository.save(user);
    }

    public User get(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new BusinessException("用户不存在"));
    }

    /** 接口用：返回当前登录用户及其角色权限点 */
    public AuthUserVO getAuthUserVO(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(40101, "登录状态已失效，请重新登录"));
        return toAuthUserVO(user);
    }

    /**
     * JWT 过滤器使用：按用户 id 加载当前角色与权限点。
     * 用户不存在或已禁用时返回 null，不写入 SecurityContext。
     */
    public AuthenticatedUser loadAuthenticatedUser(Long id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null || user.isBanned()) {
            return null;
        }
        List<String> permissions = rolePermissionRepository.findPermissionCodesByRole(user.getRole());
        return AuthenticatedUser.from(user, permissions);
    }

    /**
     * 接口登录：校验通过后签发 Token。
     * 学号不存在、密码错误、账号被禁用统一返回同一结果，避免账号枚举。
     */
    @Transactional
    public LoginVO tokenLogin(AuthLoginForm form) {
        String studentNo = form.getStudentNo().trim();
        User user = userRepository.findByStudentNo(studentNo).orElse(null);
        if (user == null) {
            passwordService.burn(form.getPassword());
            throw new ApiException(40101, LOGIN_FAILED_MESSAGE);
        }
        if (!passwordService.matches(form.getPassword(), user.getPassword())) {
            throw new ApiException(40101, LOGIN_FAILED_MESSAGE);
        }
        // sys_user.status = 0 表示禁用，对应认证需求中的 banned
        if (user.isBanned()) {
            throw new ApiException(40101, LOGIN_FAILED_MESSAGE);
        }
        if (passwordService.needsUpgrade(user.getPassword())) {
            user.setPassword(passwordService.encode(form.getPassword()));
            userRepository.save(user);
        }
        String token = jwtUtil.generate(user.getId(), user.getUsername(), user.getRole());
        return new LoginVO(token, "Bearer", jwtUtil.getExpireSeconds(), toAuthUserVO(user));
    }

    /** 接口注册：只产出学生账号，密码以 BCrypt 存储 */
    @Transactional
    public AuthUserVO apiRegister(AuthRegisterForm form) {
        String studentNo = form.getStudentNo().trim();
        String nickname = form.getNickname().trim();
        if (nickname.length() < 2 || nickname.length() > 20) {
            throw new ApiException(40001, "昵称长度需为 2-20 个字");
        }
        if (userRepository.existsByStudentNo(studentNo) || userRepository.existsByUsername(studentNo)) {
            throw new ApiException(40901, "该学号已注册");
        }
        User user = new User();
        user.setUsername(studentNo);
        user.setStudentNo(studentNo);
        user.setRealName(nickname);
        user.setPassword(passwordService.encode(form.getPassword()));
        user.setRole(Role.STUDENT);
        user.setStatus(1);
        userRepository.save(user);
        return toAuthUserVO(user);
    }

    private AuthUserVO toAuthUserVO(User user) {
        List<String> permissions = rolePermissionRepository.findPermissionCodesByRole(user.getRole());
        return AuthUserVO.from(user, permissions);
    }

    @Transactional
    public void updateProfile(Long id, ProfileForm form) {
        User user = get(id);
        user.setRealName(form.getRealName().trim());
        user.setStudentNo(form.getStudentNo());
        user.setDepartment(form.getDepartment());
        user.setPhone(form.getPhone());
        user.setEmail(form.getEmail());
        userRepository.save(user);
    }

    @Transactional
    public void changePassword(Long id, PasswordForm form) {
        User user = get(id);
        if (!passwordService.matches(form.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            throw new BusinessException("两次输入的新密码不一致");
        }
        user.setPassword(passwordService.encode(form.getNewPassword()));
        userRepository.save(user);
    }
}
