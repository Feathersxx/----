/**
 * 文件主要作用：
 * 负责审计日志的条件查询、租户范围限定和全量清空操作。
 *
 * 调用流程图：
 * 1. AuditController 完成 audit:read 权限校验
 *    ↓
 * 2. 调用 AuditLogService.queryLogs(...)
 *    ↓
 * 3. 根据 CurrentUser 判断平台管理员或租户用户范围
 *    ↓
 * 4. 组合 decision/action/reason/authzMode 等过滤条件
 *    ↓
 * 5. 使用 AccessLogRepository 分页倒序查询
 *    ↓
 * 6. 将 AccessLog 转换为 AuditLogResponse
 *    ↓
 * 7. 返回日志列表；清空时统计数量后批量删除日志
 */
package com.example.aiagentrbac.service;

import com.example.aiagentrbac.dto.AuditLogResponse;
import com.example.aiagentrbac.dto.CurrentUser;
import com.example.aiagentrbac.entity.AccessLog;
import com.example.aiagentrbac.repository.AccessLogRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * 审计日志查询和维护服务。
 */
@Service
public class AuditLogService {

    /** 未指定 limit 时默认返回的日志条数。 */
    private static final int DEFAULT_LIMIT = 100;

    /** 审计日志数据访问对象。 */
    private final AccessLogRepository accessLogRepository;

    public AuditLogService(AccessLogRepository accessLogRepository) {
        this.accessLogRepository = accessLogRepository;
    }

    /**
     * 按调用者范围和可选过滤条件查询审计日志。
     */
    @Transactional(readOnly = true)
    public List<AuditLogResponse> queryLogs(
            CurrentUser currentUser,
            String decision,
            String action,
            String reason,
            String authzMode,
            Integer limit
    ) {
        int resolvedLimit = resolveLimit(limit);
        Long scopedTenantId = currentUser.isPlatformAdmin() ? null : requireTenantId(currentUser);

        Specification<AccessLog> spec = buildSpec(scopedTenantId, decision, action, reason, authzMode);
        PageRequest page = PageRequest.of(0, resolvedLimit, Sort.by(Sort.Direction.DESC, "createdAt"));

        return accessLogRepository.findAll(spec, page).getContent().stream()
                .map(AuditLogResponse::fromEntity)
                .toList();
    }

    /**
     * 清空全部审计日志并返回删除前的总数。
     */
    @Transactional
    public long clearAllLogs() {
        long deletedCount = accessLogRepository.count();
        accessLogRepository.deleteAllInBatch();
        return deletedCount;
    }

    /**
     * 将租户范围和查询参数拼装为 JPA Specification。
     */
    private Specification<AccessLog> buildSpec(
            Long tenantId,
            String decision,
            String action,
            String reason,
            String authzMode
    ) {
        List<Specification<AccessLog>> conditions = new ArrayList<>();
        if (tenantId != null) {
            conditions.add((root, query, cb) -> cb.equal(root.get("tenantId"), tenantId));
        }
        if (hasText(decision)) {
            conditions.add((root, query, cb) -> cb.equal(root.get("decision"), decision.trim()));
        }
        if (hasText(action)) {
            conditions.add((root, query, cb) -> cb.equal(root.get("action"), action.trim()));
        }
        if (hasText(reason)) {
            conditions.add((root, query, cb) -> cb.equal(root.get("reason"), reason.trim()));
        }
        if (hasText(authzMode)) {
            conditions.add((root, query, cb) -> cb.equal(root.get("authzMode"), authzMode.trim()));
        }

        Specification<AccessLog> spec = Specification.where(null);
        for (Specification<AccessLog> condition : conditions) {
            spec = spec.and(condition);
        }
        return spec;
    }

    /**
     * 解析查询上限，防止零或负数进入分页查询。
     */
    private int resolveLimit(Integer limit) {
        if (limit == null) {
            return DEFAULT_LIMIT;
        }
        if (limit <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be greater than 0");
        }
        return limit;
    }

    /**
     * 非平台用户必须带有租户上下文，才能限定其日志可见范围。
     */
    private Long requireTenantId(CurrentUser currentUser) {
        if (currentUser.getTenantId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "tenant context is required");
        }
        return currentUser.getTenantId();
    }

    /**
     * 判断字符串是否包含非空白字符。
     */
    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
