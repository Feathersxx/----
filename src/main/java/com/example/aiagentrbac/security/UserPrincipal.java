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

public class UserPrincipal implements UserDetails {

    private final Long userId;
    private final String username;
    private final Long tenantId;
    private final String tenantCode;
    private final boolean platformAdmin;
    private final List<String> roleNames;
    private final String passwordHash;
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

    public Long getUserId() {
        return userId;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public String getTenantCode() {
        return tenantCode;
    }

    public boolean isPlatformAdmin() {
        return platformAdmin;
    }

    public List<String> getRoleNames() {
        return roleNames;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roleNames.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                .collect(Collectors.toUnmodifiableList());
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
