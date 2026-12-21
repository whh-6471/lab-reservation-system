package com.campus.lab;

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

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * AI 接口集成测试：无密钥时走规则兜底；推荐结果由后端规则计算。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiAssistantIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    @DisplayName("学生可以查看 AI 状态并使用规则问答兜底")
    void chatFallsBackToRules() throws Exception {
        mockMvc.perform(get("/api/v1/ai/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(101L, "student_a", "STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.enabled").value(false))
                .andExpect(jsonPath("$.data.mode").value("rule"));

        mockMvc.perform(post("/api/v1/ai/chat")
                        .header(HttpHeaders.AUTHORIZATION, bearer(101L, "student_a", "STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"实验室预约规则是什么？\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.fallback").value(true))
                .andExpect(jsonPath("$.data.answer").value(org.hamcrest.Matchers.containsString("规则回答模式")))
                .andExpect(jsonPath("$.data.sources").isArray());
    }

    @Test
    @DisplayName("AI 推荐按规则返回实验室与空闲时段")
    void recommendUsesDeterministicRules() throws Exception {
        String date = LocalDate.now().plusDays(1).toString();
        mockMvc.perform(post("/api/v1/ai/recommend")
                        .header(HttpHeaders.AUTHORIZATION, bearer(101L, "student_a", "STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"" + date
                                + "\",\"participantCount\":10,\"preference\":\"安全\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.fallback").value(true))
                .andExpect(jsonPath("$.data.items[0].labId").value(1))
                .andExpect(jsonPath("$.data.items[0].score").isNumber())
                .andExpect(jsonPath("$.data.items[0].availableSlots").isArray());
    }

    private String bearer(long userId, String username, String role) {
        return "Bearer " + jwtUtil.generate(userId, username, role);
    }
}
