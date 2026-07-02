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
import java.util.List;

@Service
public class JwtTokenService {

    private final SecretKey secret;
    private final Duration expireMinutes;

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
                .claim("roleId", currentUserInfo.getRoleIds())
                .claim("roleNames", currentUserInfo.getRoleNames())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expireMinutes)))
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
        Long userId = ((Number) claims.get("userId")).longValue();
        String realName = (String) claims.get("realName");

        @SuppressWarnings("unchecked")
        List<Long> roleIds = claims.get("roles", List.class);

        @SuppressWarnings("unchecked")
        List<String> roleNames = claims.get("roleNames", List.class);

        return new CurrentUserInfo(userId, claims.getSubject(), realName, roleIds, roleNames);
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
