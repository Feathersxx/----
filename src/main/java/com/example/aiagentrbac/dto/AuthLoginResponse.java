/**
 * 文件主要作用：
 * 表示登录成功后的响应数据，返回 JWT、用户身份、租户和角色信息。
 *
 * 调用流程图：
 * 1. AuthService.login(...) 认证用户名密码成功
 *    ↓
 * 2. 从 UserPrincipal 读取 userId、username、tenant、platformAdmin、roles
 *    ↓
 * 3. 调用 JwtTokenProvider.generateToken(...) 生成 accessToken
 *    ↓
 * 4. 组装 AuthLoginResponse
 *    ↓
 * 5. AuthController 使用 ApiResponse.success(...) 包装
 *    ↓
 * 6. 前端保存 JWT 并展示当前身份信息
 */
package com.example.aiagentrbac.dto;

import java.util.List;

/**
 * 登录成功响应。
 */
public class AuthLoginResponse {

    /** JWT 访问令牌。 */
    private String accessToken;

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

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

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
