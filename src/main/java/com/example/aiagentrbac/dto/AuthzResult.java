package com.example.aiagentrbac.dto;

public class AuthzResult {

    private boolean allowed;
    private String reason;
    private String permissionCode;
    private Long tenantId;
    private String detail;

    public static AuthzResult allow(String permissionCode, Long tenantId, String reason) {
        return allow(permissionCode, tenantId, reason, null);
    }

    public static AuthzResult allow(String permissionCode, Long tenantId, String reason, String detail) {
        AuthzResult result = new AuthzResult();
        result.setAllowed(true);
        result.setReason(reason);
        result.setPermissionCode(permissionCode);
        result.setTenantId(tenantId);
        result.setDetail(detail);
        return result;
    }

    public static AuthzResult deny(String permissionCode, Long tenantId, String reason) {
        return deny(permissionCode, tenantId, reason, null);
    }

    public static AuthzResult deny(String permissionCode, Long tenantId, String reason, String detail) {
        AuthzResult result = new AuthzResult();
        result.setAllowed(false);
        result.setReason(reason);
        result.setPermissionCode(permissionCode);
        result.setTenantId(tenantId);
        result.setDetail(detail);
        return result;
    }

    public boolean isAllowed() {
        return allowed;
    }

    public void setAllowed(boolean allowed) {
        this.allowed = allowed;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getPermissionCode() {
        return permissionCode;
    }

    public void setPermissionCode(String permissionCode) {
        this.permissionCode = permissionCode;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }
}
