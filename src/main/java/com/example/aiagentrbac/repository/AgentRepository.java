package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.Agent;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentRepository extends JpaRepository<Agent, Long> {
    List<Agent> findAllByTenant_IdOrderByIdAsc(Long tenantId);

    Optional<Agent> findByName(String name);

    Optional<Agent> findByTenant_CodeAndName(String tenantCode, String name);
}
