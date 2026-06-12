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
