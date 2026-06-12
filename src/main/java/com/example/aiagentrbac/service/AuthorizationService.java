/**
 * 文件主要作用：
 * 统一执行认证状态、租户边界、RBAC 权限和策略约束判断，并写入权限检查审计日志。
 *
 * 调用流程图：
 * 1. Controller 或业务 Service 调用 checkPermission/assertPermission
 *    ↓
 * 2. 读取 AuthzModeService 当前鉴权模式
 *    ↓
 * 3. AUTH_ONLY 只校验是否已认证
 *    ↓
 * 4. RBAC_ONLY 校验租户边界和角色权限
 *    ↓
 * 5. FULL 在 RBAC 通过后调用 PolicyService.evaluatePolicies(...)
 *    ↓
 * 6. 生成 AuthzResult
 *    ↓
 * 7. 写入 AccessLog 权限检查日志
 *    ↓
 * 8. assert 方法在拒绝时抛 AccessDeniedException
 */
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

/**
 * 统一授权服务，负责认证、租户边界、RBAC 权限和策略约束的组合判断。
 */
@Service
public class AuthorizationService {

    /** 权限检查日志使用的动作前缀。 */
    private static final String ACTION_CHECK_PERMISSION = "check_permission";

    /** 平台级权限检查使用的虚拟租户 ID。 */
    private static final long PLATFORM_LEVEL_TENANT_ID = 0L;

    /** 用户角色关系数据访问对象。 */
    private final UserRoleRepository userRoleRepository;

    /** 角色权限关系数据访问对象。 */
    private final RolePermissionRepository rolePermissionRepository;

    /** 访问日志数据访问对象。 */
    private final AccessLogRepository accessLogRepository;

    /** 当前鉴权模式服务。 */
    private final AuthzModeService authzModeService;

    /** 策略约束服务。 */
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

    /**
     * 根据当前鉴权模式检查用户对目标租户权限码的访问结果。
     */
    @Transactional
    public AuthzResult checkPermission(
            CurrentUser currentUser,
            Long targetTenantId,
            String permissionCode,
            String resource,
            String clientIp
    ) {
        AuthzMode mode = authzModeService.getCurrentMode();
        // 鉴权模式用于实验性对比：只认证、只 RBAC、RBAC 加策略。
        AuthzResult result = switch (mode) {
            case AUTH_ONLY -> checkAuthOnly(currentUser, targetTenantId, permissionCode);
            case RBAC_ONLY -> checkTenantAndRbac(currentUser, targetTenantId, permissionCode);
            case FULL -> checkFull(currentUser, targetTenantId, permissionCode);
        };

        writeAccessLog(currentUser, targetTenantId, permissionCode, resource, clientIp, result, mode);
        return result;
    }

    /**
     * 检查权限并在拒绝时抛出统一业务异常。
     */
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

    /**
     * 检查仅平台管理员可执行的权限。
     */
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

    /**
     * AUTH_ONLY 模式只确认用户已认证，不检查租户和权限。
     */
    private AuthzResult checkAuthOnly(CurrentUser currentUser, Long targetTenantId, String permissionCode) {
        if (currentUser == null || currentUser.getUserId() == null) {
            return AuthzResult.deny(permissionCode, targetTenantId, "unauthenticated");
        }
        return AuthzResult.allow(permissionCode, targetTenantId, "auth_only_passed");
    }

    /**
     * FULL 模式先执行租户与 RBAC 判断，再执行启用的策略约束。
     */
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

    /**
     * 检查用户是否处于目标租户范围内，并判断其角色是否拥有指定权限。
     */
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

    /**
     * 平台级权限要求调用者是平台管理员且角色拥有对应权限码。
     */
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

    /**
     * 汇总用户所有角色的权限码并判断是否包含目标权限。
     */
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

    /**
     * 写入每次权限检查的审计日志。
     */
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
