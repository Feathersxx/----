/**
 * 文件主要作用：
 * 负责 Agent 可见列表查询和 Agent 调用流程，包含租户范围、启用状态、权限检查和调用审计。
 *
 * 调用流程图：
 * 1. 前端请求调用某个 Agent
 *    ↓
 * 2. Controller 调用 AgentService.invokeAgent(...)
 *    ↓
 * 3. AgentService 根据 agentId 查询 Agent
 *    ↓
 * 4. 如果 Agent 不存在：写 deny 日志，返回 404
 *    ↓
 * 5. 如果 Agent 停用：写 deny 日志，返回 400
 *    ↓
 * 6. 如果 Agent 存在且启用：调用 AuthorizationService.checkPermission(...)
 *    ↓
 * 7. 如果权限不通过：写 deny 日志，抛 AccessDeniedException
 *    ↓
 * 8. 如果权限通过：写 allow 日志
 *    ↓
 * 9. 返回 AgentInvokeResponse
 */
package com.example.aiagentrbac.service;

import com.example.aiagentrbac.dto.AgentInvokeResponse;
import com.example.aiagentrbac.dto.AgentSummaryResponse;
import com.example.aiagentrbac.dto.AuthzResult;
import com.example.aiagentrbac.dto.CurrentUser;
import com.example.aiagentrbac.entity.AccessLog;
import com.example.aiagentrbac.entity.Agent;
import com.example.aiagentrbac.exception.AccessDeniedException;
import com.example.aiagentrbac.repository.AccessLogRepository;
import com.example.aiagentrbac.repository.AgentRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Agent 查询和调用业务服务。
 */
@Service
public class AgentService {

    /** 调用 Agent 必须具备的权限码。 */
    private static final String INVOKE_PERMISSION = "agent:invoke";

    /** 业务调用审计日志使用的动作名称。 */
    private static final String INVOKE_ACTION = "agent:invoke";

    /** Agent 数据访问对象。 */
    private final AgentRepository agentRepository;

    /** 权限检查服务。 */
    private final AuthorizationService authorizationService;

    /** 访问日志数据访问对象，用于记录调用结果。 */
    private final AccessLogRepository accessLogRepository;

    /** 当前鉴权模式服务，用于补充审计上下文。 */
    private final AuthzModeService authzModeService;

    public AgentService(
            AgentRepository agentRepository,
            AuthorizationService authorizationService,
            AccessLogRepository accessLogRepository,
            AuthzModeService authzModeService
    ) {
        this.agentRepository = agentRepository;
        this.authorizationService = authorizationService;
        this.accessLogRepository = accessLogRepository;
        this.authzModeService = authzModeService;
    }

    /**
     * 查询当前用户可见的 Agent。
     *
     * <p>平台管理员可查看全部 Agent，普通用户只能查看自身租户下的 Agent。</p>
     */
    @Transactional(readOnly = true)
    public List<AgentSummaryResponse> listVisibleAgents(CurrentUser currentUser) {
        List<Agent> agents = currentUser.isPlatformAdmin()
                ? agentRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                : agentRepository.findAllByTenant_IdOrderByIdAsc(currentUser.getTenantId());

        return agents.stream().map(this::toSummary).toList();
    }

    /**
     * 调用指定 Agent。
     *
     * <p>本示例不连接真实 AI 服务，只模拟调用成功；无论拒绝或成功都会写入调用审计。</p>
     */
    @Transactional(noRollbackFor = {AccessDeniedException.class, ResponseStatusException.class})
    public AgentInvokeResponse invokeAgent(
            String agentId,
            CurrentUser currentUser,
            String resource,
            String clientIp
    ) {
        Agent agent = agentRepository.findByName(agentId).orElse(null);
        if (agent == null) {
            // Agent 不存在时无法取得目标租户，使用当前用户租户作为审计回退范围。
            writeInvokeAudit(
                    currentUser,
                    fallbackTenantId(currentUser),
                    resource,
                    clientIp,
                    "deny",
                    "agent_not_found",
                    "agentId=" + agentId
            );
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent not found");
        }

        Long tenantId = agent.getTenant().getId();
        if (!agent.isActive()) {
            // 停用的 Agent 不进入权限判断，直接记为业务拒绝。
            writeInvokeAudit(
                    currentUser,
                    tenantId,
                    resource,
                    clientIp,
                    "deny",
                    "agent_inactive",
                    "agentId=" + agentId
            );
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Agent is inactive");
        }

        // 调用动作先经过统一鉴权服务，便于 RBAC 和策略约束复用同一套规则。
        AuthzResult authzResult = authorizationService.checkPermission(
                currentUser,
                tenantId,
                INVOKE_PERMISSION,
                resource,
                clientIp
        );
        if (!authzResult.isAllowed()) {
            writeInvokeAudit(
                    currentUser,
                    tenantId,
                    resource,
                    clientIp,
                    "deny",
                    authzResult.getReason(),
                    "agentId=" + agentId
            );
            throw new AccessDeniedException("Invoke denied", authzResult.getReason());
        }

        writeInvokeAudit(
                currentUser,
                tenantId,
                resource,
                clientIp,
                "allow",
                "invoke_success",
                "agentId=" + agentId
        );

        AgentInvokeResponse response = new AgentInvokeResponse();
        response.setAgentId(agentId);
        response.setAgentName(agent.getName());
        response.setTenantId(tenantId);
        response.setInvokedBy(currentUser.getUsername());
        response.setMessage("Mock invoke success: no external AI service called.");
        response.setTimestamp(Instant.now());
        return response;
    }

    /**
     * 将 Agent 实体压缩为列表页所需字段。
     */
    private AgentSummaryResponse toSummary(Agent agent) {
        AgentSummaryResponse summary = new AgentSummaryResponse();
        summary.setAgentId(agent.getName());
        summary.setAgentName(agent.getName());
        summary.setTenantId(agent.getTenant().getId());
        summary.setActive(agent.isActive());
        return summary;
    }

    /**
     * 写入业务调用审计日志。
     *
     * <p>该日志记录的是 Agent 调用本身，与 {@link AuthorizationService} 写入的权限检查日志互补。</p>
     */
    private void writeInvokeAudit(
            CurrentUser currentUser,
            Long tenantId,
            String resource,
            String clientIp,
            String decision,
            String reason,
            String detail
    ) {
        AccessLog accessLog = new AccessLog();
        accessLog.setUserId(currentUser.getUserId());
        accessLog.setUsername(currentUser.getUsername());
        accessLog.setTenantId(tenantId);
        accessLog.setAction(INVOKE_ACTION);
        accessLog.setResource(resource);
        accessLog.setDecision(decision);
        accessLog.setReason(reason);
        accessLog.setDetail(detail);
        accessLog.setClientIp(clientIp);
        accessLog.setAuthzMode(authzModeService.getCurrentModeValue());
        accessLogRepository.save(accessLog);
    }

    /**
     * 在缺少目标 Agent 时为审计日志提供一个稳定租户 ID。
     */
    private Long fallbackTenantId(CurrentUser currentUser) {
        return currentUser.getTenantId() == null ? 0L : currentUser.getTenantId();
    }
}
