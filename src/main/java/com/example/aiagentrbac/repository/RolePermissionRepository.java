package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.Permission;
import com.example.aiagentrbac.entity.Role;
import com.example.aiagentrbac.entity.RolePermission;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {
    boolean existsByRoleAndPermission(Role role, Permission permission);

    @Query("select rp.permission.code from RolePermission rp where rp.role.id in :roleIds")
    List<String> findPermissionCodesByRoleIds(@Param("roleIds") Collection<Long> roleIds);
}
