package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.Role;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(String name);

    Optional<Role> findByNameAndTenant_Code(String name, String tenantCode);

    Optional<Role> findByNameAndTenantIsNull(String name);
}
