package com.ratelimiter.service.algorithms;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import java.time.Duration;

@Component
public class FixedWindowLimiter implements RateLimiterAlgorithm {

    private final RedisTemplate<String, String> redisTemplate;

    public FixedWindowLimiter(
            RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    // builds unique redis key for this user+endpoint
    private String buildKey(String clientId,
                            String userId,
                            String endpoint) {
        return "fixedwindow:" + clientId +
                ":" + userId + ":" + endpoint;
    }

    @Override

    public boolean isAllowed(String clientId,
                             String userId,
                             String endpoint,
                             int maxRequests,
                             int windowSeconds) {
        try {
            String key = buildKey(clientId, userId, endpoint);
            Long count = redisTemplate.opsForValue()
                    .increment(key);
            if (count == 1) {
                redisTemplate.expire(key,
                        Duration.ofSeconds(windowSeconds));
            }
            return count <= maxRequests;
        } catch (Exception e) {
            // Redis is down — fail open
            // log it so we know Redis is down
            System.err.println("Redis down! Failing open. "
                    + e.getMessage());
            return true;
        }
    }
    @Override
    public int getRemainingRequests(String clientId,
                                    String userId,
                                    String endpoint,
                                    int maxRequests,
                                    int windowSeconds) {
    try {
        String key = buildKey(clientId, userId, endpoint);
        String value = redisTemplate.opsForValue().get(key);

        if (value == null) return maxRequests;

        int used = Integer.parseInt(value);
        return Math.max(0, maxRequests - used);
    }
    catch (Exception e) {
        return maxRequests;
    }
    }

    @Override
    public long getResetAfterSeconds(String clientId,
                                     String userId,
                                     String endpoint,
                                     int windowSeconds) {
    try {
        String key = buildKey(clientId, userId, endpoint);
        Long ttl = redisTemplate.getExpire(key);
        return ttl != null && ttl > 0 ? ttl : 0;
    }
    catch (Exception e) {
        // Redis down — return window as fallback
        return windowSeconds;
    }
    }
}