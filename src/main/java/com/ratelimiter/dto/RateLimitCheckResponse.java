package com.ratelimiter.dto;

import lombok.Data;
import lombok.Builder;

@Data
@Builder
public class RateLimitCheckResponse {
    private boolean allowed;
    private int remainingRequests;
    private long resetAfterSeconds;
    private String message;
}