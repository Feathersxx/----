/**
 * 文件主要作用：
 * 提供租户实体保存和按 code 查询能力，支撑演示数据初始化和策略租户校验。
 *
 * 调用流程图：
 * 1. DataInitializer 调用 findByCode(...) 查找租户
 *    ↓
 * 2. 不存在时保存新的 Tenant
 *    ↓
 * 3. User、Agent、PolicyConstraint 与 Tenant 建立关联
 *    ↓
 * 4. PolicyService.createPolicy(...) 根据 tenantId 校验目标租户
 *    ↓
 * 5. AuthorizationService 使用租户 ID 执行边界判断
 */
package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.Tenant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 租户数据访问对象。
 */
public interface TenantRepository extends JpaRepository<Tenant, Long> {
    /**
     * 按租户编码查找租户。
     */
    Optional<Tenant> findByCode(String code);
}
