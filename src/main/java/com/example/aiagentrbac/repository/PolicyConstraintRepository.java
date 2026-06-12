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
