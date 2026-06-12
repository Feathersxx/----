/**
 * 文件主要作用：
 * 提供 Agent 实体查询能力，支持租户列表、调用时按名称查找和初始化时幂等创建。
 *
 * 调用流程图：
 * 1. DataInitializer 通过 findByTenant_CodeAndName(...) 判断默认 Agent 是否存在
 *    ↓
 * 2. AgentService.listVisibleAgents(...) 按用户租户查询 Agent 列表
 *    ↓
 * 3. AgentService.invokeAgent(...) 通过 findByName(agentId) 定位目标 Agent
 *    ↓
 * 4. 查询不到时 Service 写 deny 审计并返回 404
 *    ↓
 * 5. 查询到时继续检查启用状态、权限和策略
 */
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
