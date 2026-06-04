package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.AccessLog;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AccessLogRepository extends JpaRepository<AccessLog, Long>, JpaSpecificationExecutor<AccessLog> {
    long countByTenantIdAndActionAndAuthzModeAndCreatedAtGreaterThanEqual(
            Long tenantId,
            String action,
            String authzMode,
            LocalDateTime createdAt
    );

    long countByUserIdAndTenantIdAndActionAndAuthzModeAndCreatedAtGreaterThanEqual(
            Long userId,
            Long tenantId,
            String action,
            String authzMode,
            LocalDateTime createdAt
    );
}
