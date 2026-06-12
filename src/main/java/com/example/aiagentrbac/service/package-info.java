/**
 * 文件主要作用：
 * 说明 service 包的职责边界：承载认证、授权、策略、审计和 Agent 调用等核心业务流程。
 *
 * 调用流程图：
 * 1. Controller 接收 HTTP 请求
 *    ↓
 * 2. Controller 组装 CurrentUser、请求资源和客户端 IP
 *    ↓
 * 3. 调用 service 包中的业务服务
 *    ↓
 * 4. service 调用 repository 读写实体
 *    ↓
 * 5. service 返回 DTO 或抛出业务异常
 *    ↓
 * 6. Controller 或全局异常处理器输出统一响应
 */
/**
 * 业务服务层，承载认证、授权、策略、审计和 Agent 调用等核心流程。
 */
package com.example.aiagentrbac.service;
