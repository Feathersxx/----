package com.example.aiagentrbac.config;

import com.example.aiagentrbac.entity.Agent;
import com.example.aiagentrbac.entity.Permission;
import com.example.aiagentrbac.entity.Role;
import com.example.aiagentrbac.entity.RolePermission;
import com.example.aiagentrbac.entity.Tenant;
import com.example.aiagentrbac.entity.User;
import com.example.aiagentrbac.entity.UserRole;
import com.example.aiagentrbac.repository.AgentRepository;
import com.example.aiagentrbac.repository.PermissionRepository;
import com.example.aiagentrbac.repository.RolePermissionRepository;
import com.example.aiagentrbac.repository.RoleRepository;
import com.example.aiagentrbac.repository.TenantRepository;
import com.example.aiagentrbac.repository.UserRepository;
import com.example.aiagentrbac.repository.UserRoleRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String DEFAULT_PASSWORD = "password123";

    private final TenantRepository tenantRepository;
    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final AgentRepository agentRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            TenantRepository tenantRepository,
            PermissionRepository permissionRepository,
            RoleRepository roleRepository,
            RolePermissionRepository rolePermissionRepository,
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            AgentRepository agentRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.tenantRepository = tenantRepository;
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.agentRepository = agentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Tenant tenantA = getOrCreateTenant("tenant-a", "Tenant A");
        Tenant tenantB = getOrCreateTenant("tenant-b", "Tenant B");

        Map<String, Permission> permissions = new LinkedHashMap<>();
        permissions.put("agent:invoke", getOrCreatePermission("agent:invoke", "调用 Agent"));
        permissions.put("agent:manage", getOrCreatePermission("agent:manage", "管理 Agent"));
        permissions.put("policy:manage", getOrCreatePermission("policy:manage", "管理策略"));
        permissions.put("audit:read", getOrCreatePermission("audit:read", "查看审计日志"));
        permissions.put("user:manage", getOrCreatePermission("user:manage", "管理用户"));
        permissions.put("authz:mode:manage", getOrCreatePermission("authz:mode:manage", "切换鉴权模式"));

        Role platformAdminRole = getOrCreateRole("platform_admin", "平台管理员");
        Role tenantAdminRole = getOrCreateRole("tenant_admin", "租户管理员");
        Role callerRole = getOrCreateRole("caller_user", "普通 Agent 调用者");
        Role auditorRole = getOrCreateRole("auditor", "审计员");

        bindRolePermissions(platformAdminRole, permissions.values().stream().toList());
        bindRolePermissions(tenantAdminRole, List.of(
                permissions.get("user:manage"),
                permissions.get("agent:manage"),
                permissions.get("policy:manage"),
                permissions.get("audit:read")
        ));
        bindRolePermissions(callerRole, List.of(permissions.get("agent:invoke")));
        bindRolePermissions(auditorRole, List.of(permissions.get("audit:read")));

        User admin = getOrCreateUser("admin", "平台管理员", null, true);
        User alice = getOrCreateUser("alice", "Alice", tenantA, false);
        User bob = getOrCreateUser("bob", "Bob", tenantB, false);
        User tenantAAdmin = getOrCreateUser("tenantAAdmin", "Tenant A Admin", tenantA, false);
        User auditorA = getOrCreateUser("auditorA", "Auditor A", tenantA, false);
        getOrCreateUser("guestA", "Guest A", tenantA, false);

        bindUserRole(admin, platformAdminRole);
        bindUserRole(alice, callerRole);
        bindUserRole(bob, callerRole);
        bindUserRole(tenantAAdmin, tenantAdminRole);
        bindUserRole(auditorA, auditorRole);

        getOrCreateAgent(tenantA, "agent-a", "tenant-a 的默认 Agent");
        getOrCreateAgent(tenantB, "agent-b", "tenant-b 的默认 Agent");

        log.info("实验数据初始化完成: tenants/permissions/roles/users/agents 已就绪。");
    }

    private Tenant getOrCreateTenant(String code, String name) {
        return tenantRepository.findByCode(code).orElseGet(() -> {
            Tenant tenant = new Tenant();
            tenant.setCode(code);
            tenant.setName(name);
            return tenantRepository.save(tenant);
        });
    }

    private Permission getOrCreatePermission(String code, String description) {
        return permissionRepository.findByCode(code).orElseGet(() -> {
            Permission permission = new Permission();
            permission.setCode(code);
            permission.setDescription(description);
            return permissionRepository.save(permission);
        });
    }

    private Role getOrCreateRole(String name, String description) {
        return roleRepository.findByName(name).orElseGet(() -> {
            Role role = new Role();
            role.setName(name);
            role.setDescription(description);
            role.setTenant(null);
            role.setActive(true);
            return roleRepository.save(role);
        });
    }

    private void bindRolePermissions(Role role, List<Permission> permissions) {
        for (Permission permission : permissions) {
            if (!rolePermissionRepository.existsByRoleAndPermission(role, permission)) {
                RolePermission rolePermission = new RolePermission();
                rolePermission.setRole(role);
                rolePermission.setPermission(permission);
                rolePermissionRepository.save(rolePermission);
            }
        }
    }

    private User getOrCreateUser(String username, String fullName, Tenant tenant, boolean platformAdmin) {
        return userRepository.findByUsername(username).orElseGet(() -> {
            User user = new User();
            user.setUsername(username);
            user.setPasswordHash(passwordEncoder.encode(DEFAULT_PASSWORD));
            user.setFullName(fullName);
            user.setTenant(tenant);
            user.setPlatformAdmin(platformAdmin);
            user.setActive(true);
            return userRepository.save(user);
        });
    }

    private void bindUserRole(User user, Role role) {
        if (!userRoleRepository.existsByUserAndRole(user, role)) {
            UserRole userRole = new UserRole();
            userRole.setUser(user);
            userRole.setRole(role);
            userRoleRepository.save(userRole);
        }
    }

    private Agent getOrCreateAgent(Tenant tenant, String name, String description) {
        return agentRepository.findByTenant_CodeAndName(tenant.getCode(), name).orElseGet(() -> {
            Agent agent = new Agent();
            agent.setTenant(tenant);
            agent.setName(name);
            agent.setDescription(description);
            agent.setActive(true);
            return agentRepository.save(agent);
        });
    }
}
