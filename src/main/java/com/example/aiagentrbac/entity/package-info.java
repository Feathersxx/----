/**
 * 文件主要作用：
 * 说明 entity 包的数据模型范围，覆盖租户、用户、角色、权限、Agent、策略和审计日志。
 *
 * 调用流程图：
 * 1. Spring Data JPA 扫描 entity 包
 *    ↓
 * 2. 根据实体注解生成表映射和关联关系
 *    ↓
 * 3. Repository 读写这些实体
 *    ↓
 * 4. Service 基于实体执行认证、授权、策略和审计业务
 *    ↓
 * 5. DTO 将实体字段转换为前端响应
 */
/**
 * JPA 实体定义，描述租户、用户、角色、权限、Agent、策略和审计日志的数据模型。
 */
package com.example.aiagentrbac.entity;
