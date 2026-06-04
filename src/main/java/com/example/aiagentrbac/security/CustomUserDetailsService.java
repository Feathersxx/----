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

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;

    public CustomUserDetailsService(UserRepository userRepository, UserRoleRepository userRoleRepository) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
    }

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
