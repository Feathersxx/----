/**
 * 文件主要作用：
 * 处理用户名密码登录和当前用户资料转换，负责生成 JWT 登录响应。
 *
 * 调用流程图：
 * 1. AuthController 接收登录请求
 *    ↓
 * 2. 调用 AuthService.login(username, password)
 *    ↓
 * 3. 校验用户名和密码是否为空
 *    ↓
 * 4. 交给 AuthenticationManager 执行 Spring Security 认证
 *    ↓
 * 5. 认证失败时转换为 401 ResponseStatusException
 *    ↓
 * 6. 认证成功后取得 UserPrincipal
 *    ↓
 * 7. JwtTokenProvider.generateToken(...) 生成 JWT
 *    ↓
 * 8. 返回 AuthLoginResponse
 */
package com.example.aiagentrbac.service;

import com.example.aiagentrbac.dto.AuthLoginResponse;
import com.example.aiagentrbac.dto.CurrentUserResponse;
import com.example.aiagentrbac.security.JwtTokenProvider;
import com.example.aiagentrbac.security.UserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

/**
 * 用户认证和当前用户资料服务。
 */
@Service
public class AuthService {

    /** Spring Security 认证管理器。 */
    private final AuthenticationManager authenticationManager;

    /** JWT 生成和解析组件。 */
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(AuthenticationManager authenticationManager, JwtTokenProvider jwtTokenProvider) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    /**
     * 校验用户名密码并生成登录响应。
     */
    public AuthLoginResponse login(String username, String password) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "username and password are required");
        }

        Authentication authentication;
        try {
            // 让 Spring Security 统一处理密码匹配、用户加载和账号状态校验。
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, password)
            );
        } catch (BadCredentialsException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        } catch (DisabledException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User account is inactive");
        } catch (AuthenticationException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication failed");
        }

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        String token = jwtTokenProvider.generateToken(principal);

        AuthLoginResponse response = new AuthLoginResponse();
        response.setAccessToken(token);
        response.setUserId(principal.getUserId());
        response.setUsername(principal.getUsername());
        response.setTenantId(principal.getTenantId());
        response.setTenantCode(principal.getTenantCode());
        response.setPlatformAdmin(principal.isPlatformAdmin());
        response.setRoles(principal.getRoleNames());
        return response;
    }

    /**
     * 将安全上下文中的 Principal 转为前端可消费的当前用户响应。
     */
    public CurrentUserResponse me(UserPrincipal principal) {
        CurrentUserResponse response = new CurrentUserResponse();
        response.setUserId(principal.getUserId());
        response.setUsername(principal.getUsername());
        response.setTenantId(principal.getTenantId());
        response.setTenantCode(principal.getTenantCode());
        response.setPlatformAdmin(principal.isPlatformAdmin());
        response.setRoles(principal.getRoleNames());
        return response;
    }
}
