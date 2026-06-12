/**
 * 文件主要作用：
 * 应用启动后幂等写入演示数据，包括租户、权限、角色、用户、角色绑定和 Agent。
 *
 * 调用流程图：
 * 1. Spring Boot 启动完成后发现 ApplicationRunner
 *    ↓
 * 2. 调用 DataInitializer.run(...)
 *    ↓
 * 3. getOrCreateTenant(...) 创建或复用演示租户
 *    ↓
 * 4. getOrCreatePermission(...) 创建或复用权限码
 *    ↓
 * 5. getOrCreateRole(...) 创建或复用角色
 *    ↓
 * 6. bindRolePermissions(...) 建立角色和权限关系
 *    ↓
 * 7. getOrCreateUser(...) 创建或复用演示用户
 *    ↓
 * 8. bindUserRole(...) 建立用户和角色关系
 *    ↓
 * 9. getOrCreateAgent(...) 创建或复用租户默认 Agent
 */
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

/**
 * 应用启动时写入演示用的租户、权限、角色、用户和 Agent 数据。
 *
 * <p>所有创建逻辑都采用 get-or-create 方式，重复启动时不会插入重复记录。</p>
 */
@Component
public class DataInitializer implements ApplicationRunner {

    /** 演示数据初始化日志。 */
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    /** 所有演示用户共享的初始密码，仅用于本地演示环境。 */
    private static final String DEFAULT_PASSWORD = "password123";

    /** 租户数据访问对象。 */
    private final TenantRepository tenantRepository;

    /** 权限数据访问对象。 */
    private final PermissionRepository permissionRepository;

    /** 角色数据访问对象。 */
    private final RoleRepository roleRepository;

    /** 角色和权限关联数据访问对象。 */
    private final RolePermissionRepository rolePermissionRepository;

    /** 用户数据访问对象。 */
    private final UserRepository userRepository;

    /** 用户和角色关联数据访问对象。 */
    private final UserRoleRepository userRoleRepository;

    /** Agent 数据访问对象。 */
    private final AgentRepository agentRepository;

    /** 用于保存演示用户密码哈希的编码器。 */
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
        // 初始化两个租户，用于演示租户隔离。
        Tenant tenantA = getOrCreateTenant("tenant-a", "Tenant A");
        Tenant tenantB = getOrCreateTenant("tenant-b", "Tenant B");

        // 权限码是鉴权服务和 API 端点之间的稳定契约。
        Map<String, Permission> permissions = new LinkedHashMap<>();
        permissions.put("agent:invoke", getOrCreatePermission("agent:invoke", "调用 Agent"));
        permissions.put("agent:manage", getOrCreatePermission("agent:manage", "管理 Agent"));
        permissions.put("policy:manage", getOrCreatePermission("policy:manage", "管理策略"));
        permissions.put("audit:read", getOrCreatePermission("audit:read", "查看审计日志"));
        permissions.put("user:manage", getOrCreatePermission("user:manage", "管理用户"));
        permissions.put("authz:mode:manage", getOrCreatePermission("authz:mode:manage", "切换鉴权模式"));

        // 角色是权限集合的命名容器，本示例中角色本身不绑定租户。
        Role platformAdminRole = getOrCreateRole("platform_admin", "平台管理员");
        Role tenantAdminRole = getOrCreateRole("tenant_admin", "租户管理员");
        Role callerRole = getOrCreateRole("caller_user", "普通 Agent 调用者");
        Role auditorRole = getOrCreateRole("auditor", "审计员");

        // 将权限绑定到角色，形成后续 RBAC 判断的数据基础。
        bindRolePermissions(platformAdminRole, permissions.values().stream().toList());
        bindRolePermissions(tenantAdminRole, List.of(
                permissions.get("user:manage"),
                permissions.get("agent:manage"),
                permissions.get("policy:manage"),
                permissions.get("audit:read")
        ));
        bindRolePermissions(callerRole, List.of(permissions.get("agent:invoke")));
        bindRolePermissions(auditorRole, List.of(permissions.get("audit:read")));

        // 演示用户覆盖平台管理员、普通租户用户、租户管理员和审计员等典型身份。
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

        // 每个租户各创建一个默认 Agent，便于验证租户隔离和调用鉴权。
        getOrCreateAgent(tenantA, "agent-a", "tenant-a 的默认 Agent");
        getOrCreateAgent(tenantB, "agent-b", "tenant-b 的默认 Agent");

        log.info("实验数据初始化完成: tenants/permissions/roles/users/agents 已就绪。");
    }

    /**
     * 按租户编码查找租户，不存在时创建。
     */
    private Tenant getOrCreateTenant(String code, String name) {
        return tenantRepository.findByCode(code).orElseGet(() -> {
            Tenant tenant = new Tenant();
            tenant.setCode(code);
            tenant.setName(name);
            return tenantRepository.save(tenant);
        });
    }

    /**
     * 按权限码查找权限，不存在时创建。
     */
    private Permission getOrCreatePermission(String code, String description) {
        return permissionRepository.findByCode(code).orElseGet(() -> {
            Permission permission = new Permission();
            permission.setCode(code);
            permission.setDescription(description);
            return permissionRepository.save(permission);
        });
    }

    /**
     * 按角色名查找平台级角色，不存在时创建。
     */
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

    /**
     * 幂等地绑定角色权限，已有绑定会被跳过。
     */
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

    /**
     * 按用户名查找用户，不存在时用默认密码创建。
     */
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

    /**
     * 幂等地为用户分配角色。
     */
    private void bindUserRole(User user, Role role) {
        if (!userRoleRepository.existsByUserAndRole(user, role)) {
            UserRole userRole = new UserRole();
            userRole.setUser(user);
            userRole.setRole(role);
            userRoleRepository.save(userRole);
        }
    }

    /**
     * 按租户编码和 Agent 名称查找 Agent，不存在时创建。
     */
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
