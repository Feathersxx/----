/**
 * 文件主要作用：
 * 表示 Agent 列表页的简要响应，只暴露列表展示需要的基础字段。
 *
 * 调用流程图：
 * 1. 前端请求 /api/agents
 *    ↓
 * 2. AgentController 调用 AgentService.listVisibleAgents(...)
 *    ↓
 * 3. Service 根据平台管理员或租户用户身份查询 Agent
 *    ↓
 * 4. 每个 Agent 通过 toSummary(...) 转换为 AgentSummaryResponse
 *    ↓
 * 5. Controller 将列表包装为 ApiResponse
 *    ↓
 * 6. 前端展示可见 Agent 列表
 */
package com.example.aiagentrbac.dto;

/**
 * Agent 列表项响应。
 */
public class AgentSummaryResponse {

    /** Agent 的业务标识。 */
    private String agentId;

    /** Agent 名称。 */
    private String agentName;

    /** Agent 所属租户 ID。 */
    private Long tenantId;

    /** Agent 是否启用。 */
    private boolean active;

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

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
