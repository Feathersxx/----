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
