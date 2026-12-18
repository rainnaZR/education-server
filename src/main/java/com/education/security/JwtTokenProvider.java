package com.education.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

/**
 * JWT 生成与解析组件：使用 HS256 对称签名，签发者与过期时间可通过配置覆盖。
 */
@Component
public class JwtTokenProvider {

    private static final String CLAIM_USERNAME = "username";
    private static final String CLAIM_ROLE = "role";
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey secretKey;
    private final long expireSeconds;
    private final String issuer;

    /**
     * 构造 JWT 组件并校验密钥长度（HS256 至少需要 256 位即 32 字节）。
     *
     * @param secret        签名密钥，可由环境变量 JWT_SECRET 注入
     * @param expireSeconds token 有效期（秒）
     * @param issuer        token 签发者
     */
    public JwtTokenProvider(@Value("${app.jwt.secret}") String secret,
                            @Value("${app.jwt.expire-seconds}") long expireSeconds,
                            @Value("${app.jwt.issuer}") String issuer) {
        byte[] keyBytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("JWT 密钥长度不能少于 32 字节");
        }
        if (expireSeconds <= 0) {
            throw new IllegalArgumentException("JWT 有效期必须大于 0 秒");
        }
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
        this.expireSeconds = expireSeconds;
        this.issuer = issuer;
    }

    /**
     * 为指定用户签发 JWT，subject 为用户 ID，附带 username 与 role 声明。
     *
     * @param userId   用户 ID
     * @param username 登录账号
     * @param roleCode 角色编码（ADMIN / STUDENT）
     * @return 紧凑格式的 JWT 字符串
     */
    public String generateToken(Long userId, String username, String roleCode) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expireSeconds * 1000L);
        return Jwts.builder()
                .issuer(issuer)
                .subject(String.valueOf(userId))
                .claim(CLAIM_USERNAME, username)
                .claim(CLAIM_ROLE, roleCode)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * 校验并解析 JWT，返回登录用户上下文。
     * token 过期、签名不合法或签发者不匹配时抛出 JwtException / IllegalArgumentException，由调用方决定如何处理。
     *
     * @param token JWT 字符串（不含 Bearer 前缀）
     * @return 包含用户 ID、账号与角色的登录用户
     */
    public LoginUser parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        Long userId = Long.valueOf(claims.getSubject());
        String username = claims.get(CLAIM_USERNAME, String.class);
        String role = claims.get(CLAIM_ROLE, String.class);
        List<String> roles = role == null || role.isBlank() ? List.of() : List.of(role);
        return new LoginUser(userId, username, roles);
    }
}
