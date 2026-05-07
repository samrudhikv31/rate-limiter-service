package com.ratelimiter.service.algorithms;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.time.Instant;

@Component
public class SlidingWindowLimiter implements RateLimiterAlgorithm {

    private final RedisTemplate<String, String> redisTemplate;

    public SlidingWindowLimiter(
            RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    private String buildKey(String clientId,
                            String userId,
                            String endpoint) {
        return "slidingwindow:" + clientId +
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
            long now = Instant.now().toEpochMilli();
            long windowStart = now - (windowSeconds * 1000L);

            redisTemplate.opsForZSet()
                    .removeRangeByScore(key, 0, windowStart);

            Long count = redisTemplate.opsForZSet().size(key);
            if (count == null) count = 0L;

            if (count < maxRequests) {
                redisTemplate.opsForZSet()
                        .add(key,
                                String.valueOf(now),
                                now);
                redisTemplate.expire(key,
                        Duration.ofSeconds(windowSeconds * 2L));
                return true;
            }
            return false;
        } catch (Exception e) {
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
        long now = Instant.now().toEpochMilli();
        long windowStart = now - (windowSeconds * 1000L);

        redisTemplate.opsForZSet()
                .removeRangeByScore(key, 0, windowStart);

        Long count = redisTemplate.opsForZSet().size(key);
        if (count == null) count = 0L;

        return Math.max(0, maxRequests - count.intValue());
    } catch (Exception e) {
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