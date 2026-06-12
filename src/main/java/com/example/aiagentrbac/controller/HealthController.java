/**
 * 文件主要作用：
 * 提供无需认证的健康检查接口，用于前端、部署平台或监控系统探活。
 *
 * 调用流程图：
 * 1. 客户端请求 /health
 *    ↓
 * 2. SecurityConfig 放行健康检查路径
 *    ↓
 * 3. HealthController.health() 构造状态数据
 *    ↓
 * 4. ApiResponse.success(...) 包装 status=UP
 *    ↓
 * 5. 返回应用在线状态
 */
package com.example.aiagentrbac.controller;

import com.example.aiagentrbac.dto.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 健康检查接口。
 */
@RestController
@RequestMapping
public class HealthController {

    /**
     * 返回应用在线状态，供部署环境或前端探活使用。
     */
    @GetMapping("/health")
    public ApiResponse<Map<String, String>> health() {
        return ApiResponse.success("System is running", Map.of("status", "UP"));
    }
}
