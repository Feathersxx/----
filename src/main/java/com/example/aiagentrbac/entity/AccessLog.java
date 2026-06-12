/**
 * 文件主要作用：
 * 定义访问审计日志实体，记录权限检查、Agent 调用等行为的用户、租户、结果和原因。
 *
 * 调用流程图：
 * 1. AuthorizationService 或 AgentService 产生一次访问判定
 *    ↓
 * 2. 创建 AccessLog 并填入 userId、tenantId、action、resource、decision 等字段
 *    ↓
 * 3. AccessLogRepository.save(...) 持久化日志
 *    ↓
 * 4. @PrePersist 自动写入 createdAt
 *    ↓
 * 5. AuditLogService 查询日志并转换为 AuditLogResponse
 *    ↓
 * 6. 前端通过审计接口查看访问记录
 */
package com.example.aiagentrbac.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * 访问审计日志实体。
 */
@Entity
@Table(name = "access_logs")
public class AccessLog extends BaseEntity {

    /** 发起请求的用户 ID，未知用户使用 0。 */
    @Column(nullable = false)
    private Long userId;

    /** 发起请求的用户名。 */
    @Column(nullable = false, length = 64)
    private String username;

    /** 请求所属租户 ID，平台级请求使用 0。 */
    @Column(nullable = false)
    private Long tenantId;

    /** 审计动作，例如 check_permission:agent:invoke。 */
    @Column(nullable = false, length = 128)
    private String action;

    /** 被访问资源，通常为请求 URI。 */
    @Column(nullable = false, length = 255)
    private String resource;

    /** 判定结果，allow 或 deny。 */
    @Column(nullable = false, length = 32)
    private String decision;

    /** 判定原因。 */
    @Column(length = 512)
    private String reason;

    /** 客户端 IP 地址。 */
    @Column(length = 64)
    private String clientIp;

    /** 额外详情，通常为 JSON 字符串。 */
    @Column(length = 1000)
    private String detail;

    /** 产生该日志时的鉴权模式。 */
    @Column(length = 64)
    private String authzMode;

    /** 创建时间。 */
    @Column(nullable = false)
    private LocalDateTime createdAt;

    /**
     * 首次持久化前自动写入创建时间。
     */
    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getResource() {
        return resource;
    }

    public void setResource(String resource) {
        this.resource = resource;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getClientIp() {
        return clientIp;
    }

    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public String getAuthzMode() {
        return authzMode;
    }

    public void setAuthzMode(String authzMode) {
        this.authzMode = authzMode;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
