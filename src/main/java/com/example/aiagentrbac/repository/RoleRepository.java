package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.Role;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 角色数据访问对象。
 */
public interface RoleRepository extends JpaRepository<Role, Long> {
    /**
     * 按角色名查找角色。
     */
    Optional<Role> findByName(String name);

    /**
     * 按角色名和租户编码查找租户级角色。
     */
    Optional<Role> findByNameAndTenant_Code(String name, String tenantCode);

    /**
     * 按角色名查找平台级角色。
     */
    Optional<Role> findByNameAndTenantIsNull(String name);
}
