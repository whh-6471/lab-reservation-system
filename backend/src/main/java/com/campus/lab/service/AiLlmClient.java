package com.campus.lab.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * OpenAI 兼容的大模型客户端。
 * 只负责单轮 chat/completions 调用；密钥不进入日志、前端或数据库。
 * AI_ENABLED 未开启或缺少 AI_API_KEY 时，isAvailable() 返回 false，由上层走规则兜底。
 */
@Slf4j
@Component
public class AiLlmClient {

    private final boolean enabled;
    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int timeoutSeconds;
    private final int maxTokens;
    private final double temperature;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient;

    public AiLlmClient(
            @Value("${ai.enabled:false}") boolean enabled,
            @Value("${ai.base-url:https://api.deepseek.com}") String baseUrl,
            @Value("${ai.api-key:}") String apiKey,
            @Value("${ai.model:deepseek-chat}") String model,
            @Value("${ai.timeout-seconds:20}") int timeoutSeconds,
            @Value("${ai.max-tokens:800}") int maxTokens,
            @Value("${ai.temperature:0.2}") double temperature) {
        this.enabled = enabled;
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model == null || model.isBlank() ? "deepseek-chat" : model.trim();
        this.timeoutSeconds = Math.max(1, timeoutSeconds);
        this.maxTokens = Math.max(100, maxTokens);
        this.temperature = temperature;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.min(this.timeoutSeconds, 10)))
                .build();
    }

    /** 只有在启用、配置了地址、模型和密钥时才真正调用外部接口。 */
    public boolean isAvailable() {
        return enabled && !baseUrl.isBlank() && !apiKey.isBlank() && !model.isBlank();
    }

    public String getModel() {
        return model;
    }

    /**
     * 调用一次 chat/completions，失败时返回 Optional.empty()，不把底层异常暴露给用户。
     */
    public Optional<LlmAnswer> chat(String systemPrompt, String userPrompt) {
        if (!isAvailable()) {
            return Optional.empty();
        }
        try {
            String endpoint = endpoint();
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", model);
            payload.put("messages", List.of(
                    Map.of("role", "system", "content", systemPrompt),
                    Map.of("role", "user", "content", userPrompt)));
            payload.put("temperature", temperature);
            payload.put("max_tokens", maxTokens);
            payload.put("stream", false);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(payload), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("AI 接口调用失败，HTTP {}", response.statusCode());
                return Optional.empty();
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.size() == 0) {
                log.warn("AI 接口返回没有 choices");
                return Optional.empty();
            }
            String content = choices.get(0).path("message").path("content").asString("");
            if (content == null || content.isBlank()) {
                log.warn("AI 接口返回空内容");
                return Optional.empty();
            }
            int tokens = root.path("usage").path("total_tokens").asInt(0);
            return Optional.of(new LlmAnswer(content.trim(), model, tokens));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("AI 调用被中断");
            return Optional.empty();
        } catch (Exception e) {
            // 不输出请求体、提示词或密钥，避免日志泄漏
            log.warn("AI 调用异常: {}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    private String endpoint() {
        String base = baseUrl;
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.endsWith("/chat/completions")) {
            return base;
        }
        return base + "/chat/completions";
    }

    /** 单次模型回答。 */
    public record LlmAnswer(String content, String model, int totalTokens) {
    }
}
