/**
 * 文件主要作用：
 * 表示策略约束接口的响应数据，把 PolicyConstraint 实体转换为前端可消费字段。
 *
 * 调用流程图：
 * 1. PolicyController 完成策略查询、创建、启停或删除前查询
 *    ↓
 * 2. PolicyService 返回 PolicyConstraint
 *    ↓
 * 3. Controller 调用 PolicyResponse.fromEntity(...)
 *    ↓
 * 4. 复制 id、tenantId、permissionCode、constraintType、value、enabled 和时间字段
 *    ↓
 * 5. ApiResponse.success(...) 包装响应
 *    ↓
 * 6. 前端展示或刷新策略列表
 */
package com.example.aiagentrbac.dto;

import com.example.aiagentrbac.entity.PolicyConstraint;
import java.time.LocalDateTime;

/**
 * 策略约束响应。
 */
public class PolicyResponse {

    /** 策略 ID。 */
    private Long id;

    /** 策略所属租户 ID。 */
    private Long tenantId;

    /** 策略作用的权限码。 */
    private String permissionCode;

    /** 策略类型。 */
    private String constraintType;

    /** 标准化后的策略参数 JSON。 */
    private String value;

    /** 策略是否启用。 */
    private boolean enabled;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 最近更新时间。 */
    private LocalDateTime updatedAt;

    /**
     * 从策略实体转换为响应 DTO。
     */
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
