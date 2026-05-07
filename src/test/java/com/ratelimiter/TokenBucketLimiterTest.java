package com.ratelimiter;

import com.ratelimiter.service.algorithms.TokenBucketLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TokenBucketLimiterTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOps;

    private TokenBucketLimiter limiter;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(redisTemplate.opsForValue())
                .thenReturn(valueOps);
        limiter = new TokenBucketLimiter(redisTemplate);
    }

    @Test
    void shouldAllowFirstRequestWithFullBucket() {
        // no existing tokens — first request
        when(valueOps.get(anyString())).thenReturn(null);

        boolean result = limiter.isAllowed(
                "client1", "user1", "/login", 5, 60);

        assertTrue(result);
    }

    @Test
    void shouldBlockWhenBucketIsEmpty() {
        // bucket has 0 tokens
        when(valueOps.get(contains("tokens")))
                .thenReturn("0.0");
        when(valueOps.get(contains("time")))
                .thenReturn(String.valueOf(
                        System.currentTimeMillis() / 1000));

        boolean result = limiter.isAllowed(
                "client1", "user1", "/login", 5, 60);

        assertFalse(result);
    }

    @Test
    void shouldAllowWhenRedisIsDown() {
        when(valueOps.get(anyString()))
                .thenThrow(
                        new RuntimeException("Redis down!"));

        boolean result = limiter.isAllowed(
                "client1", "user1", "/login", 5, 60);

        assertTrue(result);
    }

    @Test
    void shouldReturnMaxRequestsWhenRedisDown() {
        when(valueOps.get(anyString()))
                .thenThrow(
                        new RuntimeException("Redis down!"));

        int remaining = limiter.getRemainingRequests(
                "client1", "user1", "/login", 5, 60);

        assertEquals(5, remaining);
    }
}