package com.campus.lab;

import com.campus.lab.entity.AuditRecord;
import com.campus.lab.entity.Reservation;
import com.campus.lab.entity.SystemConfig;
import com.campus.lab.repository.AuditRecordRepository;
import com.campus.lab.repository.SystemConfigRepository;
import com.campus.lab.service.ReservationService;
import com.campus.lab.util.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 自动审批：默认关闭；开启后仅对通过全部校验的学生预约自动置为 APPROVED。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AutoApproveIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private SystemConfigRepository systemConfigRepository;

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private AuditRecordRepository auditRecordRepository;

    @Test
    @DisplayName("关闭自动审批时预约仍为待审核")
    void autoApproveDisabledKeepsPending() throws Exception {
        setAutoApprove(false);
        String date = LocalDate.now().plusDays(1).toString();
        mockMvc.perform(post("/api/v1/reservations")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(date, "16:00", "17:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    @DisplayName("开启自动审批后通过校验的预约直接通过并记录系统审核")
    void autoApproveCreatesApprovedReservation() throws Exception {
        setAutoApprove(true);
        String date = LocalDate.now().plusDays(1).toString();
        MvcResult result = mockMvc.perform(post("/api/v1/reservations")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(date, "14:00", "15:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andReturn();

        long id = new ObjectMapper().readTree(result.getResponse().getContentAsString())
                .path("data").path("id").asLong();
        Reservation reservation = reservationService.get(id);
        assertEquals("APPROVED", reservation.getStatus());
        assertEquals(0L, reservation.getAuditUserId());
        assertEquals("系统自动审批", reservation.getAuditUserName());

        List<AuditRecord> records = auditRecordRepository.findByReservationIdOrderByCreateTimeDesc(id);
        assertFalse(records.isEmpty());
        assertEquals("系统自动审批", records.get(0).getAuditorName());
        assertEquals("APPROVE", records.get(0).getAction());
        assertTrue(records.get(0).getReason().contains("自动审批"));
    }

    private void setAutoApprove(boolean enabled) {
        SystemConfig config = systemConfigRepository.findFirstByOrderByIdAsc().orElseThrow();
        config.setAutoApproveEnabled(enabled);
        systemConfigRepository.save(config);
    }

    private String body(String date, String start, String end) {
        return """
                {"labId":1,"reservationDate":"%s","startTime":"%s","endTime":"%s",
                 "title":"自动审批测试","purpose":"验证自动审批规则","participantCount":5}
                """.formatted(date, start, end);
    }

    private String bearer() {
        return "Bearer " + jwtUtil.generate(101L, "student_a", "STUDENT");
    }
}
