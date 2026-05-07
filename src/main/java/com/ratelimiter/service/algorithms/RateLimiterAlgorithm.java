package com.ratelimiter.service.algorithms;

public interface RateLimiterAlgorithm {

    boolean isAllowed(String clientId,
                      String userId,
                      String endpoint,
                      int maxRequests,
                      int windowSeconds);

    int getRemainingRequests(String clientId,
                             String userId,
                             String endpoint,
                             int maxRequests,
                             int windowSeconds);

    long getResetAfterSeconds(String clientId,
                              String userId,
                              String endpoint,
                              int windowSeconds);
}