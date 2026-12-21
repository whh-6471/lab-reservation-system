package com.campus.lab.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

    private static final String TEST_SECRET = "test-secret-key-with-at-least-32-bytes-123456";

    @Test
    void tokenIsValidForTwoHoursAndCarriesIdentity() {
        JwtUtil jwtUtil = new JwtUtil(TEST_SECRET, 120);
        assertThat(jwtUtil.getExpireSeconds()).isEqualTo(7200);

        String token = jwtUtil.generate(42L, "2023001", "STUDENT");
        JwtUtil.TokenPayload payload = jwtUtil.verify(token);

        assertThat(payload.userId()).isEqualTo(42L);
        assertThat(payload.username()).isEqualTo("2023001");
        assertThat(payload.role()).isEqualTo("STUDENT");

        String[] parts = token.split("\\.");
        assertThat(parts).hasSize(3);
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtUtil jwtUtil = new JwtUtil(TEST_SECRET, 120);
        String token = jwtUtil.generate(42L, "2023001", "STUDENT");
        // 改签名段中间字符；改最后一个字符可能只改变 Base64 未使用位，导致篡改未被检测
        int position = token.lastIndexOf('.') + 10;
        char original = token.charAt(position);
        char replacement = original == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, position) + replacement + token.substring(position + 1);

        assertThatThrownBy(() -> jwtUtil.verify(tampered))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shortSecretIsRejected() {
        assertThatThrownBy(() -> new JwtUtil("too-short", 120))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");
    }

    @Test
    void nonPositiveExpiryIsRejected() {
        assertThatThrownBy(() -> new JwtUtil(TEST_SECRET, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("expire-minutes");
    }
}
