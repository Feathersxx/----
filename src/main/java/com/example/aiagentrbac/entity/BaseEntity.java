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
