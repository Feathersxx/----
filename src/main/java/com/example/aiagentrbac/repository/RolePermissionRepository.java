package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.Permission;
import com.example.aiagentrbac.entity.Role;
import com.example.aiagentrbac.entity.RolePermission;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 角色权限关联数据访问对象。
 */
public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {
    /**
     * 判断角色和权限是否已经绑定，用于初始化数据幂等处理。
     */
    boolean existsByRoleAndPermission(Role role, Permission permission);

    /**
     * 查询一组角色拥有的全部权限码。
     */
    @Query("select rp.permission.code from RolePermission rp where rp.role.id in :roleIds")
    List<String> findPermissionCodesByRoleIds(@Param("roleIds") Collection<Long> roleIds);
}
