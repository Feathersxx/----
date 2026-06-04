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

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private static final String AUDIT_READ_PERMISSION = "audit:read";
    private static final long PLATFORM_LEVEL_TENANT_ID = 0L;

    private final AuthorizationService authorizationService;
    private final AuditLogService auditLogService;

    public AuditController(AuthorizationService authorizationService, AuditLogService auditLogService) {
        this.authorizationService = authorizationService;
        this.auditLogService = auditLogService;
    }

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
