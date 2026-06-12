/**
 * 文件主要作用：
 * 提供所有 JPA 实体共享的自增主键字段，减少实体类重复定义 id。
 *
 * 调用流程图：
 * 1. 具体实体继承 BaseEntity
 *    ↓
 * 2. JPA 扫描实体映射
 *    ↓
 * 3. @MappedSuperclass 将 id 映射到子类表
 *    ↓
 * 4. Repository.save(...) 持久化子类实体
 *    ↓
 * 5. 数据库按 IDENTITY 策略生成主键
 *    ↓
 * 6. 业务层通过 getId() 读取实体主键
 */
package com.example.aiagentrbac.entity;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

/**
 * 所有 JPA 实体共享的自增主键基类。
 */
@MappedSuperclass
public abstract class BaseEntity {

    /** 数据库自增主键。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 返回实体主键。
     */
    public Long getId() {
        return id;
    }

    /**
     * 设置实体主键，通常仅由 JPA 在持久化时维护。
     */
    public void setId(Long id) {
        this.id = id;
    }
}
