package com.campus.lab.controller.api;

import com.campus.lab.common.ApiException;
import com.campus.lab.entity.User;
import com.campus.lab.security.AuthenticatedUser;
import com.campus.lab.service.AuthService;
import com.campus.lab.vo.AuthUserVO;
import com.campus.lab.vo.LoginVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthApiControllerTest {

    @Mock
    private AuthService authService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthApiController(authService))
                .setControllerAdvice(new ApiExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void register_rejectsInvalidStudentNo() throws Exception {
        assertRegisterBadRequest("""
                {"studentNo":"123456","nickname":"小明","password":"abc12345"}
                """, "学号必须为 7-12 位数字");
    }

    @Test
    void register_rejectsStudentNoWithLetters() throws Exception {
        assertRegisterBadRequest("""
                {"studentNo":"2023abc","nickname":"小明","password":"abc12345"}
                """, "学号必须为 7-12 位数字");
    }

    @Test
    void register_rejectsTooLongStudentNo() throws Exception {
        assertRegisterBadRequest("""
                {"studentNo":"1234567890123","nickname":"小明","password":"abc12345"}
                """, "学号必须为 7-12 位数字");
    }

    @ParameterizedTest
    @ValueSource(strings = {"小", "一二三四五六七八九十一二三四五六七八九十一"})
    void register_rejectsNicknameOutOfRange(String nickname) throws Exception {
        String body = """
                {"studentNo":"2023001","nickname":"%s","password":"abc12345"}
                """.formatted(nickname);
        assertRegisterBadRequest(body, "昵称长度需为 2-20 个字");
    }

    @Test
    void register_rejectsShortPassword() throws Exception {
        assertRegisterBadRequest("""
                {"studentNo":"2023001","nickname":"小明","password":"abc123"}
                """, "密码长度至少为 8 位");
    }

    @Test
    void register_rejectsPasswordWithoutDigit() throws Exception {
        assertRegisterBadRequest("""
                {"studentNo":"2023001","nickname":"小明","password":"abcdefgh"}
                """, "密码至少 8 位，且必须同时包含字母和数字");
    }

    @Test
    void register_rejectsPasswordWithoutLetter() throws Exception {
        assertRegisterBadRequest("""
                {"studentNo":"2023001","nickname":"小明","password":"12345678"}
                """, "密码至少 8 位，且必须同时包含字母和数字");
    }

    @Test
    void register_returnsUserWithoutPassword() throws Exception {
        when(authService.apiRegister(any()))
                .thenReturn(new AuthUserVO(8L, "2023001", "小明", "STUDENT",
                        List.of("account:read", "reservation:create")));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentNo":"2023001","nickname":"小明","password":"abc12345"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.studentNo").value("2023001"))
                .andExpect(jsonPath("$.data.nickname").value("小明"))
                .andExpect(jsonPath("$.data.role").value("STUDENT"))
                .andExpect(jsonPath("$.data.permissions[0]").value("account:read"))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());

        verify(authService).apiRegister(any());
    }

    @Test
    void login_returnsJwtAndUserWithoutPassword() throws Exception {
        AuthUserVO user = new AuthUserVO(42L, "2023001", "小明", "STUDENT",
                List.of("account:read", "reservation:create"));
        when(authService.tokenLogin(any())).thenReturn(new LoginVO("jwt-token", "Bearer", 7200, user));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentNo":"2023001","password":"abc12345"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").value("jwt-token"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresIn").value(7200))
                .andExpect(jsonPath("$.data.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.data.user.permissions[1]").value("reservation:create"))
                .andExpect(jsonPath("$.data.user.password").doesNotExist())
                .andExpect(jsonPath("$.data.user.passwordHash").doesNotExist());

        verify(authService).tokenLogin(any());
    }

    @Test
    void login_usesUnifiedFailureMessage() throws Exception {
        when(authService.tokenLogin(any())).thenThrow(new ApiException(40101, "学号或密码错误"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentNo":"2023001","password":"wrong12345"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101))
                .andExpect(jsonPath("$.message").value("学号或密码错误"));
    }

    @Test
    void login_returnsGeneric500WithoutLeakingExceptionDetail() throws Exception {
        when(authService.tokenLogin(any()))
                .thenThrow(new RuntimeException("boom-detail-not-for-client"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentNo":"2023001","password":"abc12345"}
                                """))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(5000))
                .andExpect(jsonPath("$.message").value("服务器内部错误"))
                .andExpect(content().string(not(containsString("boom-detail-not-for-client"))));
    }

    @Test
    void login_rejectsMissingPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentNo":"2023001","password":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.message").value("请输入密码"));
    }

    @Test
    void me_returnsCurrentUserAndPermissions() throws Exception {
        User user = new User();
        user.setId(42L);
        user.setUsername("2023001");
        user.setStudentNo("2023001");
        user.setRealName("小明");
        user.setRole("STUDENT");
        AuthenticatedUser principal = AuthenticatedUser.from(user, List.of("account:read"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

        when(authService.getAuthUserVO(42L))
                .thenReturn(new AuthUserVO(42L, "2023001", "小明", "STUDENT",
                        List.of("account:read", "reservation:create")));

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.studentNo").value("2023001"))
                .andExpect(jsonPath("$.data.role").value("STUDENT"))
                .andExpect(jsonPath("$.data.permissions[0]").value("account:read"))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
    }

    @Test
    void login_isAlsoAvailableUnderV1Prefix() throws Exception {
        AuthUserVO user = new AuthUserVO(42L, "2023001", "小明", "STUDENT", List.of("account:read"));
        when(authService.tokenLogin(any())).thenReturn(new LoginVO("jwt-token", "Bearer", 7200, user));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentNo":"2023001","password":"abc12345"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").value("jwt-token"));
    }

    private void assertRegisterBadRequest(String body, String message) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.message").value(message));
    }
}
