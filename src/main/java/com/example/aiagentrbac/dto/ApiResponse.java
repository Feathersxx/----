/**
 * 文件主要作用：
 * 定义 REST 接口统一响应结构，成功和失败响应都通过它保持固定 JSON 形状。
 *
 * 调用流程图：
 * 1. Controller 或异常处理器准备返回数据
 *    ↓
 * 2. 成功场景调用 ApiResponse.success(message, data)
 *    ↓
 * 3. 失败场景调用 ApiResponse.fail(message, data)
 *    ↓
 * 4. 自动写入 success、message、data、timestamp
 *    ↓
 * 5. Jackson 序列化为 JSON
 *    ↓
 * 6. 前端按统一结构读取响应
 */
package com.example.aiagentrbac.dto;

import java.time.Instant;

/**
 * REST API 的统一响应包装。
 */
public class ApiResponse<T> {

    /** 请求是否成功。 */
    private boolean success;

    /** 面向客户端展示或调试的消息。 */
    private String message;

    /** 业务数据或错误详情。 */
    private T data;

    /** 响应生成时间。 */
    private Instant timestamp;

    /**
     * Jackson 反序列化使用的无参构造。
     */
    public ApiResponse() {
    }

    /**
     * 创建完整响应对象。
     */
    public ApiResponse(boolean success, String message, T data, Instant timestamp) {
        this.success = success;
        this.message = message;
        this.data = data;
        this.timestamp = timestamp;
    }

    /**
     * 构造成功响应。
     */
    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(true, message, data, Instant.now());
    }

    /**
     * 构造失败响应。
     */
    public static <T> ApiResponse<T> fail(String message, T data) {
        return new ApiResponse<>(false, message, data, Instant.now());
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
