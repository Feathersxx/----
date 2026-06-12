/**
 * 文件主要作用：
 * 说明 security 包的职责边界：JWT、Principal、认证过滤器和未认证响应入口。
 *
 * 调用流程图：
 * 1. 登录请求通过 CustomUserDetailsService 校验用户
 *    ↓
 * 2. JwtTokenProvider 签发包含身份和角色的 JWT
 *    ↓
 * 3. 后续请求进入 JwtAuthenticationFilter
 *    ↓
 * 4. 过滤器解析 JWT 并写入 SecurityContext
 *    ↓
 * 5. Controller 通过 @AuthenticationPrincipal 使用 UserPrincipal
 *    ↓
 * 6. 未认证访问由 RestAuthenticationEntryPoint 返回 401 JSON
 */
/**
 * Spring Security 集成代码，包括 JWT、Principal、认证过滤器和认证入口。
 */
package com.example.aiagentrbac.security;
