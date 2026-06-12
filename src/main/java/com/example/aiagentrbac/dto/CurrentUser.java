package com.example.aiagentrbac.dto;

import com.example.aiagentrbac.security.UserPrincipal;

/**
 * 服务层使用的当前用户简化上下文。
 */
public class CurrentUser {

    /** 当前用户 ID。 */
    private Long userId;

    /** 当前用户名。 */
    private String username;

    /** 当前用户所属租户 ID，平台管理员可为空。 */
    private Long tenantId;

    /** 当前用户是否为平台管理员。 */
    private boolean platformAdmin;

    /**
     * 从 Spring Security Principal 提取服务层所需字段。
     */
    public static CurrentUser fromPrincipal(UserPrincipal principal) {
        CurrentUser currentUser = new CurrentUser();
        currentUser.setUserId(principal.getUserId());
        currentUser.setUsername(principal.getUsername());
        currentUser.setTenantId(principal.getTenantId());
        currentUser.setPlatformAdmin(principal.isPlatformAdmin());
        return currentUser;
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

    public boolean isPlatformAdmin() {
        return platformAdmin;
    }

    public void setPlatformAdmin(boolean platformAdmin) {
        this.platformAdmin = platformAdmin;
    }
}
