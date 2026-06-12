/**
 * 文件主要作用：
 * 封装当前登录用户在 Spring Security 中使用的身份、租户、平台管理员标记和角色信息。
 *
 * 调用流程图：
 * 1. 登录认证时 CustomUserDetailsService 查询 User 和角色
 *    ↓
 * 2. 调用 UserPrincipal.fromUser(...) 创建带密码哈希的 Principal
 *    ↓
 * 3. JWT 请求认证时 JwtTokenProvider 解析 claims
 *    ↓
 * 4. 调用 UserPrincipal.fromTokenClaims(...) 创建无密码 Principal
 *    ↓
 * 5. getAuthorities() 将角色名转换成 ROLE_ 权限
 *    ↓
 * 6. Controller 通过 @AuthenticationPrincipal 获取该 Principal
 *    ↓
 * 7. DTO 或 Service 提取用户上下文继续业务处理
 */
package com.example.aiagentrbac.security;

import com.example.aiagentrbac.entity.Tenant;
import com.example.aiagentrbac.entity.User;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Spring Security 使用的当前用户主体。
 */
public class UserPrincipal implements UserDetails {

    /** 用户主键。 */
    private final Long userId;

    /** 登录用户名。 */
    private final String username;

    /** 用户所属租户 ID，平台管理员可为空。 */
    private final Long tenantId;

    /** 用户所属租户编码，平台管理员可为空。 */
    private final String tenantCode;

    /** 是否为平台管理员。 */
    private final boolean platformAdmin;

    /** 用户拥有的角色名列表。 */
    private final List<String> roleNames;

    /** 密码哈希，JWT 解析出的 Principal 不再携带真实密码。 */
    private final String passwordHash;

    /** 账号是否可用。 */
    private final boolean active;

    public UserPrincipal(
            Long userId,
            String username,
            Long tenantId,
            String tenantCode,
            boolean platformAdmin,
            List<String> roleNames,
            String passwordHash,
            boolean active
    ) {
        this.userId = userId;
        this.username = username;
        this.tenantId = tenantId;
        this.tenantCode = tenantCode;
        this.platformAdmin = platformAdmin;
        this.roleNames = roleNames == null ? List.of() : List.copyOf(roleNames);
        this.passwordHash = passwordHash;
        this.active = active;
    }

    /**
     * 从数据库用户实体创建 Principal。
     */
    public static UserPrincipal fromUser(User user, List<String> roleNames) {
        Tenant tenant = user.getTenant();
        return new UserPrincipal(
                user.getId(),
                user.getUsername(),
                tenant == null ? null : tenant.getId(),
                tenant == null ? null : tenant.getCode(),
                user.isPlatformAdmin(),
                roleNames,
                user.getPasswordHash(),
                user.isActive()
        );
    }

    /**
     * 从 JWT 声明创建 Principal。
     */
    public static UserPrincipal fromTokenClaims(
            Long userId,
            String username,
            Long tenantId,
            String tenantCode,
            boolean platformAdmin,
            List<String> roleNames
    ) {
        return new UserPrincipal(userId, username, tenantId, tenantCode, platformAdmin, roleNames, "", true);
    }

    /**
     * 返回用户主键。
     */
    public Long getUserId() {
        return userId;
    }

    /**
     * 返回租户 ID。
     */
    public Long getTenantId() {
        return tenantId;
    }

    /**
     * 返回租户编码。
     */
    public String getTenantCode() {
        return tenantCode;
    }

    /**
     * 判断用户是否为平台管理员。
     */
    public boolean isPlatformAdmin() {
        return platformAdmin;
    }

    /**
     * 返回角色名列表。
     */
    public List<String> getRoleNames() {
        return roleNames;
    }

    /**
     * 将角色名转换为 Spring Security 的 ROLE_ 权限对象。
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roleNames.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                .collect(Collectors.toUnmodifiableList());
    }

    /**
     * 返回密码哈希，供用户名密码登录阶段使用。
     */
    @Override
    public String getPassword() {
        return passwordHash;
    }

    /**
     * 返回登录用户名。
     */
    @Override
    public String getUsername() {
        return username;
    }

    /**
     * 示例应用不维护账号过期状态。
     */
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    /**
     * 示例应用不维护账号锁定状态。
     */
    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    /**
     * 示例应用不维护凭证过期状态。
     */
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /**
     * 返回账号启用状态。
     */
    @Override
    public boolean isEnabled() {
        return active;
    }
}
