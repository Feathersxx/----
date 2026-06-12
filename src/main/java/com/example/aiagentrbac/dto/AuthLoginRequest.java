/**
 * 文件主要作用：
 * 表示登录接口请求体，承载前端提交的用户名和明文密码。
 *
 * 调用流程图：
 * 1. 前端 POST /api/auth/login
 *    ↓
 * 2. Jackson 将 JSON 请求体反序列化为 AuthLoginRequest
 *    ↓
 * 3. AuthController 读取 username 和 password
 *    ↓
 * 4. 调用 AuthService.login(...)
 *    ↓
 * 5. AuthService 校验非空并交给 AuthenticationManager 认证
 *    ↓
 * 6. 认证成功后返回 AuthLoginResponse
 */
package com.example.aiagentrbac.dto;

/**
 * 登录请求体。
 */
public class AuthLoginRequest {

    /** 登录用户名。 */
    private String username;

    /** 明文密码，仅用于请求传入，不会持久化。 */
    private String password;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
