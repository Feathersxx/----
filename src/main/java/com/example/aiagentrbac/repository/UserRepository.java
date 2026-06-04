package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    @Query("select u from User u left join fetch u.tenant where u.username = :username")
    Optional<User> findByUsernameWithTenant(@Param("username") String username);

    @Query("select u from User u left join fetch u.tenant where u.id = :id")
    Optional<User> findByIdWithTenant(@Param("id") Long id);
}
