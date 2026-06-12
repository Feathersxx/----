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
