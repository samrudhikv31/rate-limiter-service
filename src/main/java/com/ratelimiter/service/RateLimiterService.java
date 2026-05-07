package com.ratelimiter.service;

import com.ratelimiter.dto.RateLimitCheckRequest;
import com.ratelimiter.dto.RateLimitCheckResponse;
import com.ratelimiter.model.Client;
import com.ratelimiter.model.RateLimitRule;
import com.ratelimiter.model.RequestLog;
import com.ratelimiter.repository.ClientRepository;
import com.ratelimiter.repository.RateLimitRuleRepository;
import com.ratelimiter.repository.RequestLogRepository;
import com.ratelimiter.service.algorithms.FixedWindowLimiter;
import com.ratelimiter.service.algorithms.SlidingWindowLimiter;
import com.ratelimiter.service.algorithms.TokenBucketLimiter;
import com.ratelimiter.service.algorithms.RateLimiterAlgorithm;
import org.springframework.stereotype.Service;

@Service
public class RateLimiterService {

    private final ClientRepository clientRepository;
    private final RateLimitRuleRepository ruleRepository;
    private final RequestLogRepository requestLogRepository;
    private final FixedWindowLimiter fixedWindowLimiter;
    private final SlidingWindowLimiter slidingWindowLimiter;
    private final TokenBucketLimiter tokenBucketLimiter;

    public RateLimiterService(
            ClientRepository clientRepository,
            RateLimitRuleRepository ruleRepository,
            RequestLogRepository requestLogRepository,
            FixedWindowLimiter fixedWindowLimiter,
            SlidingWindowLimiter slidingWindowLimiter,
            TokenBucketLimiter tokenBucketLimiter) {
        this.clientRepository = clientRepository;
        this.ruleRepository = ruleRepository;
        this.requestLogRepository = requestLogRepository;
        this.fixedWindowLimiter = fixedWindowLimiter;
        this.slidingWindowLimiter = slidingWindowLimiter;
        this.tokenBucketLimiter = tokenBucketLimiter;
    }

    public RateLimitCheckResponse checkLimit(
            RateLimitCheckRequest request) {

        // find client by api key
        Client client = clientRepository
                .findByApiKey(request.getApiKey())
                .orElseThrow(() -> new RuntimeException(
                        "Invalid API key"));

        // check if client is active
        if (!client.getIsActive()) {
            throw new RuntimeException(
                    "Client account is disabled");
        }

        // find rule for this endpoint
        RateLimitRule rule = ruleRepository
                .findByClientIdAndEndpoint(
                        client.getId(),
                        request.getEndpoint())
                .orElseThrow(() -> new RuntimeException(
                        "No rule found for this endpoint"));

        // pick the right algorithm
        RateLimiterAlgorithm algorithm =
                getAlgorithm(rule.getAlgorithmType());

        String clientId = client.getApiKey();
        String userId = request.getUserId();
        String endpoint = request.getEndpoint();
        int maxRequests = rule.getMaxRequests();
        int windowSeconds = rule.getWindowSeconds();

        // check if allowed
        boolean allowed = algorithm.isAllowed(
                clientId, userId, endpoint,
                maxRequests, windowSeconds);

        // get remaining and reset time
        int remaining = algorithm.getRemainingRequests(
                clientId, userId, endpoint,
                maxRequests, windowSeconds);

        long resetAfter = algorithm.getResetAfterSeconds(
                clientId, userId, endpoint, windowSeconds);

        // log this request to MySQL
        RequestLog log = new RequestLog();
        log.setClient(client);
        log.setUserIdentifier(userId);
        log.setEndpoint(endpoint);
        log.setWasAllowed(allowed);
        requestLogRepository.save(log);

        // build response
        return RateLimitCheckResponse.builder()
                .allowed(allowed)
                .remainingRequests(remaining)
                .resetAfterSeconds(resetAfter)
                .message(allowed
                        ? "Request allowed"
                        : "Rate limit exceeded. Try after "
                        + resetAfter + " seconds")
                .build();
    }

    // pick algorithm based on rule setting
    private RateLimiterAlgorithm getAlgorithm(
            RateLimitRule.AlgorithmType type) {
        return switch (type) {
            case FIXED_WINDOW -> fixedWindowLimiter;
            case SLIDING_WINDOW -> slidingWindowLimiter;
            case TOKEN_BUCKET -> tokenBucketLimiter;
        };
    }
}