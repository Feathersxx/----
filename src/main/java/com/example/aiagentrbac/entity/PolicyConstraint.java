/**
 * 文件主要作用：
 * 定义策略约束实体，用于在 RBAC 权限通过后追加时间窗口、请求频率等动态限制。
 *
 * 调用流程图：
 * 1. PolicyController 接收策略创建或更新请求
 *    ↓
 * 2. PolicyService 校验租户、权限码、策略类型和值
 *    ↓
 * 3. PolicyConstraintRepository 保存 PolicyConstraint
 *    ↓
 * 4. FULL 模式下 AuthorizationService 调用 PolicyService.evaluatePolicies(...)
 *    ↓
 * 5. PolicyService 查询启用的 PolicyConstraint
 *    ↓
 * 6. 按 constraintType 执行时间窗口或请求频率判断
 *    ↓
 * 7. 结果影响最终 AuthzResult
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
import java.time.LocalDateTime;

/**
 * 策略约束实体，用于在 RBAC 之外追加时间窗口、请求频率等动态限制。
 */
@Entity
@Table(name = "policy_constraints")
public class PolicyConstraint extends BaseEntity {

    /** 策略所属租户。 */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    /** 策略作用的权限码。 */
    @Column(nullable = false, length = 128)
    private String permissionCode;

    /** 策略类型，例如 time_window 或 request_rate。 */
    @Column(nullable = false, length = 64)
    private String constraintType;

    /** 策略参数 JSON 字符串。 */
    @Column(name = "constraint_value", nullable = false, length = 512)
    private String value;

    /** 策略是否启用。 */
    @Column(nullable = false)
    private boolean enabled = true;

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

    public String getPermissionCode() {
        return permissionCode;
    }

    public void setPermissionCode(String permissionCode) {
        this.permissionCode = permissionCode;
    }

    public String getConstraintType() {
        return constraintType;
    }

    public void setConstraintType(String constraintType) {
        this.constraintType = constraintType;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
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
