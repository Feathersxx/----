/**
 * 文件主要作用：
 * 定义用户与角色的关联实体，表示某个用户被授予某个 RBAC 角色。
 *
 * 调用流程图：
 * 1. DataInitializer 调用 bindUserRole(...)
 *    ↓
 * 2. UserRoleRepository 判断用户角色绑定是否已存在
 *    ↓
 * 3. 不存在时创建 UserRole
 *    ↓
 * 4. Repository.save(...) 保存用户角色关系
 *    ↓
 * 5. CustomUserDetailsService 或 AuthorizationService 查询用户角色
 *    ↓
 * 6. 角色集合继续用于 JWT 展示和权限码判断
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
 * 用户和角色的多对多关联实体。
 */
@Entity
@Table(
        name = "user_roles",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_user_role_user_role", columnNames = {"user_id", "role_id"})
        }
)
public class UserRole extends BaseEntity {

    /** 关联的用户。 */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** 关联的角色。 */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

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

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
