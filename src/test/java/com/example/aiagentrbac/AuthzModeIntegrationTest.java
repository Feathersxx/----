package com.example.aiagentrbac;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.aiagentrbac.entity.AccessLog;
import com.example.aiagentrbac.repository.AccessLogRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class AuthzModeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccessLogRepository accessLogRepository;

    @Test
    void shouldSwitchModesAndAffectCrossTenantAgentInvoke() throws Exception {
        String adminToken = loginAndGetToken("admin", "password123");
        String aliceToken = loginAndGetToken("alice", "password123");

        mockMvc.perform(get("/api/authz/mode")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode").value("rbac_only"));

        mockMvc.perform(put("/api/authz/mode")
                        .header("Authorization", bearer(adminToken))
                        .contentType(APPLICATION_JSON)
                        .content("{\"mode\":\"auth_only\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode").value("auth_only"));

        mockMvc.perform(post("/api/agents/agent-b/invoke")
                        .header("Authorization", bearer(aliceToken))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.agentId").value("agent-b"));

        mockMvc.perform(put("/api/authz/mode")
                        .header("Authorization", bearer(adminToken))
                        .contentType(APPLICATION_JSON)
                        .content("{\"mode\":\"rbac_only\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode").value("rbac_only"));

        mockMvc.perform(post("/api/agents/agent-b/invoke")
                        .header("Authorization", bearer(aliceToken))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.data.reason").value("tenant_denied"));

        Set<String> authzModes = accessLogRepository.findAll().stream()
                .filter(log -> "agent:invoke".equals(log.getAction()))
                .map(AccessLog::getAuthzMode)
                .collect(Collectors.toSet());

        assertThat(authzModes).contains("auth_only", "rbac_only");
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("accessToken").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
