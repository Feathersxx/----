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

@Service
public class AgentService {

    private static final String INVOKE_PERMISSION = "agent:invoke";
    private static final String INVOKE_ACTION = "agent:invoke";

    private final AgentRepository agentRepository;
    private final AuthorizationService authorizationService;
    private final AccessLogRepository accessLogRepository;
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

    @Transactional(readOnly = true)
    public List<AgentSummaryResponse> listVisibleAgents(CurrentUser currentUser) {
        List<Agent> agents = currentUser.isPlatformAdmin()
                ? agentRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                : agentRepository.findAllByTenant_IdOrderByIdAsc(currentUser.getTenantId());

        return agents.stream().map(this::toSummary).toList();
    }

    @Transactional(noRollbackFor = {AccessDeniedException.class, ResponseStatusException.class})
    public AgentInvokeResponse invokeAgent(
            String agentId,
            CurrentUser currentUser,
            String resource,
            String clientIp
    ) {
        Agent agent = agentRepository.findByName(agentId).orElse(null);
        if (agent == null) {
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

    private AgentSummaryResponse toSummary(Agent agent) {
        AgentSummaryResponse summary = new AgentSummaryResponse();
        summary.setAgentId(agent.getName());
        summary.setAgentName(agent.getName());
        summary.setTenantId(agent.getTenant().getId());
        summary.setActive(agent.isActive());
        return summary;
    }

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

    private Long fallbackTenantId(CurrentUser currentUser) {
        return currentUser.getTenantId() == null ? 0L : currentUser.getTenantId();
    }
}
