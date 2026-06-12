package com.example.aiagentrbac.repository;

import com.example.aiagentrbac.entity.Agent;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Agent 数据访问对象。
 */
public interface AgentRepository extends JpaRepository<Agent, Long> {
    /**
     * 查询指定租户下的全部 Agent，并按 ID 升序返回。
     */
    List<Agent> findAllByTenant_IdOrderByIdAsc(Long tenantId);

    /**
     * 按 Agent 名称查找，用于调用接口解析 agentId。
     */
    Optional<Agent> findByName(String name);

    /**
     * 按租户编码和名称查找 Agent，用于初始化数据的幂等创建。
     */
    Optional<Agent> findByTenant_CodeAndName(String tenantCode, String name);
}
