package com.campus.lab;

import com.campus.lab.common.LoginUser;
import com.campus.lab.common.Role;
import com.campus.lab.service.LoginAttemptService;
import com.campus.lab.util.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 安全加固回归测试。
 * 这些测试先于修复编写，覆盖：
 * - 编码路径绕过页面角色校验；
 * - 管理员/教师绕过 STUDENT 限制创建预约；
 * - 登录连续失败锁定；
 * - 安全响应头与请求体大小限制；
 * - 认证响应不包含密码字段。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityHardeningIntegrationTest {

    private static final AtomicInteger STUDENT_NO_SEQUENCE = new AtomicInteger(1_000);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private Environment environment;

    @Autowired
    private LoginAttemptService loginAttemptService;

    @Test
    @DisplayName("URL 编码的 /%61dmin/users 不能被学生会话绕过")
    void encodedAdminPathIsForbiddenForStudent() throws Exception {
        mockMvc.perform(get("/admin/users").session(sessionFor(Role.STUDENT)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(URI.create("/%61dmin/users")).session(sessionFor(Role.STUDENT)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("管理员不能打开预约提交页或提交预约")
    void adminCannotCreateReservation() throws Exception {
        mockMvc.perform(get("/reservations/new").session(sessionFor(Role.ADMIN)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/reservations")
                        .session(sessionFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("labId", "1")
                        .param("reservationDate", LocalDate.now().plusDays(1).toString())
                        .param("startTime", "13:00")
                        .param("endTime", "14:00")
                        .param("title", "管理员越权预约")
                        .param("purpose", "安全测试")
                        .param("participantCount", "1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("登录失败锁定服务可计数并在调试时重置")
    void lockoutServiceCanCountAndReset() {
        loginAttemptService.resetAll();
        for (int i = 0; i < 5; i++) {
            loginAttemptService.onFailure("debug-key");
        }
        org.assertj.core.api.Assertions.assertThat(loginAttemptService.isLocked("debug-key")).isTrue();
        loginAttemptService.resetAll();
        org.assertj.core.api.Assertions.assertThat(loginAttemptService.isLocked("debug-key")).isFalse();
    }

    @Test
    @DisplayName("同学号连续失败 5 次后第 6 次登录被锁定")
    void loginIsLockedAfterFiveFailures() throws Exception {
        loginAttemptService.resetAll();
        String studentNo = nextStudentNo();
        register(studentNo, "测试学生", "Test12345");

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginBody(studentNo, "Wrong12345")))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(40101));
        }

        org.assertj.core.api.Assertions
                .assertThat(loginAttemptService.isLocked("login:" + studentNo))
                .as("5 次失败后登录标识应被锁定")
                .isTrue();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(studentNo, "Test12345")))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(42901));
    }

    @Test
    @DisplayName("安全响应头存在")
    void securityHeadersArePresent() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"));
    }

    @Test
    @DisplayName("超过 100KB 的普通 JSON 请求体返回 413")
    void oversizedJsonBodyIsRejected() throws Exception {
        String body = "{\"studentNo\":\"2099001\",\"password\":\"wrong\"}" + " ".repeat(110 * 1024);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value(41301));
    }

    @Test
    @DisplayName("请求体与图片上传限制在配置中生效")
    void requestSizeConfigurationIsPresent() {
        org.assertj.core.api.Assertions.assertThat(environment.getProperty("app.request.max-body-bytes"))
                .isEqualTo("102400");
        org.assertj.core.api.Assertions.assertThat(environment.getProperty("spring.servlet.multipart.max-file-size"))
                .isEqualTo("2MB");
        org.assertj.core.api.Assertions.assertThat(environment.getProperty("spring.servlet.multipart.max-request-size"))
                .isEqualTo("2MB");
    }

    @Test
    @DisplayName("认证响应 DTO 不包含 password 或 passwordHash")
    void authResponseDoesNotExposePasswordFields() throws Exception {
        String token = jwtUtil.generate(101L, "student_a", Role.STUDENT);

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
    }

    private void register(String studentNo, String nickname, String password) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentNo":"%s","nickname":"%s","password":"%s"}
                                """.formatted(studentNo, nickname, password)))
                .andExpect(status().isOk());
    }

    private String loginBody(String studentNo, String password) {
        return """
                {"studentNo":"%s","password":"%s"}
                """.formatted(studentNo, password);
    }

    private String nextStudentNo() {
        int suffix = STUDENT_NO_SEQUENCE.incrementAndGet() + (int) (System.nanoTime() % 1000);
        return String.format("98%08d", suffix);
    }

    private MockHttpSession sessionFor(String role) {
        LoginUser user = new LoginUser();
        user.setId(103L);
        user.setUsername("test_admin");
        user.setRealName("测试管理员");
        user.setRole(role);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loginUser", user);
        return session;
    }
}
