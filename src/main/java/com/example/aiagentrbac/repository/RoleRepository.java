/**
 * 文件主要作用：
 * 提供角色实体查询能力，支持平台级和租户级角色的查找与初始化创建。
 *
 * 调用流程图：
 * 1. DataInitializer 调用 findByName(...) 查找演示角色
 *    ↓
 * 2. 不存在时保存新的 Role
 *    ↓
 * 3. 角色随后被绑定到 Permission 和 User
 *    ↓
 * 4. 其他管理场景可按租户编码查找租户级角色
 *    ↓
 * 5. AuthorizationService 通过用户角色关系间接使用 Role 进行权限判断
 */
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
