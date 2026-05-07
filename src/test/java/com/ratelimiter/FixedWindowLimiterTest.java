package com.ratelimiter;

import com.ratelimiter.service.algorithms.FixedWindowLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FixedWindowLimiterTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOps;

    private FixedWindowLimiter limiter;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(redisTemplate.opsForValue())
                .thenReturn(valueOps);
        limiter = new FixedWindowLimiter(redisTemplate);
    }

    @Test
    void shouldAllowRequestWithinLimit() {
        // simulate counter at 3 (within limit of 5)
        when(valueOps.increment(anyString()))
                .thenReturn(3L);

        boolean result = limiter.isAllowed(
                "client1", "user1", "/login", 5, 60);

        assertTrue(result);
    }

    @Test
    void shouldBlockRequestWhenLimitExceeded() {
        // simulate counter at 6 (exceeded limit of 5)
        when(valueOps.increment(anyString()))
                .thenReturn(6L);

        boolean result = limiter.isAllowed(
                "client1", "user1", "/login", 5, 60);

        assertFalse(result);
    }

    @Test
    void shouldSetExpiryOnFirstRequest() {
        // simulate first request — counter is 1
        when(valueOps.increment(anyString()))
                .thenReturn(1L);

        limiter.isAllowed(
                "client1", "user1", "/login", 5, 60);

        // verify expiry was set
        verify(redisTemplate).expire(
                anyString(), eq(Duration.ofSeconds(60)));
    }

    @Test
    void shouldAllowWhenRedisIsDown() {
        // simulate Redis throwing exception
        when(valueOps.increment(anyString()))
                .thenThrow(new RuntimeException("Redis down!"));

        boolean result = limiter.isAllowed(
                "client1", "user1", "/login", 5, 60);

        // should fail open
        assertTrue(result);
    }

    @Test
    void shouldReturnCorrectRemainingRequests() {
        when(valueOps.get(anyString())).thenReturn("3");

        int remaining = limiter.getRemainingRequests(
                "client1", "user1", "/login", 5, 60);

        assertEquals(2, remaining);
    }
}