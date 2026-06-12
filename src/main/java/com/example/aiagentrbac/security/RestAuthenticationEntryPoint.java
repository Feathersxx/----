/**
 * 文件主要作用：
 * 处理未认证用户访问受保护接口时的入口响应，输出统一 401 JSON。
 *
 * 调用流程图：
 * 1. 请求访问需要认证的接口
 *    ↓
 * 2. SecurityFilterChain 未获得有效 Authentication
 *    ↓
 * 3. Spring Security 调用 RestAuthenticationEntryPoint.commence(...)
 *    ↓
 * 4. 设置 HTTP 状态为 401
 *    ↓
 * 5. 使用 ApiResponse.fail(...) 构造错误体
 *    ↓
 * 6. ObjectMapper 写出 JSON 响应
 */
package com.example.aiagentrbac.security;

import com.example.aiagentrbac.dto.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * 未认证访问受保护接口时的 JSON 响应入口。
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    /** 用于序列化统一响应体。 */
    private final ObjectMapper objectMapper;

    public RestAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 将 Spring Security 的认证异常转换为统一 401 JSON 响应。
     */
    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException, ServletException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiResponse<Map<String, String>> body = ApiResponse.fail(
                "Authentication required",
                Map.of("error", "unauthorized")
        );
        objectMapper.writeValue(response.getWriter(), body);
    }
}
