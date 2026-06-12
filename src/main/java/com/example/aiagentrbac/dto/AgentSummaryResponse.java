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
