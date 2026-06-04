package com.example.aiagentrbac.service;

import java.util.Arrays;

public enum AuthzMode {
    AUTH_ONLY("auth_only"),
    RBAC_ONLY("rbac_only"),
    FULL("full");

    private final String value;

    AuthzMode(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static AuthzMode fromValue(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("mode is required");
        }

        String normalized = raw.trim();
        return Arrays.stream(values())
                .filter(mode -> mode.value.equalsIgnoreCase(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("unsupported mode: " + raw));
    }
}
