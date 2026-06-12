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
