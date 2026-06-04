package com.example.aiagentrbac.service;

import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Service;

@Service
public class AuthzModeService {

    private final AtomicReference<AuthzMode> currentMode = new AtomicReference<>(AuthzMode.RBAC_ONLY);

    public AuthzMode getCurrentMode() {
        return currentMode.get();
    }

    public String getCurrentModeValue() {
        return getCurrentMode().value();
    }

    public AuthzMode setMode(String rawMode) {
        AuthzMode mode = AuthzMode.fromValue(rawMode);
        currentMode.set(mode);
        return mode;
    }
}
