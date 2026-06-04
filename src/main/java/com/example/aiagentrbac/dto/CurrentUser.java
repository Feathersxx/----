package com.example.aiagentrbac.dto;

import com.example.aiagentrbac.security.UserPrincipal;

public class CurrentUser {

    private Long userId;
    private String username;
    private Long tenantId;
    private boolean platformAdmin;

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
