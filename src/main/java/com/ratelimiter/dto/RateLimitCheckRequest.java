package com.ratelimiter.dto;

import lombok.Data;

@Data
public class RateLimitCheckRequest {
    private String apiKey;
    private String userId;
    private String endpoint;
}