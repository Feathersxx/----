package com.example.aiagentrbac.dto;

import java.time.Instant;

/**
 * Agent 调用结果响应。
 */
public class AgentInvokeResponse {

    /** 被调用 Agent 的业务标识。 */
    private String agentId;

    /** 被调用 Agent 的名称。 */
    private String agentName;

    /** Agent 所属租户 ID。 */
    private Long tenantId;

    /** 发起调用的用户名。 */
    private String invokedBy;

    /** 调用结果消息。 */
    private String message;

    /** 调用响应时间。 */
    private Instant timestamp;

    public String getAgentId() {
        return agentId;
    }

    public void setAgentId(String agentId) {
        this.agentId = agentId;
    }

    public String getAgentName() {
        return agentName;
    }

    public void setAgentName(String agentName) {
        this.agentName = agentName;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public String getInvokedBy() {
        return invokedBy;
    }

    public void setInvokedBy(String invokedBy) {
        this.invokedBy = invokedBy;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
