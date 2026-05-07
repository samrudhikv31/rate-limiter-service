package com.ratelimiter.dto;

import com.ratelimiter.model.RateLimitRule.AlgorithmType;
import lombok.Data;

@Data
public class CreateRuleRequest {
    private String apiKey;
    private String endpoint;
    private Integer maxRequests;
    private Integer windowSeconds;
    private AlgorithmType algorithmType;
}