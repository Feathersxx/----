package com.example.aiagentrbac;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * AI Agent RBAC 示例系统的 Spring Boot 启动入口。
 */
@SpringBootApplication
public class AiAgentRbacApplication {

    /**
     * 启动应用上下文并加载 Web、JPA、安全等 Spring Boot 自动配置。
     */
    public static void main(String[] args) {
        SpringApplication.run(AiAgentRbacApplication.class, args);
    }
}
