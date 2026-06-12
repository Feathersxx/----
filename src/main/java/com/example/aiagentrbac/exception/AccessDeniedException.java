/**
 * 文件主要作用：
 * 表示业务鉴权拒绝异常，并携带可返回给前端或审计定位的拒绝原因码。
 *
 * 调用流程图：
 * 1. Service 调用 AuthorizationService.assertPermission(...)
 *    ↓
 * 2. 鉴权结果为 deny
 *    ↓
 * 3. 抛出 AccessDeniedException(message, reason)
 *    ↓
 * 4. GlobalExceptionHandler 捕获异常
 *    ↓
 * 5. 返回 403 ApiResponse，并带上 reason
 */
package com.example.aiagentrbac.exception;

/**
 * 鉴权拒绝异常，携带机器可读的拒绝原因。
 */
public class AccessDeniedException extends RuntimeException {

    /** 鉴权拒绝原因，例如 tenant_denied 或 permission_denied。 */
    private final String reason;

    /**
     * 创建鉴权拒绝异常。
     */
    public AccessDeniedException(String message, String reason) {
        super(message);
        this.reason = reason;
    }

    /**
     * 返回拒绝原因。
     */
    public String getReason() {
        return reason;
    }
}
