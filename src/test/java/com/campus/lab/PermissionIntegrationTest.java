package com.campus.lab;

import com.campus.lab.util.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 权限越权集成测试。
 *
 * 当前仓库是实验室预约系统，没有商品、订单、用户角色管理接口，
 * 因此把原需求中的 7 个场景等价映射到已有的预约 / 教师审核 / 管理端接口：
 * 1. 未登录发布商品 -> 未登录提交预约；
 * 2. 学生审核商品 -> 学生审核预约；
 * 3. 学生 A 修改学生 B 的商品 -> 学生 A 取消学生 B 的预约；
 * 4. 管理员发布商品 -> 管理员提交预约；
 * 5. 学生调用管理员角色管理接口 -> 学生调用管理员设备状态修改接口；
 * 6. 伪造或过期 Token -> 同一场景；
 * 7. 学生 A 查看学生 B 的订单详情 -> 学生 A 查看学生 B 的预约详情。
 *
 * 使用独立 test Profile 与内存 H2 测试库，不连接开发库 lab_reservation。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PermissionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Value("${security.jwt.secret}")
    private String jwtSecret;

    @Test
    @Order(1)
    @DisplayName("1. 未登录提交预约 -> 401 / 1002")
    void case01_unauthenticatedCreateReservation() throws Exception {
        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validReservationBody()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    @Order(2)
    @DisplayName("2. 学生审核预约 -> 403 / 1003")
    void case02_studentAuditReservation() throws Exception {
        mockMvc.perform(post("/api/v1/teacher/audits/1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(101L, "student_a", "STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1003));
    }

    @Test
    @Order(3)
    @DisplayName("3. 学生 A 取消学生 B 的预约 -> 403 / 1003")
    void case03_studentACancelStudentBReservation() throws Exception {
        mockMvc.perform(post("/api/v1/reservations/1/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(101L, "student_a", "STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"越权取消测试\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1003));
    }

    @Test
    @Order(4)
    @DisplayName("4. 管理员提交预约 -> 403 / 1003")
    void case04_adminCreateReservation() throws Exception {
        mockMvc.perform(post("/api/v1/reservations")
                        .header(HttpHeaders.AUTHORIZATION, bearer(103L, "test_admin", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validReservationBody()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1003));
    }

    @Test
    @Order(5)
    @DisplayName("5. 学生修改管理员维护的设备状态 -> 403 / 1003")
    void case05_studentModifyAdminResource() throws Exception {
        mockMvc.perform(patch("/api/v1/admin/equipments/1/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(101L, "student_a", "STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REPAIRING\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1003));
    }

    @Test
    @Order(6)
    @DisplayName("6. 伪造或过期 JWT -> 401 / 1002")
    void case06_forgedOrExpiredToken() throws Exception {
        String validToken = jwtUtil.generate(101L, "student_a", "STUDENT");
        int signatureStart = validToken.lastIndexOf('.') + 1;
        char original = validToken.charAt(signatureStart);
        char replacement = original == 'A' ? 'B' : 'A';
        String forgedToken = validToken.substring(0, signatureStart)
                + replacement + validToken.substring(signatureStart + 1);

        mockMvc.perform(get("/api/v1/labs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + forgedToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));

        mockMvc.perform(get("/api/v1/labs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    @Order(7)
    @DisplayName("7. 学生 A 查看学生 B 的预约详情 -> 403 / 1003")
    void case07_studentAViewStudentBReservationDetail() throws Exception {
        mockMvc.perform(get("/api/v1/reservations/1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(101L, "student_a", "STUDENT")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1003));
    }

    private String bearer(long userId, String username, String role) {
        return "Bearer " + jwtUtil.generate(userId, username, role);
    }

    private String validReservationBody() {
        return """
                {
                  "labId": 1,
                  "reservationDate": "2099-01-01",
                  "startTime": "10:00",
                  "endTime": "11:00",
                  "title": "权限测试预约",
                  "purpose": "权限集成测试",
                  "participantCount": 1
                }
                """;
    }

    private String expiredToken() throws Exception {
        long now = Instant.now().getEpochSecond();
        String header = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9";
        String payload = "{\"sub\":\"101\",\"username\":\"student_a\",\"role\":\"STUDENT\","
                + "\"iat\":" + (now - 7200) + ",\"exp\":" + (now - 3600) + "}";
        String body = header + "." + base64Url(payload.getBytes(StandardCharsets.UTF_8));

        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return body + "." + base64Url(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }

    private String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
