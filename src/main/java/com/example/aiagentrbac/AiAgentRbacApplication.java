/**
 * 文件主要作用：
 * Spring Boot 应用启动入口，负责拉起 AI Agent RBAC 示例系统的应用上下文。
 *
 * 调用流程图：
 * 1. 命令行或 IDE 调用 main(...)
 *    ↓
 * 2. SpringApplication.run(...) 启动 Spring Boot
 *    ↓
 * 3. 自动配置 Web、JPA、Security 等基础能力
 *    ↓
 * 4. 扫描并注册 Controller、Service、Repository、Config 等 Bean
 *    ↓
 * 5. 执行启动后的数据初始化与 Web 请求监听
 */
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
