package com.example.aiagentrbac.dto;

/**
 * 当前鉴权模式响应。
 */
public class AuthzModeResponse {

    /** 当前鉴权模式字符串。 */
    private String mode;

    /**
     * Jackson 反序列化使用的无参构造。
     */
    public AuthzModeResponse() {
    }

    /**
     * 创建鉴权模式响应。
     */
    public AuthzModeResponse(String mode) {
        this.mode = mode;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
