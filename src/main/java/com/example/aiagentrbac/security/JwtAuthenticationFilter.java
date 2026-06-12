/**
 * 文件主要作用：
 * 在每个请求中解析 Authorization Bearer JWT，建立或拒绝 Spring Security 认证上下文。
 *
 * 调用流程图：
 * 1. HTTP 请求进入 Spring Security 过滤器链
 *    ↓
 * 2. JwtAuthenticationFilter 读取 Authorization 请求头
 *    ↓
 * 3. 没有 Bearer 令牌时继续后续过滤器
 *    ↓
 * 4. Bearer 令牌为空时直接返回 401
 *    ↓
 * 5. 调用 JwtTokenProvider.getAuthentication(token)
 *    ↓
 * 6. 解析成功则写入 SecurityContextHolder
 *    ↓
 * 7. 解析失败则清空上下文并返回统一 401 JSON
 */
package com.example.aiagentrbac.security;

import com.example.aiagentrbac.dto.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 每个请求执行一次的 JWT 认证过滤器。
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** JWT 解析组件。 */
    private final JwtTokenProvider jwtTokenProvider;

    /** 用于输出 JSON 错误响应。 */
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider, ObjectMapper objectMapper) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.objectMapper = objectMapper;
    }

    /**
     * 从 Authorization: Bearer 头中解析令牌并建立 Spring Security 认证上下文。
     */
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(authorizationHeader) || !authorizationHeader.startsWith("Bearer ")) {
            // 未携带 Bearer 令牌时继续后续过滤器，由授权规则决定是否允许匿名访问。
            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(7).trim();
        if (!StringUtils.hasText(token)) {
            writeUnauthorized(response, "Invalid Authorization header", "empty_bearer_token");
            return;
        }

        try {
            Authentication authentication = jwtTokenProvider.getAuthentication(token);
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            writeUnauthorized(response, "Invalid or expired token", "invalid_token");
        }
    }

    /**
     * 直接写入统一格式的 401 响应。
     */
    private void writeUnauthorized(HttpServletResponse response, String message, String errorCode) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiResponse<Map<String, String>> body = ApiResponse.fail(
                message,
                Map.of("error", errorCode)
        );
        objectMapper.writeValue(response.getWriter(), body);
    }
}
