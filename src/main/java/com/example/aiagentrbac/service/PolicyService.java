/**
 * 文件主要作用：
 * 管理策略约束的 CRUD，并在 FULL 鉴权模式下执行时间窗口和请求频率策略。
 *
 * 调用流程图：
 * 1. PolicyController 调用策略 CRUD 方法，或 AuthorizationService 调用 evaluatePolicies(...)
 *    ↓
 * 2. 创建策略时校验 tenantId、permissionCode、constraintType 和 value
 *    ↓
 * 3. 标准化策略类型和值后保存 PolicyConstraint
 *    ↓
 * 4. 执行策略时按租户和权限码查询已启用策略
 *    ↓
 * 5. time_window 策略比较当前时间是否在允许窗口内
 *    ↓
 * 6. request_rate 策略统计审计日志中的近期请求次数
 *    ↓
 * 7. 任一策略拒绝则返回 deny AuthzResult
 *    ↓
 * 8. 全部通过则返回 allow AuthzResult
 */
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

/**
 * 策略约束服务，负责策略 CRUD 与 FULL 模式下的策略执行。
 */
@Service
public class PolicyService {

    /** 时间窗口策略类型。 */
    public static final String CONSTRAINT_TIME_WINDOW = "time_window";

    /** 请求频率策略类型。 */
    public static final String CONSTRAINT_REQUEST_RATE = "request_rate";

    /** 时间窗口策略拒绝原因。 */
    public static final String REASON_TIME_WINDOW_DENIED = "time_window_denied";

    /** 请求频率策略拒绝原因。 */
    public static final String REASON_RATE_LIMITED = "rate_limited";

    /** 策略时间配置使用的 HH:mm 格式。 */
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    /** 权限检查动作在审计日志中的前缀。 */
    private static final String CHECK_PERMISSION_ACTION_PREFIX = "check_permission:";

    /** 策略约束数据访问对象。 */
    private final PolicyConstraintRepository policyConstraintRepository;

    /** 租户数据访问对象，用于创建策略时校验目标租户。 */
    private final TenantRepository tenantRepository;

    /** 权限数据访问对象，用于创建策略时校验权限码。 */
    private final PermissionRepository permissionRepository;

    /** 访问日志数据访问对象，用于请求频率策略统计。 */
    private final AccessLogRepository accessLogRepository;

    /** JSON 序列化组件，用于解析和标准化策略值。 */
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

    /**
     * 对指定租户和权限码执行所有启用策略。
     */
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

    /**
     * 查询全部策略，主要供平台管理员使用。
     */
    @Transactional(readOnly = true)
    public List<PolicyConstraint> listAllPolicies() {
        return policyConstraintRepository.findAllByOrderByIdAsc();
    }

    /**
     * 查询指定租户的策略。
     */
    @Transactional(readOnly = true)
    public List<PolicyConstraint> listPoliciesByTenant(Long tenantId) {
        return policyConstraintRepository.findAllByTenant_IdOrderByIdAsc(tenantId);
    }

    /**
     * 根据 ID 获取策略，不存在时抛出 404。
     */
    @Transactional(readOnly = true)
    public PolicyConstraint getPolicyOrThrow(Long policyId) {
        return policyConstraintRepository.findById(policyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Policy not found"));
    }

    /**
     * 创建策略约束，并在保存前校验租户、权限码、类型和值格式。
     */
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

    /**
     * 更新策略启用状态。
     */
    @Transactional
    public PolicyConstraint updatePolicyEnabled(Long policyId, boolean enabled) {
        PolicyConstraint policyConstraint = getPolicyOrThrow(policyId);
        policyConstraint.setEnabled(enabled);
        return policyConstraintRepository.save(policyConstraint);
    }

    /**
     * 删除策略约束。
     */
    @Transactional
    public void deletePolicy(Long policyId) {
        PolicyConstraint policyConstraint = getPolicyOrThrow(policyId);
        policyConstraintRepository.delete(policyConstraint);
    }

    /**
     * 评估时间窗口策略，支持跨午夜窗口。
     */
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

    /**
     * 评估请求频率策略，基于审计日志统计最近窗口内的权限检查次数。
     */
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
            // 新策略只统计创建之后的请求，避免历史日志立即触发限流。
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

    /**
     * 判断频率策略是否按用户维度统计。
     */
    private boolean useUserScope(CurrentUser currentUser, Long tenantId) {
        if (currentUser == null || currentUser.getUserId() == null) {
            return false;
        }
        if (currentUser.isPlatformAdmin()) {
            return true;
        }
        return !Objects.equals(currentUser.getTenantId(), tenantId);
    }

    /**
     * 判断当前时间是否落在配置窗口内。
     */
    private boolean isWithinWindow(LocalTime now, LocalTime start, LocalTime end) {
        if (start.equals(end)) {
            return true;
        }
        if (start.isBefore(end)) {
            return !now.isBefore(start) && !now.isAfter(end);
        }
        return !now.isBefore(start) || !now.isAfter(end);
    }

    /**
     * 标准化并校验策略类型。
     */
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

    /**
     * 按策略类型校验 value，并输出字段顺序稳定的 JSON 字符串。
     */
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

    /**
     * 接受 JSON 对象或 JSON 字符串形式的 value，并统一转为对象节点。
     */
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

    /**
     * 从字符串读取 JSON 对象。
     */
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

    /**
     * 读取必填文本字段并去除首尾空白。
     */
    private String requiredText(JsonNode node, String field, String message) {
        JsonNode value = node.path(field);
        if (!value.isTextual() || value.asText().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return value.asText().trim();
    }

    /**
     * 读取必填正整数字段。
     */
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

    /**
     * 解析 HH:mm 格式时间。
     */
    private LocalTime parseHm(String value, String message) {
        try {
            return LocalTime.parse(value, HH_MM);
        } catch (DateTimeParseException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    /**
     * 将策略拒绝详情序列化为 JSON 字符串。
     */
    private String toDetailJson(Map<String, Object> detail) {
        return writeJson(objectMapper.valueToTree(detail));
    }

    /**
     * 统一 JSON 序列化并转换为客户端错误。
     */
    private String writeJson(JsonNode node) {
        try {
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "value serialization failed");
        }
    }
}
