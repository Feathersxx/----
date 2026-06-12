/**
 * 文件主要作用：
 * 负责 JWT 的签发、签名校验、声明解析，并把令牌转换为 Spring Security Authentication。
 *
 * 调用流程图：
 * 1. 登录成功后 AuthService 调用 generateToken(UserPrincipal)
 *    ↓
 * 2. 将 userId、tenantId、tenantCode、platformAdmin、roles 写入 JWT
 *    ↓
 * 3. 使用 HS256 密钥签名并返回 accessToken
 *    ↓
 * 4. 后续请求由 JwtAuthenticationFilter 传入 token
 *    ↓
 * 5. getAuthentication(...) 校验签名和过期时间
 *    ↓
 * 6. 从 claims 重建 UserPrincipal
 *    ↓
 * 7. 返回 UsernamePasswordAuthenticationToken 给安全上下文
 */
package com.example.aiagentrbac.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

/**
 * JWT 生成和解析组件。
 */
@Component
public class JwtTokenProvider {

    /** HMAC 签名密钥。 */
    private final SecretKey secretKey;

    /** 令牌有效期，单位为秒。 */
    private final long expirationSeconds;

    public JwtTokenProvider(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-seconds:7200}") long expirationSeconds
    ) {
        if (secret == null || secret.length() < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 32 characters long.");
        }
        // JJWT 要求 HS256 密钥具备足够长度，配置校验可提前暴露部署问题。
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationSeconds = expirationSeconds;
    }

    /**
     * 根据登录用户生成包含租户、平台管理员标记和角色的 JWT。
     */
    public String generateToken(UserPrincipal principal) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(expirationSeconds);

        return Jwts.builder()
                .setSubject(principal.getUsername())
                .claim("userId", principal.getUserId())
                .claim("tenantId", principal.getTenantId())
                .claim("tenantCode", principal.getTenantCode())
                .claim("platformAdmin", principal.isPlatformAdmin())
                .claim("roles", principal.getRoleNames())
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiry))
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 解析 JWT 并构建 Spring Security Authentication。
     */
    public Authentication getAuthentication(String token) {
        Claims claims = parseClaims(token);
        String username = claims.getSubject();
        Long userId = toLong(claims.get("userId"));
        Long tenantId = toLong(claims.get("tenantId"));
        String tenantCode = claims.get("tenantCode", String.class);
        Boolean platformAdmin = claims.get("platformAdmin", Boolean.class);
        List<String> roleNames = toStringList(claims.get("roles"));

        UserPrincipal principal = UserPrincipal.fromTokenClaims(
                userId,
                username,
                tenantId,
                tenantCode,
                Boolean.TRUE.equals(platformAdmin),
                roleNames
        );

        return new UsernamePasswordAuthenticationToken(
                principal,
                token,
                roleNames.stream()
                        .filter(Objects::nonNull)
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                        .collect(Collectors.toUnmodifiableList())
        );
    }

    /**
     * 校验签名和过期时间后返回声明体。
     */
    private Claims parseClaims(String token) throws JwtException {
        Jws<Claims> claimsJws = Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token);
        return claimsJws.getBody();
    }

    /**
     * 将 JWT 中可能的数字或字符串值转换为 Long。
     */
    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(value.toString());
    }

    /**
     * 将 JWT roles 声明转换为不可变字符串列表。
     */
    @SuppressWarnings("unchecked")
    private List<String> toStringList(Object value) {
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).collect(Collectors.toUnmodifiableList());
        }
        return List.of(String.valueOf(value));
    }
}
