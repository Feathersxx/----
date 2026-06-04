package com.example.aiagentrbac.dto;

public class AuthzModeResponse {

    private String mode;

    public AuthzModeResponse() {
    }

    public AuthzModeResponse(String mode) {
        this.mode = mode;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
