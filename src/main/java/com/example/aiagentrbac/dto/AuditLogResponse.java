/**
 * 文件主要作用：
 * 表示审计日志查询接口的响应数据，将 AccessLog 实体转换为前端可展示字段。
 *
 * 调用流程图：
 * 1. 前端请求 /api/audit/logs
 *    ↓
 * 2. AuditController 完成 audit:read 权限校验
 *    ↓
 * 3. AuditLogService 查询 AccessLog 列表
 *    ↓
 * 4. 对每条日志调用 AuditLogResponse.fromEntity(...)
 *    ↓
 * 5. 复制时间、用户、租户、动作、结果、原因、IP 和详情字段
 *    ↓
 * 6. 返回给前端展示审计记录
 */
package com.example.aiagentrbac.dto;

import com.example.aiagentrbac.entity.AccessLog;
import java.time.LocalDateTime;

/**
 * 审计日志查询响应。
 */
public class AuditLogResponse {

    /** 日志创建时间。 */
    private LocalDateTime createdAt;

    /** 发起请求的用户名。 */
    private String username;

    /** 发起请求的用户 ID。 */
    private Long userId;

    /** 请求所属租户 ID。 */
    private Long tenantId;

    /** 审计动作。 */
    private String action;

    /** 被访问资源。 */
    private String resource;

    /** 判定结果。 */
    private String decision;

    /** 判定原因。 */
    private String reason;

    /** 客户端 IP。 */
    private String clientIp;

    /** 附加详情。 */
    private String detail;

    /** 产生日志时的鉴权模式。 */
    private String authzMode;

    /**
     * 从审计日志实体转换为响应 DTO。
     */
    public static AuditLogResponse fromEntity(AccessLog entity) {
        AuditLogResponse response = new AuditLogResponse();
        response.setCreatedAt(entity.getCreatedAt());
        response.setUsername(entity.getUsername());
        response.setUserId(entity.getUserId());
        response.setTenantId(entity.getTenantId());
        response.setAction(entity.getAction());
        response.setResource(entity.getResource());
        response.setDecision(entity.getDecision());
        response.setReason(entity.getReason());
        response.setClientIp(entity.getClientIp());
        response.setDetail(entity.getDetail());
        response.setAuthzMode(entity.getAuthzMode());
        return response;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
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
}
