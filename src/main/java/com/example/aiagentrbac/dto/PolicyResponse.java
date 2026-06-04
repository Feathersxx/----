package com.example.aiagentrbac.dto;

import com.example.aiagentrbac.entity.PolicyConstraint;
import java.time.LocalDateTime;

public class PolicyResponse {

    private Long id;
    private Long tenantId;
    private String permissionCode;
    private String constraintType;
    private String value;
    private boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static PolicyResponse fromEntity(PolicyConstraint policyConstraint) {
        PolicyResponse response = new PolicyResponse();
        response.setId(policyConstraint.getId());
        response.setTenantId(policyConstraint.getTenant().getId());
        response.setPermissionCode(policyConstraint.getPermissionCode());
        response.setConstraintType(policyConstraint.getConstraintType());
        response.setValue(policyConstraint.getValue());
        response.setEnabled(policyConstraint.isEnabled());
        response.setCreatedAt(policyConstraint.getCreatedAt());
        response.setUpdatedAt(policyConstraint.getUpdatedAt());
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public String getPermissionCode() {
        return permissionCode;
    }

    public void setPermissionCode(String permissionCode) {
        this.permissionCode = permissionCode;
    }

    public String getConstraintType() {
        return constraintType;
    }

    public void setConstraintType(String constraintType) {
        this.constraintType = constraintType;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
