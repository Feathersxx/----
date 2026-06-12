package com.example.aiagentrbac.exception;

import com.example.aiagentrbac.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * REST 接口的全局异常处理器。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 将业务鉴权拒绝转换为 403 响应。
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleAccessDeniedException(AccessDeniedException ex) {
        ApiResponse<Map<String, String>> body = ApiResponse.fail(
                ex.getMessage(),
                Map.of("error", "forbidden", "reason", ex.getReason())
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
    }

    /**
     * 将主动抛出的 HTTP 状态异常转换为统一响应体。
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleResponseStatusException(ResponseStatusException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        HttpStatus resolvedStatus = status == null ? HttpStatus.BAD_REQUEST : status;
        ApiResponse<Map<String, String>> body = ApiResponse.fail(
                ex.getReason() == null ? "Request failed" : ex.getReason(),
                Map.of("error", resolvedStatus.name().toLowerCase())
        );
        return ResponseEntity.status(resolvedStatus).body(body);
    }

    /**
     * 捕获未预期异常，避免直接暴露框架默认错误页。
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleException(Exception ex) {
        ApiResponse<Map<String, String>> body = ApiResponse.fail(
                "Internal server error",
                Map.of("error", ex.getClass().getSimpleName())
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }
}
