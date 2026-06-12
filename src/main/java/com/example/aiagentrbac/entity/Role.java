/**
 * 文件主要作用：
 * 定义 RBAC 角色实体，用于把多个权限聚合成可分配给用户的授权集合。
 *
 * 调用流程图：
 * 1. DataInitializer 创建或复用角色
 *    ↓
 * 2. RolePermission 把角色和权限绑定
 *    ↓
 * 3. UserRole 把用户和角色绑定
 *    ↓
 * 4. CustomUserDetailsService 登录时读取用户角色名
 *    ↓
 * 5. AuthorizationService 鉴权时根据用户角色查询权限码
 *    ↓
 * 6. 角色权限决定 RBAC 判断结果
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
 * RBAC 角色实体，用于聚合权限。
 */
@Entity
@Table(
        name = "roles",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_role_name", columnNames = "name")
        }
)
public class Role extends BaseEntity {

    /** 角色名称，全局唯一。 */
    @Column(nullable = false, length = 64)
    private String name;

    /** 角色描述。 */
    @Column(length = 255)
    private String description;

    /** 预留的租户级角色归属；当前初始化数据使用平台级角色。 */
    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "tenant_id", nullable = true)
    private Tenant tenant;

    /** 角色是否启用。 */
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

    public Tenant getTenant() {
        return tenant;
    }

    public void setTenant(Tenant tenant) {
        this.tenant = tenant;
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
