/**
 * 文件主要作用：
 * 定义租户实体，用于隔离用户、Agent、策略和审计日志的业务范围。
 *
 * 调用流程图：
 * 1. DataInitializer 创建或复用 Tenant
 *    ↓
 * 2. User、Agent、PolicyConstraint 关联 Tenant
 *    ↓
 * 3. 登录时 UserPrincipal 携带 tenantId/tenantCode
 *    ↓
 * 4. Controller 或 Service 解析目标租户
 *    ↓
 * 5. AuthorizationService 校验用户是否可访问目标租户
 *    ↓
 * 6. Repository 按租户范围查询业务数据
 */
package com.example.aiagentrbac.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/**
 * 租户实体，用于隔离用户、Agent 和策略数据。
 */
@Entity
@Table(
        name = "tenants",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_tenant_code", columnNames = "code")
        }
)
public class Tenant extends BaseEntity {

    /** 租户唯一编码，作为 API 和初始化数据中的稳定标识。 */
    @Column(nullable = false, length = 64)
    private String code;

    /** 租户显示名称。 */
    @Column(nullable = false, length = 128)
    private String name;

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

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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
