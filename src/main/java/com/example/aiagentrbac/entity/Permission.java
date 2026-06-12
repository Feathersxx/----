/**
 * 文件主要作用：
 * 定义 RBAC 权限码实体，是角色授权、接口鉴权和策略约束共同使用的权限基础数据。
 *
 * 调用流程图：
 * 1. DataInitializer 创建或复用权限码
 *    ↓
 * 2. RolePermission 将 Permission 绑定到 Role
 *    ↓
 * 3. AuthorizationService 通过角色权限关系查询权限码
 *    ↓
 * 4. PolicyService 创建策略时校验 permissionCode 是否存在
 *    ↓
 * 5. 权限码参与 RBAC 判断和 FULL 模式策略执行
 */
package com.example.aiagentrbac.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/**
 * RBAC 权限实体。
 */
@Entity
@Table(
        name = "permissions",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_permission_code", columnNames = "code")
        }
)
public class Permission extends BaseEntity {

    /** 权限码，例如 agent:invoke。 */
    @Column(nullable = false, length = 128)
    private String code;

    /** 权限说明。 */
    @Column(length = 255)
    private String description;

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

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
