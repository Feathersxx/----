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
