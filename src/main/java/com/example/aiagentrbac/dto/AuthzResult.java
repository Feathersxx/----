/**
 * 文件主要作用：
 * 表示一次鉴权检查的结果，包含是否允许、原因码、权限码、租户和附加详情。
 *
 * 调用流程图：
 * 1. Controller 或 Service 调用 AuthorizationService.checkPermission(...)
 *    ↓
 * 2. AuthorizationService 根据鉴权模式执行认证、RBAC 和策略判断
 *    ↓
 * 3. 允许时调用 AuthzResult.allow(...)
 *    ↓
 * 4. 拒绝时调用 AuthzResult.deny(...)
 *    ↓
 * 5. AuthorizationService 写入审计日志
 *    ↓
 * 6. Controller 返回结果或 assert 方法据此抛出 AccessDeniedException
 */
package com.example.aiagentrbac.dto;

/**
 * 鉴权检查结果。
 */
public class AuthzResult {

    /** 是否允许访问。 */
    private boolean allowed;

    /** 允许或拒绝的原因码。 */
    private String reason;

    /** 被检查的权限码。 */
    private String permissionCode;

    /** 被检查的目标租户 ID。 */
    private Long tenantId;

    /** 附加详情，通常为 JSON 字符串。 */
    private String detail;

    /**
     * 构造允许结果。
     */
    public static AuthzResult allow(String permissionCode, Long tenantId, String reason) {
        return allow(permissionCode, tenantId, reason, null);
    }

    /**
     * 构造携带详情的允许结果。
     */
    public static AuthzResult allow(String permissionCode, Long tenantId, String reason, String detail) {
        AuthzResult result = new AuthzResult();
        result.setAllowed(true);
        result.setReason(reason);
        result.setPermissionCode(permissionCode);
        result.setTenantId(tenantId);
        result.setDetail(detail);
        return result;
    }

    /**
     * 构造拒绝结果。
     */
    public static AuthzResult deny(String permissionCode, Long tenantId, String reason) {
        return deny(permissionCode, tenantId, reason, null);
    }

    /**
     * 构造携带详情的拒绝结果。
     */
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
