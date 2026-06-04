package com.example.aiagentrbac;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.aiagentrbac.repository.AccessLogRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class AuditLogsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccessLogRepository accessLogRepository;

    @Test
    void shouldEnforceAuditReadAndTenantIsolation() throws Exception {
        LoginInfo admin = login("admin", "password123");
        LoginInfo alice = login("alice", "password123");
        LoginInfo bob = login("bob", "password123");
        LoginInfo auditorA = login("auditorA", "password123");

        mockMvc.perform(post("/api/agents/agent-a/invoke")
                        .header("Authorization", bearer(alice.token()))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/agents/agent-b/invoke")
                        .header("Authorization", bearer(bob.token()))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isOk());

        MvcResult adminResult = mockMvc.perform(get("/api/audit/logs")
                        .header("Authorization", bearer(admin.token()))
                        .param("action", "agent:invoke")
                        .param("decision", "allow")
                        .param("limit", "200"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode adminRoot = objectMapper.readTree(adminResult.getResponse().getContentAsString());
        Set<Long> adminTenantIds = extractTenantIds(adminRoot.path("data"));
        assertThat(adminTenantIds).contains(alice.tenantId(), bob.tenantId());

        MvcResult auditorResult = mockMvc.perform(get("/api/audit/logs")
                        .header("Authorization", bearer(auditorA.token()))
                        .param("action", "agent:invoke")
                        .param("decision", "allow")
                        .param("limit", "200"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode auditorRoot = objectMapper.readTree(auditorResult.getResponse().getContentAsString());
        Set<Long> auditorTenantIds = extractTenantIds(auditorRoot.path("data"));
        assertThat(auditorTenantIds).isNotEmpty();
        assertThat(auditorTenantIds).containsOnly(alice.tenantId());

        mockMvc.perform(get("/api/audit/logs")
                        .header("Authorization", bearer(alice.token())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.data.reason").value("permission_denied"));
    }

    @Test
    void shouldAllowPlatformAdminToClearAuditLogs() throws Exception {
        LoginInfo admin = login("admin", "password123");
        LoginInfo tenantAdmin = login("tenantAAdmin", "password123");
        LoginInfo alice = login("alice", "password123");

        mockMvc.perform(post("/api/agents/agent-a/invoke")
                        .header("Authorization", bearer(alice.token()))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isOk());

        assertThat(accessLogRepository.count()).isGreaterThan(0);

        mockMvc.perform(delete("/api/audit/logs")
                        .header("Authorization", bearer(tenantAdmin.token())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.data.reason").value("platform_admin_required"));

        MvcResult result = mockMvc.perform(delete("/api/audit/logs")
                        .header("Authorization", bearer(admin.token())))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(root.path("data").asLong()).isGreaterThan(0);
        assertThat(accessLogRepository.count()).isZero();
    }

    private Set<Long> extractTenantIds(JsonNode dataNode) {
        return StreamSupport.stream(dataNode.spliterator(), false)
                .map(node -> node.path("tenantId").asLong())
                .collect(Collectors.toSet());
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
