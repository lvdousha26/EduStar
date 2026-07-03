package com.cupk.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtTokenService {

    private final SecretKey secret;
    private final Duration expireMinutes;
    /** refresh token 过期时间：7天 */
    private static final Duration REFRESH_EXPIRE = Duration.ofDays(7);

    public JwtTokenService(@Value("${app.jwt.secret}") String secret,
                           @Value("${app.jwt.expire-minutes}") long expireMinutes) {
        this.secret = Keys.hmacShaKeyFor(sha256(secret));
        this.expireMinutes = Duration.ofMinutes(expireMinutes);
    }

    public String createToken(CurrentUserInfo currentUserInfo) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(currentUserInfo.getUserName())
                .claim("userId", currentUserInfo.getUserId())
                .claim("realName", currentUserInfo.getRealName())
                .claim("roleId", currentUserInfo.getRoleId())
                .claim("roleName", currentUserInfo.getRoleName())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expireMinutes)))
                .signWith(secret)
                .compact();
    }

    public String createRefreshToken(CurrentUserInfo currentUserInfo) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(currentUserInfo.getUserName())
                .claim("userId", currentUserInfo.getUserId())
                .claim("realName", currentUserInfo.getRealName())
                .claim("roleId", currentUserInfo.getRoleId())
                .claim("roleName", currentUserInfo.getRoleName())
                .claim("type", "refresh")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(REFRESH_EXPIRE)))
                .signWith(secret)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(secret)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public CurrentUserInfo toCurrentUserInfo(Claims claims) {
        Integer userId = ((Number) claims.get("userId")).intValue();
        String realName = (String) claims.get("realName");
        Integer roleId = claims.get("roleId") == null ? null : ((Number) claims.get("roleId")).intValue();
        String roleName = (String) claims.get("roleName");

        return new CurrentUserInfo(userId, claims.getSubject(), realName, roleId, roleName);
    }

    public CurrentUserInfo parseRefreshToken(String token) {
        Claims claims = parse(token);
        if (!"refresh".equals(claims.get("type"))) {
            throw new IllegalArgumentException("不是有效的刷新令牌");
        }
        return toCurrentUserInfo(claims);
    }

    private byte[] sha256(String secret) {
        try {
            // 配置中的 secret 长度可能不足 HS256 要求，先做 SHA-256 摘要得到稳定长度密钥
            return MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
