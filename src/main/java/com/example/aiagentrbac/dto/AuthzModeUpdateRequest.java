/**
 * 文件主要作用：
 * 表示修改鉴权模式的请求体，承载目标模式字符串。
 *
 * 调用流程图：
 * 1. 前端 PUT /api/authz/mode
 *    ↓
 * 2. Jackson 将 JSON 反序列化为 AuthzModeUpdateRequest
 *    ↓
 * 3. AuthzController 先校验平台级 authz:mode:manage 权限
 *    ↓
 * 4. 校验 mode 是否为空
 *    ↓
 * 5. AuthzModeService.setMode(mode) 解析并更新模式
 *    ↓
 * 6. 返回 AuthzModeResponse
 */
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
