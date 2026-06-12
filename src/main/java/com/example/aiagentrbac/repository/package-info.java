/**
 * 文件主要作用：
 * 说明 repository 包的职责边界：封装 Spring Data JPA 的实体 CRUD、派生查询和 JPQL 查询。
 *
 * 调用流程图：
 * 1. Spring Data JPA 扫描 Repository 接口
 *    ↓
 * 2. 根据方法名或 @Query 生成实现
 *    ↓
 * 3. Service 或 DataInitializer 注入并调用 Repository
 *    ↓
 * 4. Repository 读写 entity 包中的 JPA 实体
 *    ↓
 * 5. 查询结果返回 Service 继续执行业务判断或 DTO 转换
 */
/**
 * Spring Data JPA Repository 定义，封装实体查询和派生查询方法。
 */
package com.example.aiagentrbac.repository;
