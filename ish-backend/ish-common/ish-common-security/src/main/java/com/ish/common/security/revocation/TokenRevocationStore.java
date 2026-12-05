package com.ish.common.security.revocation;

import java.time.Duration;

/**
 * Abstraction for JWT ID (jti) revocation blocklist across Redis and local in-memory stores.
 */
public interface TokenRevocationStore {

    void revokeToken(String jti, Duration ttl);

    boolean isTokenRevoked(String jti);
}
