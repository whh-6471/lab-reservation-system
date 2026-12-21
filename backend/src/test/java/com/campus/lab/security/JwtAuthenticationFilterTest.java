package com.campus.lab.security;

import com.campus.lab.entity.User;
import com.campus.lab.service.AuthService;
import com.campus.lab.util.JwtUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuthService authService;

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(jwtUtil, authService);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validTokenLoadsUserRoleAndPermissionsIntoSecurityContext() throws Exception {
        User user = user();
        AuthenticatedUser principal = AuthenticatedUser.from(user, List.of("lab:read", "reservation:create"));
        when(jwtUtil.verify("token")).thenReturn(new JwtUtil.TokenPayload(42L, "2023001", "STUDENT"));
        when(authService.loadAuthenticatedUser(42L)).thenReturn(principal);

        MockHttpServletRequest request = apiRequest();
        request.addHeader("Authorization", "Bearer token");
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> chainCalled.set(true));

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(chainCalled).isTrue();
        assertThat(authentication).isNotNull();
        assertThat(authentication.getPrincipal()).isSameAs(principal);
        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_STUDENT", "lab:read", "reservation:create");
    }

    @Test
    void invalidTokenLeavesSecurityContextEmpty() throws Exception {
        when(jwtUtil.verify("bad-token")).thenThrow(new IllegalArgumentException("Token 签名校验失败"));
        MockHttpServletRequest request = apiRequest();
        request.addHeader("Authorization", "Bearer bad-token");
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> chainCalled.set(true));

        assertThat(chainCalled).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void missingBearerHeaderSkipsTokenParsing() throws Exception {
        MockHttpServletRequest request = apiRequest();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> chainCalled.set(true));

        assertThat(chainCalled).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(jwtUtil, authService);
    }

    @Test
    void nonApiRequestIsNotFiltered() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/login");
        request.addHeader("Authorization", "Bearer token");
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> chainCalled.set(true));

        assertThat(chainCalled).isTrue();
        verifyNoInteractions(jwtUtil, authService);
    }

    private MockHttpServletRequest apiRequest() {
        return new MockHttpServletRequest("GET", "/api/v1/labs");
    }

    private User user() {
        User user = new User();
        user.setId(42L);
        user.setUsername("2023001");
        user.setStudentNo("2023001");
        user.setRealName("小明");
        user.setRole("STUDENT");
        user.setStatus(1);
        return user;
    }
}
