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
