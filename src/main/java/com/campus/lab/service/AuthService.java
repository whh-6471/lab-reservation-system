package com.campus.lab.service;

import com.campus.lab.common.ApiException;
import com.campus.lab.common.BusinessException;
import com.campus.lab.common.LoginUser;
import com.campus.lab.common.Role;
import com.campus.lab.entity.User;
import com.campus.lab.form.LoginForm;
import com.campus.lab.form.PasswordForm;
import com.campus.lab.form.ProfileForm;
import com.campus.lab.form.RegisterForm;
import com.campus.lab.repository.UserRepository;
import com.campus.lab.util.JwtUtil;
import com.campus.lab.util.PasswordService;
import com.campus.lab.vo.LoginVO;
import com.campus.lab.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 登录、注册与个人中心业务
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final JwtUtil jwtUtil;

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

    /** 接口用：按 id 取用户信息出参 */
    public UserVO getUserVO(Long id) {
        return UserVO.from(get(id));
    }

    /**
     * 接口登录：校验通过后签发 Token
     * 账号不存在与密码错误返回同一提示，避免被枚举账号
     */
    @Transactional
    public LoginVO tokenLogin(LoginForm form) {
        String username = form.getUsername().trim();
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            passwordService.burn(form.getPassword());
            throw new ApiException(40101, "账号或密码错误");
        }
        if (!passwordService.matches(form.getPassword(), user.getPassword())) {
            throw new ApiException(40101, "账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new ApiException(40301, "账号已被禁用，请联系管理员");
        }
        if (passwordService.needsUpgrade(user.getPassword())) {
            user.setPassword(passwordService.encode(form.getPassword()));
            userRepository.save(user);
        }
        String token = jwtUtil.generate(user.getId(), user.getUsername(), user.getRole());
        return new LoginVO(token, "Bearer", jwtUtil.getExpireSeconds(), UserVO.from(user));
    }

    /** 接口注册：只产出学生账号，密码以 BCrypt 存储 */
    @Transactional
    public UserVO apiRegister(RegisterForm form) {
        String username = form.getUsername().trim();
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new ApiException(40001, "两次输入的密码不一致");
        }
        if (userRepository.existsByUsername(username)) {
            throw new ApiException(40901, "该账号已存在，请更换账号");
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
        return UserVO.from(user);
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
