package com.example.aiagentrbac.service;

import com.example.aiagentrbac.dto.AuthzResult;
import com.example.aiagentrbac.dto.CurrentUser;
import com.example.aiagentrbac.entity.AccessLog;
import com.example.aiagentrbac.entity.UserRole;
import com.example.aiagentrbac.exception.AccessDeniedException;
import com.example.aiagentrbac.repository.AccessLogRepository;
import com.example.aiagentrbac.repository.RolePermissionRepository;
import com.example.aiagentrbac.repository.UserRoleRepository;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthorizationService {

    private static final String ACTION_CHECK_PERMISSION = "check_permission";
    private static final long PLATFORM_LEVEL_TENANT_ID = 0L;

    private final UserRoleRepository userRoleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final AccessLogRepository accessLogRepository;
    private final AuthzModeService authzModeService;
    private final PolicyService policyService;

    public AuthorizationService(
            UserRoleRepository userRoleRepository,
            RolePermissionRepository rolePermissionRepository,
            AccessLogRepository accessLogRepository,
            AuthzModeService authzModeService,
            PolicyService policyService
    ) {
        this.userRoleRepository = userRoleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.accessLogRepository = accessLogRepository;
        this.authzModeService = authzModeService;
        this.policyService = policyService;
    }

    @Transactional
    public AuthzResult checkPermission(
            CurrentUser currentUser,
            Long targetTenantId,
            String permissionCode,
            String resource,
            String clientIp
    ) {
        AuthzMode mode = authzModeService.getCurrentMode();
        AuthzResult result = switch (mode) {
            case AUTH_ONLY -> checkAuthOnly(currentUser, targetTenantId, permissionCode);
            case RBAC_ONLY -> checkTenantAndRbac(currentUser, targetTenantId, permissionCode);
            case FULL -> checkFull(currentUser, targetTenantId, permissionCode);
        };

        writeAccessLog(currentUser, targetTenantId, permissionCode, resource, clientIp, result, mode);
        return result;
    }

    @Transactional
    public void assertPermission(
            CurrentUser currentUser,
            Long targetTenantId,
            String permissionCode,
            String resource,
            String clientIp
    ) {
        AuthzResult result = checkPermission(currentUser, targetTenantId, permissionCode, resource, clientIp);
        if (!result.isAllowed()) {
            throw new AccessDeniedException("Access denied", result.getReason());
        }
    }

    @Transactional
    public void assertPlatformPermission(
            CurrentUser currentUser,
            String permissionCode,
            String resource,
            String clientIp
    ) {
        AuthzMode mode = authzModeService.getCurrentMode();
        AuthzResult result = checkPlatformRbac(currentUser, permissionCode);
        writeAccessLog(currentUser, PLATFORM_LEVEL_TENANT_ID, permissionCode, resource, clientIp, result, mode);
        if (!result.isAllowed()) {
            throw new AccessDeniedException("Access denied", result.getReason());
        }
    }

    private AuthzResult checkAuthOnly(CurrentUser currentUser, Long targetTenantId, String permissionCode) {
        if (currentUser == null || currentUser.getUserId() == null) {
            return AuthzResult.deny(permissionCode, targetTenantId, "unauthenticated");
        }
        return AuthzResult.allow(permissionCode, targetTenantId, "auth_only_passed");
    }

    private AuthzResult checkFull(CurrentUser currentUser, Long targetTenantId, String permissionCode) {
        AuthzResult baseResult = checkTenantAndRbac(currentUser, targetTenantId, permissionCode);
        if (!baseResult.isAllowed()) {
            return baseResult;
        }

        AuthzResult policyResult = policyService.evaluatePolicies(currentUser, targetTenantId, permissionCode);
        if (!policyResult.isAllowed()) {
            return policyResult;
        }

        return AuthzResult.allow(permissionCode, targetTenantId, baseResult.getReason(), policyResult.getDetail());
    }

    private AuthzResult checkTenantAndRbac(CurrentUser currentUser, Long targetTenantId, String permissionCode) {
        if (currentUser == null || currentUser.getUserId() == null) {
            return AuthzResult.deny(permissionCode, targetTenantId, "unauthenticated");
        }

        if (!currentUser.isPlatformAdmin() && !Objects.equals(currentUser.getTenantId(), targetTenantId)) {
            return AuthzResult.deny(permissionCode, targetTenantId, "tenant_denied");
        }

        if (hasPermission(currentUser.getUserId(), permissionCode)) {
            return AuthzResult.allow(permissionCode, targetTenantId, "permission_granted");
        }
        return AuthzResult.deny(permissionCode, targetTenantId, "permission_denied");
    }

    private AuthzResult checkPlatformRbac(CurrentUser currentUser, String permissionCode) {
        if (currentUser == null || currentUser.getUserId() == null) {
            return AuthzResult.deny(permissionCode, PLATFORM_LEVEL_TENANT_ID, "unauthenticated");
        }
        if (!currentUser.isPlatformAdmin()) {
            return AuthzResult.deny(permissionCode, PLATFORM_LEVEL_TENANT_ID, "platform_admin_required");
        }
        if (hasPermission(currentUser.getUserId(), permissionCode)) {
            return AuthzResult.allow(permissionCode, PLATFORM_LEVEL_TENANT_ID, "permission_granted");
        }
        return AuthzResult.deny(permissionCode, PLATFORM_LEVEL_TENANT_ID, "permission_denied");
    }

    private boolean hasPermission(Long userId, String permissionCode) {
        List<UserRole> userRoles = userRoleRepository.findAllByUserIdWithRole(userId);
        Set<Long> roleIds = userRoles.stream()
                .map(UserRole::getRole)
                .filter(Objects::nonNull)
                .map(role -> role.getId())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<String> permissionCodes = roleIds.isEmpty()
                ? Set.of()
                : rolePermissionRepository.findPermissionCodesByRoleIds(roleIds).stream()
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());

        return permissionCodes.contains(permissionCode);
    }

    private void writeAccessLog(
            CurrentUser currentUser,
            Long targetTenantId,
            String permissionCode,
            String resource,
            String clientIp,
            AuthzResult result,
            AuthzMode mode
    ) {
        AccessLog accessLog = new AccessLog();
        accessLog.setUsername(currentUser == null ? "unknown" : currentUser.getUsername());
        accessLog.setUserId(currentUser == null ? 0L : currentUser.getUserId());
        accessLog.setTenantId(targetTenantId == null ? 0L : targetTenantId);
        accessLog.setAction(ACTION_CHECK_PERMISSION + ":" + permissionCode);
        accessLog.setResource(resource);
        accessLog.setDecision(result.isAllowed() ? "allow" : "deny");
        accessLog.setReason(result.getReason());
        accessLog.setDetail(result.getDetail());
        accessLog.setClientIp(clientIp);
        accessLog.setAuthzMode(mode.value());
        accessLogRepository.save(accessLog);
    }
}
