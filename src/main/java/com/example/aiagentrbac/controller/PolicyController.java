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

@RestController
@RequestMapping("/api/policies")
public class PolicyController {

    private static final String POLICY_MANAGE_PERMISSION = "policy:manage";
    private static final long PLATFORM_LEVEL_TENANT_ID = 0L;

    private final PolicyService policyService;
    private final AuthorizationService authorizationService;

    public PolicyController(PolicyService policyService, AuthorizationService authorizationService) {
        this.policyService = policyService;
        this.authorizationService = authorizationService;
    }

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

    private Long requireTenantId(CurrentUser currentUser) {
        if (currentUser.getTenantId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "tenant context is required");
        }
        return currentUser.getTenantId();
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
