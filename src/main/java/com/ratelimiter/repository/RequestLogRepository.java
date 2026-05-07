package com.ratelimiter.repository;

import com.ratelimiter.model.RequestLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface RequestLogRepository
        extends JpaRepository<RequestLog, Long> {

    List<RequestLog> findByClientIdAndEndpoint(
            Long clientId,
            String endpoint
    );

    Long countByClientIdAndWasAllowed(
            Long clientId,
            Boolean wasAllowed
    );
}