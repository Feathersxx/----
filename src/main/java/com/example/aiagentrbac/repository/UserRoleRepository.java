package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.Role;
import com.example.aiagentrbac.entity.User;
import com.example.aiagentrbac.entity.UserRole;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {
    boolean existsByUserAndRole(User user, Role role);

    @Query("select ur from UserRole ur join fetch ur.role where ur.user.id = :userId")
    List<UserRole> findAllByUserIdWithRole(@Param("userId") Long userId);
}
