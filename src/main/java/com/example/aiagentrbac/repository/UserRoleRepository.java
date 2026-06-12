/**
 * 文件主要作用：
 * 提供用户角色关联查询，支持初始化幂等绑定、登录角色展示和权限判断。
 *
 * 调用流程图：
 * 1. DataInitializer 调用 existsByUserAndRole(...) 判断绑定是否存在
 *    ↓
 * 2. 不存在时保存 UserRole
 *    ↓
 * 3. 登录时 CustomUserDetailsService 调用 findAllByUserIdWithRole(...)
 *    ↓
 * 4. 将角色名写入 UserPrincipal 和 JWT
 *    ↓
 * 5. AuthorizationService 再次查询用户角色并汇总权限码
 *    ↓
 * 6. 角色集合决定 RBAC 权限判断结果
 */
package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.Role;
import com.example.aiagentrbac.entity.User;
import com.example.aiagentrbac.entity.UserRole;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 用户角色关联数据访问对象。
 */
public interface UserRoleRepository extends JpaRepository<UserRole, Long> {
    /**
     * 判断用户和角色是否已经绑定，用于初始化数据幂等处理。
     */
    boolean existsByUserAndRole(User user, Role role);

    /**
     * 查询用户角色并预加载角色实体，减少权限判断时的懒加载访问。
     */
    @Query("select ur from UserRole ur join fetch ur.role where ur.user.id = :userId")
    List<UserRole> findAllByUserIdWithRole(@Param("userId") Long userId);
}
