package com.example.aiagentrbac.dto;

/**
 * 更新鉴权模式请求体。
 */
public class AuthzModeUpdateRequest {

    /** 目标鉴权模式，例如 auth_only、rbac_only 或 full。 */
    private String mode;

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
