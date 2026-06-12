/**
 * 文件主要作用：
 * 提供审计日志查询和清空接口，并在进入审计服务前执行读取权限校验。
 *
 * 调用流程图：
 * 1. 前端请求 /api/audit/logs
 *    ↓
 * 2. Controller 根据 UserPrincipal 构造 CurrentUser
 *    ↓
 * 3. 平台管理员使用平台级租户，普通用户要求自身租户上下文
 *    ↓
 * 4. 调用 AuthorizationService.assertPermission(...) 或 assertPlatformPermission(...)
 *    ↓
 * 5. 权限通过后调用 AuditLogService.queryLogs(...) 或 clearAllLogs(...)
 *    ↓
 * 6. 将日志列表或清空数量包装为 ApiResponse
 */
package com.example.aiagentrbac.controller;

import com.example.aiagentrbac.dto.ApiResponse;
import com.example.aiagentrbac.dto.AuditLogResponse;
import com.example.aiagentrbac.dto.CurrentUser;
import com.example.aiagentrbac.security.UserPrincipal;
import com.example.aiagentrbac.service.AuditLogService;
import com.example.aiagentrbac.service.AuthorizationService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * 审计日志查询和清理接口。
 */
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    /** 读取审计日志所需的权限码。 */
    private static final String AUDIT_READ_PERMISSION = "audit:read";

    /** 平台级鉴权使用的虚拟租户 ID。 */
    private static final long PLATFORM_LEVEL_TENANT_ID = 0L;

    /** 执行访问控制校验并写入鉴权日志。 */
    private final AuthorizationService authorizationService;

    /** 审计日志查询、过滤和清理服务。 */
    private final AuditLogService auditLogService;

    public AuditController(AuthorizationService authorizationService, AuditLogService auditLogService) {
        this.authorizationService = authorizationService;
        this.auditLogService = auditLogService;
    }

    /**
     * 按可选条件查询审计日志。
     *
     * <p>平台管理员可查看全局日志，租户用户只能查看自己租户范围内的日志。</p>
     */
    @GetMapping("/logs")
    public ApiResponse<List<AuditLogResponse>> queryLogs(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(value = "decision", required = false) String decision,
            @RequestParam(value = "action", required = false) String action,
            @RequestParam(value = "reason", required = false) String reason,
            @RequestParam(value = "authzMode", required = false) String authzMode,
            @RequestParam(value = "limit", required = false) Integer limit,
            HttpServletRequest request
    ) {
        CurrentUser currentUser = CurrentUser.fromPrincipal(principal);
        Long authTenantId = currentUser.isPlatformAdmin()
                ? PLATFORM_LEVEL_TENANT_ID
                : requireTenantId(currentUser);

        authorizationService.assertPermission(
                currentUser,
                authTenantId,
                AUDIT_READ_PERMISSION,
                request.getRequestURI(),
                extractClientIp(request)
        );

        List<AuditLogResponse> data = auditLogService.queryLogs(
                currentUser,
                decision,
                action,
                reason,
                authzMode,
                limit
        );
        return ApiResponse.success("Audit logs fetched", data);
    }

    /**
     * 清空全部审计日志，仅平台管理员可以执行。
     */
    @DeleteMapping("/logs")
    public ApiResponse<Long> clearLogs(
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request
    ) {
        CurrentUser currentUser = CurrentUser.fromPrincipal(principal);
        authorizationService.assertPlatformPermission(
                currentUser,
                AUDIT_READ_PERMISSION,
                request.getRequestURI(),
                extractClientIp(request)
        );

        long deletedCount = auditLogService.clearAllLogs();
        return ApiResponse.success("Audit logs cleared", deletedCount);
    }

    /**
     * 确保非平台用户具备租户上下文，否则无法安全地限定审计范围。
     */
    private Long requireTenantId(CurrentUser currentUser) {
        if (currentUser.getTenantId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "tenant context is required");
        }
        return currentUser.getTenantId();
    }

    /**
     * 提取用于审计的客户端 IP。
     */
    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
