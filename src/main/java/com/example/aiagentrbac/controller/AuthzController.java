/**
 * 文件主要作用：
 * 提供显式权限检查和鉴权模式查询、切换接口。
 *
 * 调用流程图：
 * 1. 前端请求 /api/authz/check 或 /api/authz/mode
 *    ↓
 * 2. check 接口转换 CurrentUser 并提取 clientIp/resource
 *    ↓
 * 3. 调用 AuthorizationService.checkPermission(...) 得到 AuthzResult
 *    ↓
 * 4. get mode 接口读取 AuthzModeService.getCurrentModeValue()
 *    ↓
 * 5. update mode 接口先调用 assertPlatformPermission(...) 校验平台权限
 *    ↓
 * 6. 权限通过后调用 AuthzModeService.setMode(...)
 *    ↓
 * 7. 返回当前鉴权模式或权限检查结果
 */
package com.example.aiagentrbac.controller;

import com.example.aiagentrbac.dto.ApiResponse;
import com.example.aiagentrbac.dto.AuthzModeResponse;
import com.example.aiagentrbac.dto.AuthzModeUpdateRequest;
import com.example.aiagentrbac.dto.AuthzResult;
import com.example.aiagentrbac.dto.CurrentUser;
import com.example.aiagentrbac.security.UserPrincipal;
import com.example.aiagentrbac.service.AuthorizationService;
import com.example.aiagentrbac.service.AuthzModeService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * 鉴权检查和鉴权模式管理接口。
 */
@RestController
@RequestMapping("/api/authz")
public class AuthzController {

    /** 修改鉴权模式所需的平台级权限码。 */
    private static final String AUTHZ_MODE_MANAGE_PERMISSION = "authz:mode:manage";

    /** 统一鉴权服务。 */
    private final AuthorizationService authorizationService;

    /** 当前鉴权模式的内存状态服务。 */
    private final AuthzModeService authzModeService;

    public AuthzController(AuthorizationService authorizationService, AuthzModeService authzModeService) {
        this.authorizationService = authorizationService;
        this.authzModeService = authzModeService;
    }

    /**
     * 显式检查当前用户对某租户权限码的访问结果。
     */
    @GetMapping("/check")
    public ApiResponse<AuthzResult> checkPermission(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam("tenantId") Long tenantId,
            @RequestParam("permission") String permissionCode,
            HttpServletRequest request
    ) {
        CurrentUser currentUser = CurrentUser.fromPrincipal(principal);
        String clientIp = extractClientIp(request);
        String resource = request.getRequestURI();

        AuthzResult result = authorizationService.checkPermission(
                currentUser,
                tenantId,
                permissionCode,
                resource,
                clientIp
        );

        return ApiResponse.success("Authorization checked", result);
    }

    /**
     * 查询当前鉴权模式。
     */
    @GetMapping("/mode")
    public ApiResponse<AuthzModeResponse> getMode() {
        return ApiResponse.success("Authz mode fetched", new AuthzModeResponse(authzModeService.getCurrentModeValue()));
    }

    /**
     * 修改鉴权模式，仅平台管理员且具备 authz:mode:manage 权限时允许。
     */
    @PutMapping("/mode")
    public ApiResponse<AuthzModeResponse> updateMode(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody(required = false) AuthzModeUpdateRequest request,
            HttpServletRequest httpRequest
    ) {
        CurrentUser currentUser = principal == null ? null : CurrentUser.fromPrincipal(principal);
        authorizationService.assertPlatformPermission(
                currentUser,
                AUTHZ_MODE_MANAGE_PERMISSION,
                httpRequest.getRequestURI(),
                extractClientIp(httpRequest)
        );

        if (request == null || request.getMode() == null || request.getMode().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "mode is required");
        }

        try {
            authzModeService.setMode(request.getMode());
            return ApiResponse.success("Authz mode updated", new AuthzModeResponse(authzModeService.getCurrentModeValue()));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    /**
     * 提取用于鉴权日志的客户端 IP。
     */
    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
