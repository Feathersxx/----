/**
 * 文件主要作用：
 * 配置 Spring Security 的无状态 JWT 认证、匿名路径、异常入口和密码编码器。
 *
 * 调用流程图：
 * 1. Spring 容器加载 SecurityConfig
 *    ↓
 * 2. 创建 SecurityFilterChain
 *    ↓
 * 3. 关闭 CSRF 并设置 STATELESS 会话
 *    ↓
 * 4. 配置登录、静态资源、健康检查、H2 控制台可匿名访问
 *    ↓
 * 5. 其余请求要求认证
 *    ↓
 * 6. 将 JwtAuthenticationFilter 放到用户名密码过滤器之前
 *    ↓
 * 7. 暴露 PasswordEncoder 和 AuthenticationManager 供登录流程使用
 */
package com.example.aiagentrbac.config;

import com.example.aiagentrbac.security.JwtAuthenticationFilter;
import com.example.aiagentrbac.security.RestAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security 配置，定义 JWT 认证、匿名访问路径和无状态会话策略。
 */
@Configuration
public class SecurityConfig {

    /** 从 Authorization 头解析 JWT 并写入安全上下文的过滤器。 */
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    /** 未认证访问受保护资源时返回统一 JSON 响应。 */
    private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            RestAuthenticationEntryPoint restAuthenticationEntryPoint
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.restAuthenticationEntryPoint = restAuthenticationEntryPoint;
    }

    /**
     * 构建 HTTP 安全过滤链。
     *
     * <p>登录页、静态资源、健康检查和 H2 控制台允许匿名访问，其余接口必须携带有效 JWT。</p>
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(restAuthenticationEntryPoint))
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/",
                                "/*.html",
                                "/*.css",
                                "/*.js",
                                "/api/auth/login",
                                "/health",
                                "/h2-console/**"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * 提供 BCrypt 密码编码器，用于演示用户密码哈希和登录校验。
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 暴露 Spring Security 认证管理器，供登录服务执行用户名密码认证。
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration)
            throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}
