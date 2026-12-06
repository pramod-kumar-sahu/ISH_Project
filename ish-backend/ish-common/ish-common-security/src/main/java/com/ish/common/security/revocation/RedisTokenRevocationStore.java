package com.ish.common.security.revocation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;

/**
 * Redis-backed JWT revocation store using TTL-bound keys: ish:auth:revoked:{jti}.
 * Falls back gracefully to a local in-memory revocation store during transient Redis outages
 * so logout and authenticated traffic continue safely without HTTP 500 failures.
 */
public class RedisTokenRevocationStore implements TokenRevocationStore {

    private static final Logger log = LoggerFactory.getLogger(RedisTokenRevocationStore.class);
    private static final String KEY_PREFIX = "ish:auth:revoked:";

    private final StringRedisTemplate redisTemplate;
    private final InMemoryTokenRevocationStore fallbackStore = new InMemoryTokenRevocationStore();

    public RedisTokenRevocationStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void revokeToken(String jti, Duration ttl) {
        if (jti == null || jti.isBlank()) {
            return;
        }
        Duration effectiveTtl = (ttl == null || ttl.isNegative() || ttl.isZero())
                ? Duration.ofMinutes(15)
                : ttl;
        try {
            redisTemplate.opsForValue().set(KEY_PREFIX + jti, "revoked", effectiveTtl);
        } catch (DataAccessException ex) {
            log.warn("Redis unavailable during token revocation for jti={}; recording in local fallback store: {}",
                    jti, ex.getMessage());
            fallbackStore.revokeToken(jti, effectiveTtl);
        }
    }

    @Override
    public boolean isTokenRevoked(String jti) {
        if (jti == null || jti.isBlank()) {
            return true;
        }
        if (fallbackStore.isTokenRevoked(jti)) {
            return true;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + jti));
        } catch (DataAccessException ex) {
            log.warn("Redis unavailable during token revocation lookup for jti={}; checking local fallback only: {}",
                    jti, ex.getMessage());
            return false;
        }
    }
}
