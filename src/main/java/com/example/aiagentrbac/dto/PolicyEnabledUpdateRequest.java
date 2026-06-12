/**
 * 文件主要作用：
 * 表示启用或停用策略的请求体，只承载目标 enabled 状态。
 *
 * 调用流程图：
 * 1. 前端 PATCH /api/policies/{id}/enabled
 *    ↓
 * 2. Jackson 将 JSON 反序列化为 PolicyEnabledUpdateRequest
 *    ↓
 * 3. PolicyController 校验 enabled 是否传入
 *    ↓
 * 4. 查询目标 PolicyConstraint 并校验 policy:manage 权限
 *    ↓
 * 5. PolicyService.updatePolicyEnabled(...) 更新状态
 *    ↓
 * 6. 返回 PolicyResponse
 */
package com.example.aiagentrbac.dto;

/**
 * 更新策略启用状态请求体。
 */
public class PolicyEnabledUpdateRequest {

    /** 目标启用状态。 */
    private Boolean enabled;

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
