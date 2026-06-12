/**
 * 文件主要作用：
 * 为 Spring Security 登录认证加载用户、租户和角色信息，并转换为 UserPrincipal。
 *
 * 调用流程图：
 * 1. AuthService.login(...) 触发 AuthenticationManager 认证
 *    ↓
 * 2. Spring Security 调用 loadUserByUsername(username)
 *    ↓
 * 3. UserRepository.findByUsernameWithTenant(...) 查询用户并预加载租户
 *    ↓
 * 4. 如果用户不存在或停用则抛认证异常
 *    ↓
 * 5. UserRoleRepository.findAllByUserIdWithRole(...) 查询角色
 *    ↓
 * 6. UserPrincipal.fromUser(...) 组装 Spring Security 用户主体
 *    ↓
 * 7. 返回给认证流程进行密码校验和后续登录处理
 */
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
