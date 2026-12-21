package com.campus.lab.service;

import com.campus.lab.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI 接口的进程内限流：每个用户每分钟最多 N 次。
 * 适用于单实例部署；多实例部署时应替换为 Redis。
 */
@Service
public class AiRateLimitService {

    private final int limitPerMinute;
    private final ConcurrentHashMap<Long, Deque<Long>> windows = new ConcurrentHashMap<>();

    public AiRateLimitService(@Value("${ai.rate-limit-per-minute:20}") int limitPerMinute) {
        this.limitPerMinute = Math.max(1, limitPerMinute);
    }

    public void check(Long userId) {
        if (userId == null) {
            return;
        }
        long now = System.currentTimeMillis();
        Deque<Long> window = windows.computeIfAbsent(userId, key -> new ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && now - window.peekFirst() >= 60_000L) {
                window.pollFirst();
            }
            if (window.size() >= limitPerMinute) {
                throw new ApiException(42901, "AI 请求过于频繁，请稍后再试");
            }
            window.addLast(now);
        }
    }
}
