/**
 * 文件主要作用：
 * 表示 /api/auth/me 的当前用户资料响应，返回前端展示身份所需字段。
 *
 * 调用流程图：
 * 1. 前端携带 JWT 请求 /api/auth/me
 *    ↓
 * 2. JwtAuthenticationFilter 建立 UserPrincipal
 *    ↓
 * 3. AuthController.me(...) 接收 principal
 *    ↓
 * 4. AuthService.me(...) 复制用户、租户、平台管理员和角色字段
 *    ↓
 * 5. 创建 CurrentUserResponse
 *    ↓
 * 6. ApiResponse.success(...) 包装后返回前端
 */
package com.example.aiagentrbac.dto;

import java.util.List;

/**
 * 当前用户资料响应。
 */
public class CurrentUserResponse {

    /** 用户 ID。 */
    private Long userId;

    /** 用户名。 */
    private String username;

    /** 用户所属租户 ID，平台管理员可为空。 */
    private Long tenantId;

    /** 用户所属租户编码，平台管理员可为空。 */
    private String tenantCode;

    /** 是否为平台管理员。 */
    private boolean platformAdmin;

    /** 用户角色名列表。 */
    private List<String> roles;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public String getTenantCode() {
        return tenantCode;
    }

    public void setTenantCode(String tenantCode) {
        this.tenantCode = tenantCode;
    }

    public boolean isPlatformAdmin() {
        return platformAdmin;
    }

    public void setPlatformAdmin(boolean platformAdmin) {
        this.platformAdmin = platformAdmin;
    }

    public List<String> getRoles() {
        return roles;
    }

    public void setRoles(List<String> roles) {
        this.roles = roles;
    }
}
