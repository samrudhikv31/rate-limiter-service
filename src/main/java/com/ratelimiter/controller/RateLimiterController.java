package com.ratelimiter.controller;

import com.ratelimiter.dto.*;
import com.ratelimiter.service.ClientService;
import com.ratelimiter.service.RateLimiterService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class RateLimiterController {

    private final ClientService clientService;
    private final RateLimiterService rateLimiterService;

    public RateLimiterController(
            ClientService clientService,
            RateLimiterService rateLimiterService) {
        this.clientService = clientService;
        this.rateLimiterService = rateLimiterService;
    }

    // Register client — no JWT needed
    @PostMapping("/register")
    public ResponseEntity<RegisterClientResponse> register(
            @RequestBody RegisterClientRequest request) {
        RegisterClientResponse response =
                clientService.register(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Create rule — JWT needed
    @PostMapping("/rules")
    public ResponseEntity<RuleResponse> createRule(
            @RequestBody CreateRuleRequest request) {
        RuleResponse response =
                clientService.createRule(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Check rate limit — JWT needed
    @PostMapping("/check")
    public ResponseEntity<RateLimitCheckResponse> checkLimit(
            @RequestBody RateLimitCheckRequest request) {
        RateLimitCheckResponse response =
                rateLimiterService.checkLimit(request);

        if (!response.isAllowed()) {
            return ResponseEntity
                    .status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(response);
        }

        return ResponseEntity.ok(response);
    }

    // Health check
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok(
                "Rate Limiter Service is running!");
    }
}