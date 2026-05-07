package com.ratelimiter;

import com.ratelimiter.service.algorithms.SlidingWindowLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SlidingWindowLimiterTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ZSetOperations<String, String> zSetOps;

    private SlidingWindowLimiter limiter;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(redisTemplate.opsForZSet())
                .thenReturn(zSetOps);
        limiter = new SlidingWindowLimiter(redisTemplate);
    }

    @Test
    void shouldAllowRequestWithinLimit() {
        // 3 requests in window, limit is 5
        when(zSetOps.removeRangeByScore(
                anyString(), anyDouble(), anyDouble()))
                .thenReturn(0L);
        when(zSetOps.size(anyString()))
                .thenReturn(3L);
        when(zSetOps.add(anyString(),
                anyString(), anyDouble()))
                .thenReturn(true);

        boolean result = limiter.isAllowed(
                "client1", "user1", "/login", 5, 60);

        assertTrue(result);
    }

    @Test
    void shouldBlockRequestWhenLimitExceeded() {
        // 5 requests already in window, limit is 5
        when(zSetOps.removeRangeByScore(
                anyString(), anyDouble(), anyDouble()))
                .thenReturn(0L);
        when(zSetOps.size(anyString()))
                .thenReturn(5L);

        boolean result = limiter.isAllowed(
                "client1", "user1", "/login", 5, 60);

        assertFalse(result);
    }

    @Test
    void shouldAllowWhenWindowIsEmpty() {
        // no requests in window yet
        when(zSetOps.removeRangeByScore(
                anyString(), anyDouble(), anyDouble()))
                .thenReturn(0L);
        when(zSetOps.size(anyString()))
                .thenReturn(0L);
        when(zSetOps.add(anyString(),
                anyString(), anyDouble()))
                .thenReturn(true);

        boolean result = limiter.isAllowed(
                "client1", "user1", "/login", 5, 60);

        assertTrue(result);
    }

    @Test
    void shouldAllowWhenRedisIsDown() {
        // Redis throws exception
        when(zSetOps.removeRangeByScore(
                anyString(), anyDouble(), anyDouble()))
                .thenThrow(
                        new RuntimeException("Redis down!"));

        boolean result = limiter.isAllowed(
                "client1", "user1", "/login", 5, 60);

        // should fail open
        assertTrue(result);
    }

    @Test
    void shouldReturnCorrectRemainingRequests() {
        // 2 requests in window, limit is 5
        when(zSetOps.removeRangeByScore(
                anyString(), anyDouble(), anyDouble()))
                .thenReturn(0L);
        when(zSetOps.size(anyString()))
                .thenReturn(2L);

        int remaining = limiter.getRemainingRequests(
                "client1", "user1", "/login", 5, 60);

        assertEquals(3, remaining);
    }

    @Test
    void shouldReturnZeroRemainingWhenLimitExceeded() {
        // 5 requests in window, limit is 5
        when(zSetOps.removeRangeByScore(
                anyString(), anyDouble(), anyDouble()))
                .thenReturn(0L);
        when(zSetOps.size(anyString()))
                .thenReturn(5L);

        int remaining = limiter.getRemainingRequests(
                "client1", "user1", "/login", 5, 60);

        assertEquals(0, remaining);
    }
}