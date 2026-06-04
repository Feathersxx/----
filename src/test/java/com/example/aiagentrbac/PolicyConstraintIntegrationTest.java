package com.example.aiagentrbac;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.aiagentrbac.entity.AccessLog;
import com.example.aiagentrbac.repository.AccessLogRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class PolicyConstraintIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccessLogRepository accessLogRepository;

    @Test
    void shouldApplyRequestRateOnlyInFullMode() throws Exception {
        String adminToken = loginAndGetToken("admin", "password123");
        LoginInfo alice = login("alice", "password123");

        mockMvc.perform(put("/api/authz/mode")
                        .header("Authorization", bearer(adminToken))
                        .contentType(APPLICATION_JSON)
                        .content("{\"mode\":\"full\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode").value("full"));

        String createPolicyBody = """
                {
                  "tenantId": %d,
                  "permissionCode": "agent:invoke",
                  "constraintType": "request_rate",
                  "value": {"windowSeconds": 60, "maxRequests": 3},
                  "enabled": true
                }
                """.formatted(alice.tenantId());

        MvcResult createPolicyResult = mockMvc.perform(post("/api/policies")
                        .header("Authorization", bearer(adminToken))
                        .contentType(APPLICATION_JSON)
                        .content(createPolicyBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.constraintType").value("request_rate"))
                .andReturn();
        long policyId = objectMapper.readTree(createPolicyResult.getResponse().getContentAsString())
                .path("data")
                .path("id")
                .asLong();

        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/agents/agent-a/invoke")
                            .header("Authorization", bearer(alice.token()))
                            .contentType(APPLICATION_JSON))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/agents/agent-a/invoke")
                        .header("Authorization", bearer(alice.token()))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.data.reason").value("rate_limited"));

        Optional<AccessLog> deniedPolicyLog = accessLogRepository.findAll().stream()
                .filter(log -> "check_permission:agent:invoke".equals(log.getAction()))
                .filter(log -> "rate_limited".equals(log.getReason()))
                .findFirst();

        if (deniedPolicyLog.isEmpty()
                || deniedPolicyLog.get().getDetail() == null
                || !deniedPolicyLog.get().getDetail().contains("request_rate")) {
            throw new AssertionError("Expected denied policy log with detail");
        }

        mockMvc.perform(delete("/api/policies/" + policyId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/policies")
                        .header("Authorization", bearer(adminToken))
                        .contentType(APPLICATION_JSON)
                        .content(createPolicyBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.constraintType").value("request_rate"));

        mockMvc.perform(post("/api/agents/agent-a/invoke")
                        .header("Authorization", bearer(alice.token()))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/authz/mode")
                        .header("Authorization", bearer(adminToken))
                        .contentType(APPLICATION_JSON)
                        .content("{\"mode\":\"rbac_only\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode").value("rbac_only"));

        mockMvc.perform(post("/api/agents/agent-a/invoke")
                        .header("Authorization", bearer(alice.token()))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        return login(username, password).token();
    }

    private LoginInfo login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = root.path("data").path("accessToken").asText();
        long tenantId = root.path("data").path("tenantId").asLong();
        return new LoginInfo(token, tenantId);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private record LoginInfo(String token, long tenantId) {
    }
}
