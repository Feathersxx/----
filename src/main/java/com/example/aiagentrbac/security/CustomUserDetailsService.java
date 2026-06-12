package com.example.aiagentrbac.security;

import com.example.aiagentrbac.entity.User;
import com.example.aiagentrbac.entity.UserRole;
import com.example.aiagentrbac.repository.UserRepository;
import com.example.aiagentrbac.repository.UserRoleRepository;
import java.util.List;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spring Security 用户加载服务。
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    /** 用户数据访问对象。 */
    private final UserRepository userRepository;

    /** 用户角色关系数据访问对象。 */
    private final UserRoleRepository userRoleRepository;

    public CustomUserDetailsService(UserRepository userRepository, UserRoleRepository userRoleRepository) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
    }

    /**
     * 按用户名加载用户、租户和角色，并转换为 UserPrincipal。
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsernameWithTenant(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        if (!user.isActive()) {
            throw new DisabledException("User account is inactive");
        }

        List<String> roleNames = userRoleRepository.findAllByUserIdWithRole(user.getId()).stream()
                .map(UserRole::getRole)
                .map(role -> role.getName())
                .toList();

        return UserPrincipal.fromUser(user, roleNames);
    }
}
