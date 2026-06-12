/**
 * 文件主要作用：
 * 表示创建策略约束的请求体，承载租户、权限码、策略类型、策略参数和启用状态。
 *
 * 调用流程图：
 * 1. 前端 POST /api/policies
 *    ↓
 * 2. Jackson 将 JSON 请求体反序列化为 PolicyCreateRequest
 *    ↓
 * 3. PolicyController 根据当前用户解析目标租户
 *    ↓
 * 4. AuthorizationService 校验 policy:manage 权限
 *    ↓
 * 5. PolicyService.createPolicy(...) 校验并标准化字段
 *    ↓
 * 6. 保存 PolicyConstraint 并返回 PolicyResponse
 */
package com.example.aiagentrbac.dto;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * 创建策略约束请求体。
 */
public class PolicyCreateRequest {

    /** 目标租户 ID；平台管理员创建策略时必填。 */
    private Long tenantId;

    /** 策略作用的权限码。 */
    private String permissionCode;

    /** 策略类型，例如 time_window 或 request_rate。 */
    private String constraintType;

    /** 策略参数，支持 JSON 对象或可解析为 JSON 对象的字符串。 */
    private JsonNode value;

    /** 是否启用，空值表示默认启用。 */
    private Boolean enabled;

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

    public JsonNode getValue() {
        return value;
    }

    public void setValue(JsonNode value) {
        this.value = value;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
