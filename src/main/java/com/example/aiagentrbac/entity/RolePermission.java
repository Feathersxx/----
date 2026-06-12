/**
 * 文件主要作用：
 * 定义角色与权限的关联实体，表示某个角色拥有某个权限码。
 *
 * 调用流程图：
 * 1. DataInitializer 调用 bindRolePermissions(...)
 *    ↓
 * 2. RolePermissionRepository 判断绑定是否已存在
 *    ↓
 * 3. 不存在时创建 RolePermission
 *    ↓
 * 4. Repository.save(...) 保存角色权限关系
 *    ↓
 * 5. AuthorizationService.hasPermission(...) 查询角色拥有的权限码
 *    ↓
 * 6. 权限码集合用于判断请求是否允许
 */
package com.example.aiagentrbac.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/**
 * 角色和权限的多对多关联实体。
 */
@Entity
@Table(
        name = "role_permissions",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_role_permission_role_permission", columnNames = {"role_id", "permission_id"})
        }
)
public class RolePermission extends BaseEntity {

    /** 关联的角色。 */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    /** 关联的权限。 */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "permission_id", nullable = false)
    private Permission permission;

    /** 创建时间。 */
    @Column(nullable = false)
    private LocalDateTime createdAt;

    /**
     * 首次持久化前自动写入创建时间。
     */
    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public Permission getPermission() {
        return permission;
    }

    public void setPermission(Permission permission) {
        this.permission = permission;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
