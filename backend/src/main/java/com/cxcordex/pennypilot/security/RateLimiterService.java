package com.cxcordex.pennypilot.security;

import com.cxcordex.pennypilot.exception.RateLimitExceededException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimiterService {

    private final Map<String, Deque<Instant>> requestLogs = new ConcurrentHashMap<>();

    public void checkLimit(String bucket, String key, int maxRequests, Duration window, String errorMessage) {
        String compositeKey = bucket + ":" + key;
        Instant now = Instant.now();
        Instant cutoff = now.minus(window);

        Deque<Instant> timestamps = requestLogs.computeIfAbsent(compositeKey, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequests) {
                throw new RateLimitExceededException(errorMessage);
            }
            timestamps.addLast(now);
        }
    }
}
