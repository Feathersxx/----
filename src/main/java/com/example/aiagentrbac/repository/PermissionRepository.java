/**
 * 文件主要作用：
 * 提供权限码实体的保存和按 code 查询能力，支撑初始化、角色绑定和策略校验。
 *
 * 调用流程图：
 * 1. DataInitializer 调用 findByCode(...) 查找权限码
 *    ↓
 * 2. 不存在时保存新的 Permission
 *    ↓
 * 3. DataInitializer 将 Permission 绑定到 RolePermission
 *    ↓
 * 4. PolicyService.createPolicy(...) 创建策略前再次按 code 校验权限存在
 *    ↓
 * 5. 权限码继续参与 AuthorizationService 的 RBAC 判断
 */
package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.Permission;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 权限数据访问对象。
 */
public interface PermissionRepository extends JpaRepository<Permission, Long> {
    /**
     * 按权限码查找权限。
     */
    Optional<Permission> findByCode(String code);
}
