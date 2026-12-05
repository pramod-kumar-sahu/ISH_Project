package com.ish.common.security.revocation;

import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;

/**
 * Redis-backed JWT revocation store using TTL-bound keys: ish:auth:revoked:{jti}.
 */
public class RedisTokenRevocationStore implements TokenRevocationStore {

    private static final String KEY_PREFIX = "ish:auth:revoked:";
    private final StringRedisTemplate redisTemplate;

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
        redisTemplate.opsForValue().set(KEY_PREFIX + jti, "revoked", effectiveTtl);
    }

    @Override
    public boolean isTokenRevoked(String jti) {
        if (jti == null || jti.isBlank()) {
            return true;
        }
        return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + jti));
    }
}
