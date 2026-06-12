/**
 * 文件主要作用：
 * 表示当前鉴权模式的响应数据，向前端暴露 auth_only、rbac_only 或 full。
 *
 * 调用流程图：
 * 1. 前端请求 GET 或 PUT /api/authz/mode
 *    ↓
 * 2. AuthzController 读取或更新 AuthzModeService
 *    ↓
 * 3. 调用 getCurrentModeValue() 获取模式字符串
 *    ↓
 * 4. 创建 AuthzModeResponse
 *    ↓
 * 5. ApiResponse.success(...) 包装返回
 *    ↓
 * 6. 前端据此展示当前鉴权模式
 */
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
