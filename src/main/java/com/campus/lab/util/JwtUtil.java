package com.campus.lab.util;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

/**
 * JWT 签发（HS256）
 * 只负责生成，校验留给后续的鉴权过滤器
 */
@Component
public class JwtUtil {

    /** {"alg":"HS256","typ":"JWT"} 的 Base64URL 编码 */
    private static final String HEADER = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9";

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final byte[] secret;
    private final long expireSeconds;

    public JwtUtil(@Value("${security.jwt.secret}") String secret,
                   @Value("${security.jwt.expire-minutes:120}") long expireMinutes) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("security.jwt.secret 长度不足 32 字节，无法安全签发 Token");
        }
        if (expireMinutes <= 0) {
            throw new IllegalStateException("security.jwt.expire-minutes 必须大于 0");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expireSeconds = expireMinutes * 60;
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }

    public String generate(Long userId, String username, String role) {
        long now = Instant.now().getEpochSecond();
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("sub", String.valueOf(userId));
        payload.put("username", username);
        payload.put("role", role);
        payload.put("iat", now);
        payload.put("exp", now + expireSeconds);

        String body = HEADER + "." + base64Url(payload.toString().getBytes(StandardCharsets.UTF_8));
        return body + "." + base64Url(sign(body));
    }

    private byte[] sign(String content) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Token 签发失败", e);
        }
    }

    private String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * 校验签名与过期时间，返回载荷
     * 校验失败统一抛 IllegalArgumentException，由调用方转成 401
     */
    public TokenPayload verify(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token 为空");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3 || !HEADER.equals(parts[0])) {
            throw new IllegalArgumentException("Token 格式不正确");
        }
        byte[] expected = sign(parts[0] + "." + parts[1]);
        byte[] actual;
        try {
            actual = Base64.getUrlDecoder().decode(parts[2]);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Token 签名编码不合法");
        }
        if (!MessageDigest.isEqual(expected, actual)) {
            throw new IllegalArgumentException("Token 签名校验失败");
        }
        JsonNode payload = objectMapper.readTree(
                new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8));
        if (payload.path("exp").asLong(0) <= Instant.now().getEpochSecond()) {
            throw new IllegalArgumentException("Token 已过期");
        }
        return new TokenPayload(
                Long.valueOf(payload.path("sub").asString()),
                payload.path("username").asString(),
                payload.path("role").asString());
    }

    /** 校验通过后的载荷 */
    public record TokenPayload(Long userId, String username, String role) {
    }
}
