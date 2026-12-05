package com.ish.common.security.jwt;

import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.List;

/**
 * Typed representation of verified claims extracted from an ISH JWT.
 */
@Value
@Builder
public class JwtTokenClaims {
    String userUuid;
    String username;
    String email;
    List<String> roles;
    List<String> permissions;
    String jti;
    String tokenType;
    Instant issuedAt;
    Instant expiresAt;
}
