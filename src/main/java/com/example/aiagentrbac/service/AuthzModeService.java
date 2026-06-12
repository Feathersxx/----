/**
 * 文件主要作用：
 * 在内存中保存并切换当前鉴权模式，供鉴权服务和审计日志读取。
 *
 * 调用流程图：
 * 1. 系统启动时 currentMode 默认为 RBAC_ONLY
 *    ↓
 * 2. AuthzController 查询模式时调用 getCurrentModeValue()
 *    ↓
 * 3. AuthzController 更新模式时调用 setMode(rawMode)
 *    ↓
 * 4. setMode 调用 AuthzMode.fromValue(...) 解析字符串
 *    ↓
 * 5. 使用 AtomicReference 更新当前模式
 *    ↓
 * 6. AuthorizationService 后续鉴权读取最新模式
 */
package com.example.aiagentrbac.service;

import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Service;

/**
 * 保存当前鉴权模式的内存服务。
 *
 * <p>本示例使用 AtomicReference 便于运行时切换模式，重启后会恢复默认值。</p>
 */
@Service
public class AuthzModeService {

    /** 当前生效的鉴权模式，默认只启用 RBAC。 */
    private final AtomicReference<AuthzMode> currentMode = new AtomicReference<>(AuthzMode.RBAC_ONLY);

    /**
     * 返回当前鉴权模式枚举。
     */
    public AuthzMode getCurrentMode() {
        return currentMode.get();
    }

    /**
     * 返回当前鉴权模式的外部字符串值。
     */
    public String getCurrentModeValue() {
        return getCurrentMode().value();
    }

    /**
     * 解析并更新当前鉴权模式。
     */
    public AuthzMode setMode(String rawMode) {
        AuthzMode mode = AuthzMode.fromValue(rawMode);
        currentMode.set(mode);
        return mode;
    }
}
