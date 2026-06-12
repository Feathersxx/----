/**
 * 文件主要作用：
 * 提供策略约束的查询、创建、启停和删除接口，并统一经过 policy:manage 权限保护。
 *
 * 调用流程图：
 * 1. 前端请求 /api/policies 相关接口
 *    ↓
 * 2. Controller 从 UserPrincipal 构造 CurrentUser
 *    ↓
 * 3. 根据平台管理员或租户用户身份解析目标租户
 *    ↓
 * 4. 调用 AuthorizationService.assertPermission(...) 校验 policy:manage
 *    ↓
 * 5. 权限通过后调用 PolicyService 查询、创建、更新或删除策略
 *    ↓
 * 6. 将 PolicyConstraint 转成 PolicyResponse
 *    ↓
 * 7. 返回统一 ApiResponse
 */
package com.example.aiagentrbac.controller;

import com.example.aiagentrbac.dto.ApiResponse;
import com.example.aiagentrbac.dto.CurrentUser;
import com.example.aiagentrbac.dto.PolicyCreateRequest;
import com.example.aiagentrbac.dto.PolicyEnabledUpdateRequest;
import com.example.aiagentrbac.dto.PolicyResponse;
import com.example.aiagentrbac.entity.PolicyConstraint;
import com.example.aiagentrbac.security.UserPrincipal;
import com.example.aiagentrbac.service.AuthorizationService;
import com.example.aiagentrbac.service.PolicyService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * 策略约束的查询、创建、启停和删除接口。
 */
@RestController
@RequestMapping("/api/policies")
public class PolicyController {

    /** 管理策略所需权限码。 */
    private static final String POLICY_MANAGE_PERMISSION = "policy:manage";

    /** 平台级鉴权使用的虚拟租户 ID。 */
    private static final long PLATFORM_LEVEL_TENANT_ID = 0L;

    /** 策略约束业务服务。 */
    private final PolicyService policyService;

    /** 策略接口的访问控制服务。 */
    private final AuthorizationService authorizationService;

    public PolicyController(PolicyService policyService, AuthorizationService authorizationService) {
        this.policyService = policyService;
        this.authorizationService = authorizationService;
    }

    /**
     * 查询策略列表。
     *
     * <p>平台管理员可查询全部或指定租户策略，租户用户会被限制在自己的租户范围内。</p>
     */
    @GetMapping
    public ApiResponse<List<PolicyResponse>> listPolicies(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(value = "tenantId", required = false) Long tenantId,
            HttpServletRequest request
    ) {
        CurrentUser currentUser = CurrentUser.fromPrincipal(principal);
        String resource = request.getRequestURI();
        String clientIp = extractClientIp(request);

        List<PolicyConstraint> policies;
        if (currentUser.isPlatformAdmin()) {
            Long authTenantId = tenantId == null ? PLATFORM_LEVEL_TENANT_ID : tenantId;
            authorizationService.assertPermission(currentUser, authTenantId, POLICY_MANAGE_PERMISSION, resource, clientIp);
            policies = tenantId == null
                    ? policyService.listAllPolicies()
                    : policyService.listPoliciesByTenant(tenantId);
        } else {
            Long ownTenantId = requireTenantId(currentUser);
            Long targetTenantId = tenantId == null ? ownTenantId : tenantId;
            authorizationService.assertPermission(currentUser, targetTenantId, POLICY_MANAGE_PERMISSION, resource, clientIp);
            policies = policyService.listPoliciesByTenant(targetTenantId);
        }

        List<PolicyResponse> data = policies.stream().map(PolicyResponse::fromEntity).toList();
        return ApiResponse.success("Policies fetched", data);
    }

    /**
     * 创建新的策略约束。
     */
    @PostMapping
    public ApiResponse<PolicyResponse> createPolicy(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody(required = false) PolicyCreateRequest request,
            HttpServletRequest httpRequest
    ) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "request body is required");
        }

        CurrentUser currentUser = CurrentUser.fromPrincipal(principal);
        Long targetTenantId = resolveTargetTenantId(currentUser, request.getTenantId());
        String resource = httpRequest.getRequestURI();
        String clientIp = extractClientIp(httpRequest);
        authorizationService.assertPermission(currentUser, targetTenantId, POLICY_MANAGE_PERMISSION, resource, clientIp);

        PolicyConstraint policyConstraint = policyService.createPolicy(
                targetTenantId,
                request.getPermissionCode(),
                request.getConstraintType(),
                request.getValue(),
                request.getEnabled()
        );
        return ApiResponse.success("Policy created", PolicyResponse.fromEntity(policyConstraint));
    }

    /**
     * 启用或停用指定策略。
     */
    @PatchMapping("/{id}/enabled")
    public ApiResponse<PolicyResponse> updatePolicyEnabled(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody(required = false) PolicyEnabledUpdateRequest request,
            HttpServletRequest httpRequest
    ) {
        if (request == null || request.getEnabled() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "enabled is required");
        }

        CurrentUser currentUser = CurrentUser.fromPrincipal(principal);
        PolicyConstraint existingPolicy = policyService.getPolicyOrThrow(id);

        String resource = httpRequest.getRequestURI();
        String clientIp = extractClientIp(httpRequest);
        authorizationService.assertPermission(
                currentUser,
                existingPolicy.getTenant().getId(),
                POLICY_MANAGE_PERMISSION,
                resource,
                clientIp
        );

        PolicyConstraint updatedPolicy = policyService.updatePolicyEnabled(id, request.getEnabled());
        return ApiResponse.success("Policy updated", PolicyResponse.fromEntity(updatedPolicy));
    }

    /**
     * 删除指定策略。
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deletePolicy(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        CurrentUser currentUser = CurrentUser.fromPrincipal(principal);
        PolicyConstraint existingPolicy = policyService.getPolicyOrThrow(id);

        String resource = httpRequest.getRequestURI();
        String clientIp = extractClientIp(httpRequest);
        authorizationService.assertPermission(
                currentUser,
                existingPolicy.getTenant().getId(),
                POLICY_MANAGE_PERMISSION,
                resource,
                clientIp
        );

        policyService.deletePolicy(id);
        return ApiResponse.success("Policy deleted", null);
    }

    /**
     * 根据调用者身份解析目标租户：平台管理员必须显式传租户，普通用户默认使用自身租户。
     */
    private Long resolveTargetTenantId(CurrentUser currentUser, Long requestedTenantId) {
        if (currentUser.isPlatformAdmin()) {
            if (requestedTenantId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tenantId is required for platform admin");
            }
            return requestedTenantId;
        }
        Long ownTenantId = requireTenantId(currentUser);
        return requestedTenantId == null ? ownTenantId : requestedTenantId;
    }

    /**
     * 要求当前用户具备租户上下文。
     */
    private Long requireTenantId(CurrentUser currentUser) {
        if (currentUser.getTenantId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "tenant context is required");
        }
        return currentUser.getTenantId();
    }

    /**
     * 提取用于审计和鉴权日志的客户端 IP。
     */
    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
