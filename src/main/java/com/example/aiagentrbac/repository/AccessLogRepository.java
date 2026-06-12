/**
 * 文件主要作用：
 * 提供审计日志的基础 CRUD、动态条件查询和请求频率统计查询。
 *
 * 调用流程图：
 * 1. AuthorizationService 或 AgentService 创建 AccessLog
 *    ↓
 * 2. 调用 AccessLogRepository.save(...) 写入审计日志
 *    ↓
 * 3. AuditLogService 调用 JpaSpecificationExecutor 条件查询日志
 *    ↓
 * 4. PolicyService 执行 request_rate 策略时统计近期日志次数
 *    ↓
 * 5. 统计结果决定请求频率策略是否放行
 *    ↓
 * 6. 查询结果转换为 AuditLogResponse 返回前端
 */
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
