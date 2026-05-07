package com.ratelimiter.dto;

import com.ratelimiter.model.RateLimitRule.AlgorithmType;
import lombok.Data;
import lombok.Builder;

@Data
@Builder
public class RuleResponse {
    private Long id;
    private String endpoint;
    private Integer maxRequests;
    private Integer windowSeconds;
    private AlgorithmType algorithmType;
    private Boolean isActive;
    private String message;
}