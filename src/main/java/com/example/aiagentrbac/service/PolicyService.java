package com.example.aiagentrbac.service;

import com.example.aiagentrbac.dto.AuthzResult;
import com.example.aiagentrbac.dto.CurrentUser;
import com.example.aiagentrbac.entity.PolicyConstraint;
import com.example.aiagentrbac.entity.Tenant;
import com.example.aiagentrbac.repository.AccessLogRepository;
import com.example.aiagentrbac.repository.PermissionRepository;
import com.example.aiagentrbac.repository.PolicyConstraintRepository;
import com.example.aiagentrbac.repository.TenantRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PolicyService {

    public static final String CONSTRAINT_TIME_WINDOW = "time_window";
    public static final String CONSTRAINT_REQUEST_RATE = "request_rate";
    public static final String REASON_TIME_WINDOW_DENIED = "time_window_denied";
    public static final String REASON_RATE_LIMITED = "rate_limited";

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");
    private static final String CHECK_PERMISSION_ACTION_PREFIX = "check_permission:";

    private final PolicyConstraintRepository policyConstraintRepository;
    private final TenantRepository tenantRepository;
    private final PermissionRepository permissionRepository;
    private final AccessLogRepository accessLogRepository;
    private final ObjectMapper objectMapper;

    public PolicyService(
            PolicyConstraintRepository policyConstraintRepository,
            TenantRepository tenantRepository,
            PermissionRepository permissionRepository,
            AccessLogRepository accessLogRepository,
            ObjectMapper objectMapper
    ) {
        this.policyConstraintRepository = policyConstraintRepository;
        this.tenantRepository = tenantRepository;
        this.permissionRepository = permissionRepository;
        this.accessLogRepository = accessLogRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public AuthzResult evaluatePolicies(CurrentUser currentUser, Long targetTenantId, String permissionCode) {
        if (targetTenantId == null || permissionCode == null || permissionCode.isBlank()) {
            return AuthzResult.allow(permissionCode, targetTenantId, "policy_skipped");
        }

        List<PolicyConstraint> policies = policyConstraintRepository
                .findAllByTenant_IdAndPermissionCodeAndEnabledTrueOrderByIdAsc(targetTenantId, permissionCode);

        for (PolicyConstraint policy : policies) {
            if (CONSTRAINT_TIME_WINDOW.equalsIgnoreCase(policy.getConstraintType())) {
                AuthzResult result = evaluateTimeWindowPolicy(policy, targetTenantId, permissionCode);
                if (!result.isAllowed()) {
                    return result;
                }
                continue;
            }

            if (CONSTRAINT_REQUEST_RATE.equalsIgnoreCase(policy.getConstraintType())) {
                AuthzResult result = evaluateRequestRatePolicy(currentUser, policy, targetTenantId, permissionCode);
                if (!result.isAllowed()) {
                    return result;
                }
            }
        }

        return AuthzResult.allow(permissionCode, targetTenantId, "policy_passed");
    }

    @Transactional(readOnly = true)
    public List<PolicyConstraint> listAllPolicies() {
        return policyConstraintRepository.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public List<PolicyConstraint> listPoliciesByTenant(Long tenantId) {
        return policyConstraintRepository.findAllByTenant_IdOrderByIdAsc(tenantId);
    }

    @Transactional(readOnly = true)
    public PolicyConstraint getPolicyOrThrow(Long policyId) {
        return policyConstraintRepository.findById(policyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Policy not found"));
    }

    @Transactional
    public PolicyConstraint createPolicy(
            Long tenantId,
            String permissionCode,
            String constraintType,
            JsonNode value,
            Boolean enabled
    ) {
        if (tenantId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tenantId is required");
        }
        if (permissionCode == null || permissionCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "permissionCode is required");
        }

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "tenantId not found"));

        String normalizedPermissionCode = permissionCode.trim();
        permissionRepository.findByCode(normalizedPermissionCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "permissionCode not found"));

        String normalizedConstraintType = normalizeConstraintType(constraintType);
        String normalizedValue = normalizeAndValidateValue(normalizedConstraintType, value);

        PolicyConstraint policyConstraint = new PolicyConstraint();
        policyConstraint.setTenant(tenant);
        policyConstraint.setPermissionCode(normalizedPermissionCode);
        policyConstraint.setConstraintType(normalizedConstraintType);
        policyConstraint.setValue(normalizedValue);
        policyConstraint.setEnabled(enabled == null || enabled);
        return policyConstraintRepository.save(policyConstraint);
    }

    @Transactional
    public PolicyConstraint updatePolicyEnabled(Long policyId, boolean enabled) {
        PolicyConstraint policyConstraint = getPolicyOrThrow(policyId);
        policyConstraint.setEnabled(enabled);
        return policyConstraintRepository.save(policyConstraint);
    }

    @Transactional
    public void deletePolicy(Long policyId) {
        PolicyConstraint policyConstraint = getPolicyOrThrow(policyId);
        policyConstraintRepository.delete(policyConstraint);
    }

    private AuthzResult evaluateTimeWindowPolicy(PolicyConstraint policy, Long tenantId, String permissionCode) {
        JsonNode value = readJsonObject(policy.getValue(), "policy.value");
        String startText = requiredText(value, "start", "time_window.start is required");
        String endText = requiredText(value, "end", "time_window.end is required");

        LocalTime start = parseHm(startText, "time_window.start must be HH:mm");
        LocalTime end = parseHm(endText, "time_window.end must be HH:mm");
        LocalTime now = LocalTime.now();

        boolean allowed = isWithinWindow(now, start, end);
        if (allowed) {
            return AuthzResult.allow(permissionCode, tenantId, "time_window_passed");
        }

        String detail = toDetailJson(Map.of(
                "policyId", policy.getId(),
                "constraintType", CONSTRAINT_TIME_WINDOW,
                "now", now.format(HH_MM),
                "start", startText,
                "end", endText
        ));
        return AuthzResult.deny(permissionCode, tenantId, REASON_TIME_WINDOW_DENIED, detail);
    }

    private AuthzResult evaluateRequestRatePolicy(
            CurrentUser currentUser,
            PolicyConstraint policy,
            Long tenantId,
            String permissionCode
    ) {
        JsonNode value = readJsonObject(policy.getValue(), "policy.value");
        int windowSeconds = requiredPositiveInt(value, "windowSeconds", "request_rate.windowSeconds must be > 0");
        int maxRequests = requiredPositiveInt(value, "maxRequests", "request_rate.maxRequests must be > 0");

        String action = CHECK_PERMISSION_ACTION_PREFIX + permissionCode;
        LocalDateTime windowStart = LocalDateTime.now().minusSeconds(windowSeconds);
        LocalDateTime policyCreatedAt = policy.getCreatedAt();
        if (policyCreatedAt != null && policyCreatedAt.isAfter(windowStart)) {
            windowStart = policyCreatedAt;
        }

        String scope;
        long currentRequests;
        if (useUserScope(currentUser, tenantId)) {
            scope = "user";
            currentRequests = accessLogRepository
                    .countByUserIdAndTenantIdAndActionAndAuthzModeAndCreatedAtGreaterThanEqual(
                            currentUser.getUserId(),
                            tenantId,
                            action,
                            AuthzMode.FULL.value(),
                            windowStart
                    );
        } else {
            scope = "tenant";
            currentRequests = accessLogRepository
                    .countByTenantIdAndActionAndAuthzModeAndCreatedAtGreaterThanEqual(
                            tenantId,
                            action,
                            AuthzMode.FULL.value(),
                            windowStart
                    );
        }

        if (currentRequests < maxRequests) {
            return AuthzResult.allow(permissionCode, tenantId, "request_rate_passed");
        }

        String detail = toDetailJson(Map.of(
                "policyId", policy.getId(),
                "constraintType", CONSTRAINT_REQUEST_RATE,
                "scope", scope,
                "windowSeconds", windowSeconds,
                "maxRequests", maxRequests,
                "currentRequests", currentRequests
        ));
        return AuthzResult.deny(permissionCode, tenantId, REASON_RATE_LIMITED, detail);
    }

    private boolean useUserScope(CurrentUser currentUser, Long tenantId) {
        if (currentUser == null || currentUser.getUserId() == null) {
            return false;
        }
        if (currentUser.isPlatformAdmin()) {
            return true;
        }
        return !Objects.equals(currentUser.getTenantId(), tenantId);
    }

    private boolean isWithinWindow(LocalTime now, LocalTime start, LocalTime end) {
        if (start.equals(end)) {
            return true;
        }
        if (start.isBefore(end)) {
            return !now.isBefore(start) && !now.isAfter(end);
        }
        return !now.isBefore(start) || !now.isAfter(end);
    }

    private String normalizeConstraintType(String constraintType) {
        if (constraintType == null || constraintType.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "constraintType is required");
        }
        String normalized = constraintType.trim().toLowerCase();
        if (!CONSTRAINT_TIME_WINDOW.equals(normalized) && !CONSTRAINT_REQUEST_RATE.equals(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "unsupported constraintType: " + constraintType);
        }
        return normalized;
    }

    private String normalizeAndValidateValue(String constraintType, JsonNode rawValue) {
        JsonNode value = toValueObject(rawValue);
        if (CONSTRAINT_TIME_WINDOW.equals(constraintType)) {
            String startText = requiredText(value, "start", "time_window.start is required");
            String endText = requiredText(value, "end", "time_window.end is required");
            parseHm(startText, "time_window.start must be HH:mm");
            parseHm(endText, "time_window.end must be HH:mm");
            ObjectNode sanitized = objectMapper.createObjectNode();
            sanitized.put("start", startText);
            sanitized.put("end", endText);
            return writeJson(sanitized);
        }

        int windowSeconds = requiredPositiveInt(value, "windowSeconds", "request_rate.windowSeconds must be > 0");
        int maxRequests = requiredPositiveInt(value, "maxRequests", "request_rate.maxRequests must be > 0");
        ObjectNode sanitized = objectMapper.createObjectNode();
        sanitized.put("windowSeconds", windowSeconds);
        sanitized.put("maxRequests", maxRequests);
        return writeJson(sanitized);
    }

    private JsonNode toValueObject(JsonNode rawValue) {
        if (rawValue == null || rawValue.isNull()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "value is required");
        }
        if (rawValue.isTextual()) {
            return readJsonObject(rawValue.asText(), "value");
        }
        if (!rawValue.isObject()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "value must be a JSON object");
        }
        return rawValue;
    }

    private JsonNode readJsonObject(String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " is blank");
        }
        try {
            JsonNode node = objectMapper.readTree(raw);
            if (!node.isObject()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must be a JSON object");
            }
            return node;
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must be valid JSON");
        }
    }

    private String requiredText(JsonNode node, String field, String message) {
        JsonNode value = node.path(field);
        if (!value.isTextual() || value.asText().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return value.asText().trim();
    }

    private int requiredPositiveInt(JsonNode node, String field, String message) {
        JsonNode value = node.path(field);
        if (!value.canConvertToInt()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        int intValue = value.asInt();
        if (intValue <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return intValue;
    }

    private LocalTime parseHm(String value, String message) {
        try {
            return LocalTime.parse(value, HH_MM);
        } catch (DateTimeParseException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private String toDetailJson(Map<String, Object> detail) {
        return writeJson(objectMapper.valueToTree(detail));
    }

    private String writeJson(JsonNode node) {
        try {
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "value serialization failed");
        }
    }
}
