package com.example.aiagentrbac.controller;

import com.example.aiagentrbac.dto.AgentInvokeResponse;
import com.example.aiagentrbac.dto.AgentSummaryResponse;
import com.example.aiagentrbac.dto.ApiResponse;
import com.example.aiagentrbac.dto.CurrentUser;
import com.example.aiagentrbac.security.UserPrincipal;
import com.example.aiagentrbac.service.AgentService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Agent 查询和调用接口。
 */
@RestController
@RequestMapping("/api/agents")
public class AgentController {

    /** Agent 业务服务，负责租户可见性和调用鉴权。 */
    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    /**
     * 查询当前登录用户可见的 Agent 列表。
     */
    @GetMapping
    public ApiResponse<List<AgentSummaryResponse>> listAgents(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        CurrentUser currentUser = CurrentUser.fromPrincipal(principal);
        List<AgentSummaryResponse> data = agentService.listVisibleAgents(currentUser);
        return ApiResponse.success("Agents fetched", data);
    }

    /**
     * 调用指定 Agent，并将请求资源和客户端 IP 传入服务层用于审计。
     */
    @PostMapping("/{agentId}/invoke")
    public ApiResponse<AgentInvokeResponse> invokeAgent(
            @PathVariable("agentId") String agentId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request
    ) {
        CurrentUser currentUser = CurrentUser.fromPrincipal(principal);
        String resource = request.getRequestURI();
        String clientIp = extractClientIp(request);
        AgentInvokeResponse data = agentService.invokeAgent(agentId, currentUser, resource, clientIp);
        return ApiResponse.success("Agent invoked", data);
    }

    /**
     * 优先使用反向代理写入的 X-Forwarded-For 首个地址，否则退回 Servlet 远端地址。
     */
    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
