package com.example.aiagentrbac.dto;

import com.example.aiagentrbac.entity.AccessLog;
import java.time.LocalDateTime;

public class AuditLogResponse {

    private LocalDateTime createdAt;
    private String username;
    private Long userId;
    private Long tenantId;
    private String action;
    private String resource;
    private String decision;
    private String reason;
    private String clientIp;
    private String detail;
    private String authzMode;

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
