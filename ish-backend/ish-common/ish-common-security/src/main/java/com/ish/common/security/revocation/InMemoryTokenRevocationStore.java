package com.ish.common.security.revocation;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory JWT revocation store for local/test execution when Redis is disabled.
 */
public class InMemoryTokenRevocationStore implements TokenRevocationStore {

    private final Map<String, Instant> revokedTokens = new ConcurrentHashMap<>();

    @Override
    public void revokeToken(String jti, Duration ttl) {
        if (jti == null || jti.isBlank()) {
            return;
        }
        Duration effectiveTtl = (ttl == null || ttl.isNegative() || ttl.isZero())
                ? Duration.ofMinutes(15)
                : ttl;
        revokedTokens.put(jti, Instant.now().plus(effectiveTtl));
    }

    @Override
    public boolean isTokenRevoked(String jti) {
        if (jti == null || jti.isBlank()) {
            return true;
        }
        Instant expiry = revokedTokens.get(jti);
        if (expiry == null) {
            return false;
        }
        if (Instant.now().isAfter(expiry)) {
            revokedTokens.remove(jti);
            return false;
        }
        return true;
    }
}
