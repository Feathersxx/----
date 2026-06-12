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
