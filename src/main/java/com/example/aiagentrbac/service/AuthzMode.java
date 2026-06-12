/**
 * 文件主要作用：
 * 定义系统支持的鉴权模式枚举，并提供请求字符串到枚举值的解析能力。
 *
 * 调用流程图：
 * 1. 前端提交或系统读取鉴权模式字符串
 *    ↓
 * 2. AuthzModeService 调用 AuthzMode.fromValue(...)
 *    ↓
 * 3. 枚举遍历 AUTH_ONLY、RBAC_ONLY、FULL
 *    ↓
 * 4. 匹配成功则返回对应模式
 *    ↓
 * 5. 匹配失败则抛 IllegalArgumentException
 *    ↓
 * 6. AuthorizationService 根据模式选择鉴权分支
 */
package com.example.aiagentrbac.service;

import java.util.Arrays;

/**
 * 系统支持的鉴权模式。
 */
public enum AuthzMode {
    /** 只要求用户已认证，适合演示认证边界。 */
    AUTH_ONLY("auth_only"),

    /** 执行租户边界和 RBAC 权限判断，不执行策略约束。 */
    RBAC_ONLY("rbac_only"),

    /** 在 RBAC 通过后继续执行策略约束。 */
    FULL("full");

    /** API 和日志中使用的模式字符串。 */
    private final String value;

    AuthzMode(String value) {
        this.value = value;
    }

    /**
     * 返回外部可见的模式字符串。
     */
    public String value() {
        return value;
    }

    /**
     * 从请求字符串解析鉴权模式。
     */
    public static AuthzMode fromValue(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("mode is required");
        }

        String normalized = raw.trim();
        return Arrays.stream(values())
                .filter(mode -> mode.value.equalsIgnoreCase(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("unsupported mode: " + raw));
    }
}
