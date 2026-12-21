package com.campus.lab.service;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证 OpenAI 兼容接口的请求路径与响应解析；使用本地临时 HTTP 服务，不访问真实外部模型。
 */
class AiLlmClientTest {

    @Test
    void parsesOpenAiCompatibleResponse() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", exchange -> {
            byte[] response = ("""
                    {"choices":[{"message":{"content":"测试回答"}}],"usage":{"total_tokens":42}}
                    """).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            AiLlmClient client = new AiLlmClient(true, baseUrl, "test-key", "test-model", 5, 200, 0.2);

            assertTrue(client.isAvailable());
            var answer = client.chat("system", "user");

            assertTrue(answer.isPresent());
            assertEquals("测试回答", answer.get().content());
            assertEquals(42, answer.get().totalTokens());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void missingApiKeyKeepsClientUnavailable() {
        AiLlmClient client = new AiLlmClient(true, "https://api.deepseek.com", "", "deepseek-chat", 5, 200, 0.2);

        assertFalse(client.isAvailable());
        assertTrue(client.chat("system", "user").isEmpty());
    }
}
