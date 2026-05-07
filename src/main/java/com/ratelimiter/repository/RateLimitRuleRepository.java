package com.ratelimiter.repository;

import com.ratelimiter.model.RateLimitRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface RateLimitRuleRepository
        extends JpaRepository<RateLimitRule, Long> {

    Optional<RateLimitRule> findByClientIdAndEndpoint(
            Long clientId,
            String endpoint
    );
}