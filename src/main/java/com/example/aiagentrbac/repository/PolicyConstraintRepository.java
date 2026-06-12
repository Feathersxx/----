/**
 * 文件主要作用：
 * 提供策略约束查询和保存能力，支持策略管理接口与 FULL 模式策略执行。
 *
 * 调用流程图：
 * 1. PolicyController 调用 PolicyService 管理策略
 *    ↓
 * 2. PolicyService 使用 Repository 保存、删除或按 ID 查询 PolicyConstraint
 *    ↓
 * 3. 列表接口调用 findAllByOrderByIdAsc(...) 或 findAllByTenant_IdOrderByIdAsc(...)
 *    ↓
 * 4. FULL 鉴权模式调用 findAllByTenant_IdAndPermissionCodeAndEnabledTrueOrderByIdAsc(...)
 *    ↓
 * 5. PolicyService 遍历启用策略并生成 AuthzResult
 */
package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.PolicyConstraint;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 策略约束数据访问对象。
 */
public interface PolicyConstraintRepository extends JpaRepository<PolicyConstraint, Long> {
    /**
     * 查询全部策略并按 ID 升序返回。
     */
    List<PolicyConstraint> findAllByOrderByIdAsc();

    /**
     * 查询指定租户的策略并按 ID 升序返回。
     */
    List<PolicyConstraint> findAllByTenant_IdOrderByIdAsc(Long tenantId);

    /**
     * 查询指定租户、权限码下所有启用策略，供 FULL 模式执行。
     */
    List<PolicyConstraint> findAllByTenant_IdAndPermissionCodeAndEnabledTrueOrderByIdAsc(
            Long tenantId,
            String permissionCode
    );
}
