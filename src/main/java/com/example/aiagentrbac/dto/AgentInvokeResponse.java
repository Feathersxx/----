/**
 * 文件主要作用：
 * 表示 Agent 调用成功后的响应数据，返回被调用 Agent、调用人、租户和时间等信息。
 *
 * 调用流程图：
 * 1. 前端请求 /api/agents/{agentId}/invoke
 *    ↓
 * 2. AgentController 调用 AgentService.invokeAgent(...)
 *    ↓
 * 3. Service 完成 Agent 查询、启用状态检查和权限校验
 *    ↓
 * 4. 权限通过后创建 AgentInvokeResponse
 *    ↓
 * 5. 填入 agentId、agentName、tenantId、invokedBy、message、timestamp
 *    ↓
 * 6. Controller 使用 ApiResponse 包装后返回前端
 */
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
