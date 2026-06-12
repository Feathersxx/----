/**
 * 文件主要作用：
 * 提供角色权限关联查询，支撑初始化幂等绑定和运行时权限码汇总。
 *
 * 调用流程图：
 * 1. DataInitializer 调用 existsByRoleAndPermission(...) 判断绑定是否存在
 *    ↓
 * 2. 不存在时保存 RolePermission
 *    ↓
 * 3. AuthorizationService.hasPermission(...) 收集用户角色 ID
 *    ↓
 * 4. 调用 findPermissionCodesByRoleIds(roleIds)
 *    ↓
 * 5. 返回角色拥有的权限码列表
 *    ↓
 * 6. AuthorizationService 判断是否包含目标 permissionCode
 */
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
