package com.campus.lab.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoginAttemptServiceTest {

    @Test
    void locksAfterFiveFailuresAndCanBeReset() {
        LoginAttemptService service = new LoginAttemptService(true, 5, 10);
        for (int i = 0; i < 4; i++) {
            service.onFailure("student:1");
        }
        assertThat(service.isLocked("student:1")).isFalse();
        assertThat(service.failureCount("student:1")).isEqualTo(4);

        service.onFailure("student:1");
        assertThat(service.isLocked("student:1")).isTrue();
        assertThat(service.getLockMinutes()).isEqualTo(10);

        service.reset("student:1");
        assertThat(service.isLocked("student:1")).isFalse();
    }

    @Test
    void canBeDisabledForTestOrDevDebugging() {
        LoginAttemptService service = new LoginAttemptService(false, 5, 10);
        for (int i = 0; i < 10; i++) {
            service.onFailure("student:2");
        }
        assertThat(service.isLocked("student:2")).isFalse();
        assertThat(service.failureCount("student:2")).isZero();
    }
}
