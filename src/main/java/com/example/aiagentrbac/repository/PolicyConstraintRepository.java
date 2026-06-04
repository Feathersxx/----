package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.PolicyConstraint;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PolicyConstraintRepository extends JpaRepository<PolicyConstraint, Long> {
    List<PolicyConstraint> findAllByOrderByIdAsc();

    List<PolicyConstraint> findAllByTenant_IdOrderByIdAsc(Long tenantId);

    List<PolicyConstraint> findAllByTenant_IdAndPermissionCodeAndEnabledTrueOrderByIdAsc(
            Long tenantId,
            String permissionCode
    );
}
