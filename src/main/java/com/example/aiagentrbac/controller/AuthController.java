package com.example.aiagentrbac.controller;

import com.example.aiagentrbac.dto.ApiResponse;
import com.example.aiagentrbac.dto.AuthLoginRequest;
import com.example.aiagentrbac.dto.AuthLoginResponse;
import com.example.aiagentrbac.dto.CurrentUserResponse;
import com.example.aiagentrbac.security.UserPrincipal;
import com.example.aiagentrbac.service.AuthService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录和当前用户信息接口。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** 认证服务，负责用户名密码校验和 JWT 生成。 */
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * 使用用户名和密码登录，成功后返回 JWT 和基础身份信息。
     */
    @PostMapping("/login")
    public ApiResponse<AuthLoginResponse> login(@RequestBody(required = false) AuthLoginRequest request) {
        String username = request == null ? null : request.getUsername();
        String password = request == null ? null : request.getPassword();
        AuthLoginResponse response = authService.login(username, password);
        return ApiResponse.success("Login successful", response);
    }

    /**
     * 返回当前 JWT 对应的用户资料。
     */
    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success("Current user fetched", authService.me(principal));
    }
}
