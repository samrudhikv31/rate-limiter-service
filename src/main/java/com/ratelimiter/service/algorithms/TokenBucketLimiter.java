package com.ratelimiter.service.algorithms;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.time.Instant;

@Component
public class TokenBucketLimiter implements RateLimiterAlgorithm {

    private final RedisTemplate<String, String> redisTemplate;

    public TokenBucketLimiter(
            RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    private String buildTokenKey(String clientId,
                                 String userId,
                                 String endpoint) {
        return "tokenbucket:tokens:" + clientId +
                ":" + userId + ":" + endpoint;
    }

    private String buildTimeKey(String clientId,
                                String userId,
                                String endpoint) {
        return "tokenbucket:time:" + clientId +
                ":" + userId + ":" + endpoint;
    }


    @Override
    public boolean isAllowed(String clientId,
                             String userId,
                             String endpoint,
                             int maxRequests,
                             int windowSeconds) {
        try {
            String tokenKey = buildTokenKey(
                    clientId, userId, endpoint);
            String timeKey = buildTimeKey(
                    clientId, userId, endpoint);

            long now = Instant.now().getEpochSecond();

            String tokenStr = redisTemplate.opsForValue()
                    .get(tokenKey);
            String timeStr = redisTemplate.opsForValue()
                    .get(timeKey);

            double tokens;
            long lastRefill;

            if (tokenStr == null || timeStr == null) {
                tokens = maxRequests;
                lastRefill = now;
            } else {
                tokens = Double.parseDouble(tokenStr);
                lastRefill = Long.parseLong(timeStr);
            }

            double refillRate = (double) maxRequests
                    / windowSeconds;
            long timePassed = now - lastRefill;
            tokens = Math.min(maxRequests,
                    tokens + timePassed * refillRate);

            if (tokens >= 1) {
                tokens -= 1;
                redisTemplate.opsForValue().set(
                        tokenKey,
                        String.valueOf(tokens),
                        Duration.ofSeconds(windowSeconds * 2L)
                );
                redisTemplate.opsForValue().set(
                        timeKey,
                        String.valueOf(now),
                        Duration.ofSeconds(windowSeconds * 2L)
                );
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
            String tokenKey = buildTokenKey(
                    clientId, userId, endpoint);
            String tokenStr = redisTemplate.opsForValue()
                    .get(tokenKey);
            if (tokenStr == null) return maxRequests;
            return (int) Math.floor(
                    Double.parseDouble(tokenStr));
        } catch (Exception e) {
            return maxRequests;
        }
    }

    @Override
    public long getResetAfterSeconds(String clientId,
                                     String userId,
                                     String endpoint,
                                     int windowSeconds) {
        // tokens refill continuously
        // so reset is always within 1 window
        return windowSeconds;
    }
}