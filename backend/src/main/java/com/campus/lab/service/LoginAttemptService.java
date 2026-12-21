package com.campus.lab.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 登录失败次数限制（单实例内存实现）。
 * 同一账号/标识连续失败达到阈值后锁定；关闭开关或调用 reset 可便于 test/dev 调试。
 */
@Component
public class LoginAttemptService {

    private final boolean enabled;
    private final int maxFailures;
    private final long lockMillis;
    private final ConcurrentMap<String, Attempt> attempts = new ConcurrentHashMap<>();

    public LoginAttemptService(
            @Value("${security.login.lockout-enabled:true}") boolean enabled,
            @Value("${security.login.max-failures:5}") int maxFailures,
            @Value("${security.login.lock-minutes:10}") long lockMinutes) {
        this.enabled = enabled;
        this.maxFailures = Math.max(1, maxFailures);
        this.lockMillis = Math.max(1, lockMinutes) * 60_000L;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isLocked(String key) {
        if (!enabled || key == null) {
            return false;
        }
        Attempt attempt = attempts.get(key);
        if (attempt == null) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (attempt.lockedUntil() > now) {
            return true;
        }
        // 仅清理已经过期的锁定记录；仍在累计失败次数（lockedUntil == 0）的记录不能删除
        if (attempt.lockedUntil() > 0) {
            attempts.remove(key, attempt);
        }
        return false;
    }

    public void onFailure(String key) {
        if (!enabled || key == null) {
            return;
        }
        long now = System.currentTimeMillis();
        attempts.compute(key, (k, current) -> {
            if (current != null && current.lockedUntil() > now) {
                return current;
            }
            int failures = current == null || current.lockedUntil() > 0 ? 0 : current.failures();
            int next = failures + 1;
            long lockedUntil = next >= maxFailures ? now + lockMillis : 0L;
            return new Attempt(next, lockedUntil);
        });
    }

    public void onSuccess(String key) {
        if (key != null) {
            attempts.remove(key);
        }
    }

    public void reset(String key) {
        if (key != null) {
            attempts.remove(key);
        }
    }

    public void resetAll() {
        attempts.clear();
    }

    public long getLockMinutes() {
        return lockMillis / 60_000L;
    }

    public int failureCount(String key) {
        Attempt attempt = attempts.get(key);
        return attempt == null ? 0 : attempt.failures();
    }

    private record Attempt(int failures, long lockedUntil) {
    }
}
