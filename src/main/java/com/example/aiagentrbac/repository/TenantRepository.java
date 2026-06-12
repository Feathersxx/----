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
