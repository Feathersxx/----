/**
 * 文件主要作用：
 * 提供用户实体查询能力，支持初始化、用户名密码登录和按 ID 预加载租户。
 *
 * 调用流程图：
 * 1. DataInitializer 调用 findByUsername(...) 查找或创建演示用户
 *    ↓
 * 2. 登录认证时 CustomUserDetailsService 调用 findByUsernameWithTenant(...)
 *    ↓
 * 3. 查询结果转换为 UserPrincipal 并参与密码校验
 *    ↓
 * 4. 需要按用户 ID 加载上下文时调用 findByIdWithTenant(...)
 *    ↓
 * 5. 用户租户和平台管理员标记进入 JWT 与鉴权流程
 */
package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 用户数据访问对象。
 */
public interface UserRepository extends JpaRepository<User, Long> {
    /**
     * 按用户名查找用户。
     */
    Optional<User> findByUsername(String username);

    /**
     * 按用户名查找用户并预加载租户，供登录认证使用。
     */
    @Query("select u from User u left join fetch u.tenant where u.username = :username")
    Optional<User> findByUsernameWithTenant(@Param("username") String username);

    /**
     * 按用户 ID 查找用户并预加载租户。
     */
    @Query("select u from User u left join fetch u.tenant where u.id = :id")
    Optional<User> findByIdWithTenant(@Param("id") Long id);
}
