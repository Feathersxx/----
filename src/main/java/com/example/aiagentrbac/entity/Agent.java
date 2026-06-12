/**
 * 文件主要作用：
 * 定义可调用 AI Agent 的数据模型，绑定所属租户、名称、描述和启用状态。
 *
 * 调用流程图：
 * 1. DataInitializer 启动时创建默认 Agent
 *    ↓
 * 2. AgentRepository 按租户或名称查询 Agent
 *    ↓
 * 3. AgentService.listVisibleAgents(...) 根据租户范围生成列表
 *    ↓
 * 4. AgentService.invokeAgent(...) 根据名称定位目标 Agent
 *    ↓
 * 5. 检查 active 状态和调用权限
 *    ↓
 * 6. 通过后返回 AgentInvokeResponse
 */
package com.example.aiagentrbac.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/**
 * 可被调用的 AI Agent 实体。
 */
@Entity
@Table(
        name = "agents",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_agent_tenant_name", columnNames = {"tenant_id", "name"})
        }
)
public class Agent extends BaseEntity {

    /** Agent 所属租户。 */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    /** Agent 名称，同一租户内唯一。 */
    @Column(nullable = false, length = 128)
    private String name;

    /** Agent 描述。 */
    @Column(length = 255)
    private String description;

    /** Agent 是否可调用。 */
    @Column(nullable = false)
    private boolean active = true;

    /** 创建时间。 */
    @Column(nullable = false)
    private LocalDateTime createdAt;

    /** 最近更新时间。 */
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    /**
     * 首次持久化前自动写入创建和更新时间。
     */
    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    /**
     * 更新前刷新更新时间。
     */
    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Tenant getTenant() {
        return tenant;
    }

    public void setTenant(Tenant tenant) {
        this.tenant = tenant;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
