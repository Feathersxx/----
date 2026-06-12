/**
 * 文件主要作用：
 * 定义系统用户实体，保存登录名、密码哈希、租户归属、启用状态和平台管理员标记。
 *
 * 调用流程图：
 * 1. DataInitializer 创建或复用演示用户
 *    ↓
 * 2. 用户登录时 CustomUserDetailsService 按 username 查询 User
 *    ↓
 * 3. Spring Security 使用 passwordHash 校验密码
 *    ↓
 * 4. UserPrincipal.fromUser(...) 提取用户、租户和平台管理员信息
 *    ↓
 * 5. JWT 和 CurrentUser 继续携带这些身份字段
 *    ↓
 * 6. AuthorizationService 根据用户身份做租户和权限判断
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
 * 系统用户实体。
 */
@Entity
@Table(
        name = "rbac_users",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_user_username", columnNames = "username")
        }
)
public class User extends BaseEntity {

    /** 登录用户名，全局唯一。 */
    @Column(nullable = false, length = 64)
    private String username;

    /** BCrypt 等算法生成的密码哈希。 */
    @Column(nullable = false, length = 255)
    private String passwordHash;

    /** 用户展示名称。 */
    @Column(nullable = false, length = 128)
    private String fullName;

    /** 用户所属租户；平台管理员允许为空。 */
    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "tenant_id", nullable = true)
    private Tenant tenant;

    /** 账号是否启用。 */
    @Column(nullable = false)
    private boolean active = true;

    /** 是否拥有平台级管理身份。 */
    @Column(nullable = false)
    private boolean platformAdmin = false;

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

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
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

    public boolean isPlatformAdmin() {
        return platformAdmin;
    }

    public void setPlatformAdmin(boolean platformAdmin) {
        this.platformAdmin = platformAdmin;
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
