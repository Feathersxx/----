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

@RestController
@RequestMapping("/api/authz")
public class AuthzController {

    private static final String AUTHZ_MODE_MANAGE_PERMISSION = "authz:mode:manage";

    private final AuthorizationService authorizationService;
    private final AuthzModeService authzModeService;

    public AuthzController(AuthorizationService authorizationService, AuthzModeService authzModeService) {
        this.authorizationService = authorizationService;
        this.authzModeService = authzModeService;
    }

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

    @GetMapping("/mode")
    public ApiResponse<AuthzModeResponse> getMode() {
        return ApiResponse.success("Authz mode fetched", new AuthzModeResponse(authzModeService.getCurrentModeValue()));
    }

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

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
