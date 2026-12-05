package com.ish.common.security.jwt;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized JWT configuration bound from environment/profile properties.
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "ish.security.jwt")
public class JwtProperties {

    private String secret;
    private long accessTokenExpirationSeconds = 900L;
    private long refreshTokenExpirationSeconds = 604800L;
    private String issuer = "ish-auth-service";
}
