package com.campus.lab;

import com.campus.lab.common.LoginUser;
import com.campus.lab.common.Role;
import com.campus.lab.entity.AuditLog;
import com.campus.lab.repository.AuditLogRepository;
import com.campus.lab.util.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 管理操作审计日志集成测试：同步落库、操作人、目标与 requestId。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuditLogIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    @DisplayName("预约审核写入 audit_logs，并带上请求 requestId")
    void reservationAuditWritesAuditLog() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/teacher/audits/1")
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + jwtUtil.generate(103L, "test_admin", Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\"}"))
                .andExpect(status().isOk())
                .andReturn();

        AuditLog log = onlyAudit("RESERVATION_AUDIT");
        assertThat(log.getOperatorId()).isEqualTo(103L);
        assertThat(log.getOperatorUsername()).isEqualTo("test_admin");
        assertThat(log.getTargetType()).isEqualTo("RESERVATION");
        assertThat(log.getTargetId()).isEqualTo(1L);
        assertThat(log.getRequestId()).isNotBlank()
                .isEqualTo(result.getResponse().getHeader("X-Request-Id"));
    }

    @Test
    @DisplayName("禁用用户写入 audit_logs")
    void disableUserWritesAuditLog() throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/users/101/toggle")
                        .session(adminSession()))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        AuditLog log = onlyAudit("USER_DISABLE");
        assertThat(log.getOperatorId()).isEqualTo(103L);
        assertThat(log.getTargetType()).isEqualTo("USER");
        assertThat(log.getTargetId()).isEqualTo(101L);
        assertThat(log.getRequestId()).isEqualTo(result.getResponse().getHeader("X-Request-Id"));
    }

    @Test
    @DisplayName("修改用户角色写入 audit_logs")
    void roleChangeWritesAuditLog() throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/users/save")
                        .session(adminSession())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("id", "101")
                        .param("username", "student_a")
                        .param("realName", "学生A")
                        .param("role", Role.TEACHER)
                        .param("studentNo", "9000001")
                        .param("department", "计算机学院"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        AuditLog log = onlyAudit("USER_ROLE_UPDATE");
        assertThat(log.getOperatorId()).isEqualTo(103L);
        assertThat(log.getTargetType()).isEqualTo("USER");
        assertThat(log.getTargetId()).isEqualTo(101L);
        assertThat(log.getDetail()).contains("STUDENT->TEACHER");
        assertThat(log.getRequestId()).isEqualTo(result.getResponse().getHeader("X-Request-Id"));
    }

    @Test
    @DisplayName("修改预约规则配置写入 audit_logs")
    void configUpdateWritesAuditLog() throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/settings")
                        .session(adminSession())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("maxDurationHours", "5")
                        .param("advanceDays", "8")
                        .param("bookingRules", "测试规则"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        AuditLog log = onlyAudit("SYSTEM_CONFIG_UPDATE");
        assertThat(log.getOperatorId()).isEqualTo(103L);
        assertThat(log.getTargetType()).isEqualTo("SYSTEM_CONFIG");
        assertThat(log.getTargetId()).isEqualTo(1L);
        assertThat(log.getDetail()).contains("maxDurationHours=5").contains("advanceDays=8");
        assertThat(log.getRequestId()).isEqualTo(result.getResponse().getHeader("X-Request-Id"));
    }

    private AuditLog onlyAudit(String action) {
        assertThat(auditLogRepository.findAll())
                .filteredOn(entry -> action.equals(entry.getAction()))
                .hasSize(1);
        return auditLogRepository.findAll().stream()
                .filter(entry -> action.equals(entry.getAction()))
                .findFirst()
                .orElseThrow();
    }

    private MockHttpSession adminSession() {
        LoginUser admin = new LoginUser();
        admin.setId(103L);
        admin.setUsername("test_admin");
        admin.setRealName("测试管理员");
        admin.setRole(Role.ADMIN);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loginUser", admin);
        return session;
    }
}
