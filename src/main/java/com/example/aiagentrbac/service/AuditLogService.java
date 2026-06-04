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

@Service
public class AuditLogService {

    private static final int DEFAULT_LIMIT = 100;

    private final AccessLogRepository accessLogRepository;

    public AuditLogService(AccessLogRepository accessLogRepository) {
        this.accessLogRepository = accessLogRepository;
    }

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

    @Transactional
    public long clearAllLogs() {
        long deletedCount = accessLogRepository.count();
        accessLogRepository.deleteAllInBatch();
        return deletedCount;
    }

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

    private int resolveLimit(Integer limit) {
        if (limit == null) {
            return DEFAULT_LIMIT;
        }
        if (limit <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be greater than 0");
        }
        return limit;
    }

    private Long requireTenantId(CurrentUser currentUser) {
        if (currentUser.getTenantId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "tenant context is required");
        }
        return currentUser.getTenantId();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
