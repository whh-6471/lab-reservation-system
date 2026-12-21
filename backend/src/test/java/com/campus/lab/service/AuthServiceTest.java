package com.campus.lab.service;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.campus.lab.common.ApiException;
import com.campus.lab.common.Role;
import com.campus.lab.entity.User;
import com.campus.lab.form.AuthLoginForm;
import com.campus.lab.form.AuthRegisterForm;
import com.campus.lab.repository.RolePermissionRepository;
import com.campus.lab.repository.UserRepository;
import com.campus.lab.security.AuthenticatedUser;
import com.campus.lab.util.JwtUtil;
import com.campus.lab.util.PasswordService;
import com.campus.lab.vo.AuthUserVO;
import com.campus.lab.vo.LoginVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String TEST_SECRET = "test-secret-key-with-at-least-32-bytes-123456";

    @Mock
    private UserRepository userRepository;

    @Mock
    private RolePermissionRepository rolePermissionRepository;

    private PasswordService passwordService;
    private JwtUtil jwtUtil;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordService = new PasswordService();
        jwtUtil = new JwtUtil(TEST_SECRET, 120);
        authService = new AuthService(userRepository, passwordService, jwtUtil, rolePermissionRepository,
                new LoginAttemptService(false, 5, 10));
    }

    @Test
    void apiRegister_hashesPasswordAndBindsStudentRole() {
        when(userRepository.existsByStudentNo("2023001")).thenReturn(false);
        when(userRepository.existsByUsername("2023001")).thenReturn(false);
        when(rolePermissionRepository.findPermissionCodesByRole(Role.STUDENT))
                .thenReturn(List.of("account:read", "reservation:create"));

        AuthRegisterForm form = registerForm("2023001", "小明", "abc12345");
        AuthUserVO result = authService.apiRegister(form);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getUsername()).isEqualTo("2023001");
        assertThat(saved.getStudentNo()).isEqualTo("2023001");
        assertThat(saved.getRealName()).isEqualTo("小明");
        assertThat(saved.getRole()).isEqualTo(Role.STUDENT);
        assertThat(saved.getStatus()).isEqualTo(1);
        assertThat(saved.getPassword()).isNotEqualTo("abc12345");
        assertThat(saved.getPassword()).startsWith("$2");
        assertThat(passwordService.matches("abc12345", saved.getPassword())).isTrue();

        assertThat(result.getNickname()).isEqualTo("小明");
        assertThat(result.getRole()).isEqualTo("STUDENT");
        assertThat(result.getPermissions()).containsExactly("account:read", "reservation:create");
    }

    @Test
    void apiRegister_rejectsDuplicateStudentNo() {
        when(userRepository.existsByStudentNo("2023001")).thenReturn(true);

        assertThatThrownBy(() -> authService.apiRegister(registerForm("2023001", "小明", "abc12345")))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getCode()).isEqualTo(40901);
                    assertThat(e.getMessage()).isEqualTo("该学号已注册");
                });

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void tokenLogin_returnsJwtAndPermissions() {
        User user = user(42L, "2023001", "小明", Role.STUDENT, 1, passwordService.encode("abc12345"));
        when(userRepository.findByStudentNo("2023001")).thenReturn(Optional.of(user));
        when(rolePermissionRepository.findPermissionCodesByRole(Role.STUDENT))
                .thenReturn(List.of("account:read", "reservation:create"));

        LoginVO result = authService.tokenLogin(loginForm("2023001", "abc12345"));

        JwtUtil.TokenPayload payload = jwtUtil.verify(result.getToken());
        assertThat(payload.userId()).isEqualTo(42L);
        assertThat(payload.role()).isEqualTo(Role.STUDENT);
        assertThat(result.getTokenType()).isEqualTo("Bearer");
        assertThat(result.getExpiresIn()).isEqualTo(7200);
        assertThat(result.getUser().getNickname()).isEqualTo("小明");
        assertThat(result.getUser().getRole()).isEqualTo(Role.STUDENT);
        assertThat(result.getUser().getPermissions()).containsExactly("account:read", "reservation:create");
    }

    @Test
    void tokenLogin_logsDoNotContainPasswordOrJwt() {
        User user = user(42L, "2023001", "小明", Role.STUDENT, 1, passwordService.encode("abc12345"));
        when(userRepository.findByStudentNo("2023001")).thenReturn(Optional.of(user));
        when(rolePermissionRepository.findPermissionCodesByRole(Role.STUDENT))
                .thenReturn(List.of("account:read", "reservation:create"));

        Logger logger = (Logger) LoggerFactory.getLogger(AuthService.class);
        Level originalLevel = logger.getLevel();
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.setLevel(Level.INFO);
        logger.addAppender(appender);
        try {
            LoginVO result = authService.tokenLogin(loginForm("2023001", "abc12345"));
            String logs = appender.list.stream()
                    .map(ILoggingEvent::getFormattedMessage)
                    .collect(Collectors.joining("\n"));

            assertThat(logs).contains("登录成功").doesNotContain("abc12345").doesNotContain(result.getToken());
        } finally {
            logger.detachAppender(appender);
            appender.stop();
            logger.setLevel(originalLevel);
        }
    }

    @Test
    void tokenLogin_wrongPasswordUsesUnifiedMessage() {
        User user = user(42L, "2023001", "小明", Role.STUDENT, 1, passwordService.encode("abc12345"));
        when(userRepository.findByStudentNo("2023001")).thenReturn(Optional.of(user));

        assertLoginFailed(loginForm("2023001", "wrong12345"));
    }

    @Test
    void tokenLogin_unknownStudentNoUsesUnifiedMessage() {
        when(userRepository.findByStudentNo("2023001")).thenReturn(Optional.empty());

        assertLoginFailed(loginForm("2023001", "abc12345"));
    }

    @Test
    void tokenLogin_bannedUserCannotLogin() {
        User user = user(42L, "2023001", "小明", Role.STUDENT, 0, passwordService.encode("abc12345"));
        when(userRepository.findByStudentNo("2023001")).thenReturn(Optional.of(user));

        assertLoginFailed(loginForm("2023001", "abc12345"));
    }

    @Test
    void loadAuthenticatedUser_returnsPrincipalWithRoleAndPermissions() {
        User user = user(42L, "2023001", "小明", Role.STUDENT, 1, passwordService.encode("abc12345"));
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));
        when(rolePermissionRepository.findPermissionCodesByRole(Role.STUDENT))
                .thenReturn(List.of("account:read", "reservation:create"));

        AuthenticatedUser result = authService.loadAuthenticatedUser(42L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(42L);
        assertThat(result.getRole()).isEqualTo(Role.STUDENT);
        assertThat(result.getPermissions()).containsExactly("account:read", "reservation:create");
        assertThat(result.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_STUDENT", "account:read", "reservation:create");
    }

    @Test
    void loadAuthenticatedUser_returnsNullWhenBanned() {
        User user = user(42L, "2023001", "小明", Role.STUDENT, 0, passwordService.encode("abc12345"));
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));

        assertThat(authService.loadAuthenticatedUser(42L)).isNull();
    }

    @Test
    void getAuthUserVO_returnsRoleAndPermissions() {
        User user = user(42L, "2023001", "小明", Role.STUDENT, 1, passwordService.encode("abc12345"));
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));
        when(rolePermissionRepository.findPermissionCodesByRole(Role.STUDENT))
                .thenReturn(List.of("account:read", "reservation:create"));

        AuthUserVO result = authService.getAuthUserVO(42L);

        assertThat(result.getStudentNo()).isEqualTo("2023001");
        assertThat(result.getNickname()).isEqualTo("小明");
        assertThat(result.getRole()).isEqualTo(Role.STUDENT);
        assertThat(result.getPermissions()).containsExactly("account:read", "reservation:create");
    }

    private void assertLoginFailed(AuthLoginForm form) {
        assertThatThrownBy(() -> authService.tokenLogin(form))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getCode()).isEqualTo(40101);
                    assertThat(e.getMessage()).isEqualTo("学号或密码错误");
                });
    }

    private User user(Long id, String studentNo, String nickname, String role, int status, String encodedPassword) {
        User user = new User();
        user.setId(id);
        user.setUsername(studentNo);
        user.setStudentNo(studentNo);
        user.setRealName(nickname);
        user.setRole(role);
        user.setStatus(status);
        user.setPassword(encodedPassword);
        return user;
    }

    private AuthRegisterForm registerForm(String studentNo, String nickname, String password) {
        AuthRegisterForm form = new AuthRegisterForm();
        form.setStudentNo(studentNo);
        form.setNickname(nickname);
        form.setPassword(password);
        return form;
    }

    private AuthLoginForm loginForm(String studentNo, String password) {
        AuthLoginForm form = new AuthLoginForm();
        form.setStudentNo(studentNo);
        form.setPassword(password);
        return form;
    }
}
