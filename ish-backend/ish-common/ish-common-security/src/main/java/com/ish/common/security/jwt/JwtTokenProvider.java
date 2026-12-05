package com.ish.common.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Stateless HMAC-SHA512 JWT generator and validator shared across ISH services.
 */
public class JwtTokenProvider {

    public static final String TOKEN_TYPE_ACCESS = "ACCESS";
    public static final String TOKEN_TYPE_REFRESH = "REFRESH";
    private static final int MIN_HS512_SECRET_BYTES = 64;

    private final JwtProperties properties;
    private final SecretKey signingKey;

    public JwtTokenProvider(JwtProperties properties) {
        this.properties = properties;
        String secret = properties.getSecret();
        if (secret == null || secret.trim().getBytes(StandardCharsets.UTF_8).length < MIN_HS512_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT signing secret is missing or shorter than 64 bytes (512 bits). "
                            + "Configure ish.security.jwt.secret / ISH_JWT_SECRET.");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(String userUuid, String username, String email,
                                      List<String> roles, List<String> permissions) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(properties.getAccessTokenExpirationSeconds());

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(properties.getIssuer())
                .subject(userUuid)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .claim("username", username)
                .claim("email", email)
                .claim("roles", roles != null ? roles : Collections.emptyList())
                .claim("permissions", permissions != null ? permissions : Collections.emptyList())
                .claim("tokenType", TOKEN_TYPE_ACCESS)
                .signWith(signingKey, Jwts.SIG.HS512)
                .compact();
    }

    public String generateRefreshToken(String userUuid, String username) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(properties.getRefreshTokenExpirationSeconds());

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(properties.getIssuer())
                .subject(userUuid)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .claim("username", username)
                .claim("tokenType", TOKEN_TYPE_REFRESH)
                .signWith(signingKey, Jwts.SIG.HS512)
                .compact();
    }

    public JwtTokenClaims parseAndValidate(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return JwtTokenClaims.builder()
                .userUuid(claims.getSubject())
                .username(claims.get("username", String.class))
                .email(claims.get("email", String.class))
                .roles(extractStringList(claims.get("roles")))
                .permissions(extractStringList(claims.get("permissions")))
                .jti(claims.getId())
                .tokenType(claims.get("tokenType", String.class))
                .issuedAt(claims.getIssuedAt() != null ? claims.getIssuedAt().toInstant() : null)
                .expiresAt(claims.getExpiration() != null ? claims.getExpiration().toInstant() : null)
                .build();
    }

    public boolean isValidAccessToken(String token) {
        try {
            JwtTokenClaims claims = parseAndValidate(token);
            return TOKEN_TYPE_ACCESS.equals(claims.getTokenType());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    private List<String> extractStringList(Object rawClaim) {
        if (rawClaim instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return Collections.emptyList();
    }
}
