package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.AccessLog;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * 审计日志数据访问对象。
 */
public interface AccessLogRepository extends JpaRepository<AccessLog, Long>, JpaSpecificationExecutor<AccessLog> {
    /**
     * 统计指定租户在某时间之后的权限检查次数，用于租户级请求频率策略。
     */
    long countByTenantIdAndActionAndAuthzModeAndCreatedAtGreaterThanEqual(
            Long tenantId,
            String action,
            String authzMode,
            LocalDateTime createdAt
    );

    /**
     * 统计指定用户在某租户、某时间之后的权限检查次数，用于用户级请求频率策略。
     */
    long countByUserIdAndTenantIdAndActionAndAuthzModeAndCreatedAtGreaterThanEqual(
            Long userId,
            Long tenantId,
            String action,
            String authzMode,
            LocalDateTime createdAt
    );
}
