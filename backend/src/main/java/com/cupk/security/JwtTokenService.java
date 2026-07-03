package com.cupk.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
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

    private static final String TOKEN_TYPE_ACCESS = "access";
    private static final String TOKEN_TYPE_REFRESH = "refresh";
    private static final String CLAIM_TOKEN_TYPE = "type";

    private final SecretKey secret;
    private final Duration accessExpire;
    private final Duration refreshExpire;

    public JwtTokenService(@Value("${app.jwt.secret}") String secret,
                           @Value("${app.jwt.expire-minutes}") long expireMinutes,
                           @Value("${app.jwt.refresh-expire-days:7}") long refreshExpireDays) {
        this.secret = Keys.hmacShaKeyFor(sha256(secret));
        this.accessExpire = Duration.ofMinutes(expireMinutes);
        this.refreshExpire = Duration.ofDays(refreshExpireDays);
    }

    public String createAccessToken(CurrentUserInfo currentUserInfo) {
        return buildToken(currentUserInfo, accessExpire, TOKEN_TYPE_ACCESS);
    }

    public String createRefreshToken(CurrentUserInfo currentUserInfo) {
        return buildToken(currentUserInfo, refreshExpire, TOKEN_TYPE_REFRESH);
    }

    public long getAccessTokenExpiresInSeconds() {
        return accessExpire.toSeconds();
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(secret)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public CurrentUserInfo parseAccessToken(String token) {
        Claims claims = parse(token);
        assertTokenType(claims, TOKEN_TYPE_ACCESS);
        return toCurrentUserInfo(claims);
    }

    public CurrentUserInfo parseRefreshToken(String token) {
        Claims claims = parse(token);
        assertTokenType(claims, TOKEN_TYPE_REFRESH);
        return toCurrentUserInfo(claims);
    }

    public CurrentUserInfo toCurrentUserInfo(Claims claims) {
        Number userIdNum = (Number) claims.get("userId");
        if (userIdNum == null) {
            throw new JwtException("令牌缺少用户标识");
        }
        Integer userId = userIdNum.intValue();
        String realName = (String) claims.get("realName");
        Integer roleId = claims.get("roleId") == null ? null : ((Number) claims.get("roleId")).intValue();
        String roleName = (String) claims.get("roleName");

        return new CurrentUserInfo(userId, claims.getSubject(), realName, roleId, roleName);
    }

    private String buildToken(CurrentUserInfo currentUserInfo, Duration expire, String tokenType) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(currentUserInfo.getUserName())
                .claim("userId", currentUserInfo.getUserId())
                .claim("realName", currentUserInfo.getRealName())
                .claim("roleId", currentUserInfo.getRoleId())
                .claim("roleName", currentUserInfo.getRoleName())
                .claim(CLAIM_TOKEN_TYPE, tokenType)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expire)))
                .signWith(secret)
                .compact();
    }

    private void assertTokenType(Claims claims, String expectedType) {
        String tokenType = (String) claims.get(CLAIM_TOKEN_TYPE);
        if (tokenType == null) {
            // 兼容旧版未携带 type 的 access token
            if (TOKEN_TYPE_ACCESS.equals(expectedType)) {
                return;
            }
        }
        if (!expectedType.equals(tokenType)) {
            throw new JwtException("令牌类型不匹配");
        }
    }

    private byte[] sha256(String secret) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
