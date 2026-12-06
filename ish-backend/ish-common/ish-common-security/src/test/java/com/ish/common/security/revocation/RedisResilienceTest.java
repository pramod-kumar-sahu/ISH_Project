package com.ish.common.security.revocation;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class RedisResilienceTest {

    @Test
    void shouldRevokeAndValidateViaRedisAndRecoverFromTransientConnectionFailure() {
        StringRedisTemplate template = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOps = mock(ValueOperations.class);
        when(template.opsForValue()).thenReturn(valueOps);

        RedisTokenRevocationStore store = new RedisTokenRevocationStore(template);

        // 1. Normal Redis write and read
        store.revokeToken("jti-healthy", Duration.ofMinutes(10));
        verify(valueOps).set("ish:auth:revoked:jti-healthy", "revoked", Duration.ofMinutes(10));

        when(template.hasKey("ish:auth:revoked:jti-healthy")).thenReturn(Boolean.TRUE);
        assertTrue(store.isTokenRevoked("jti-healthy"));

        // 2. Transient Redis outage on revoke -> recorded in local fallback and still reported as revoked
        doThrow(new RedisConnectionFailureException("Connection refused"))
                .when(valueOps).set(eq("ish:auth:revoked:jti-outage"), anyString(), any());
        when(template.hasKey("ish:auth:revoked:jti-outage"))
                .thenThrow(new RedisConnectionFailureException("Connection refused"));

        assertDoesNotThrow(() -> store.revokeToken("jti-outage", Duration.ofMinutes(5)));
        assertTrue(store.isTokenRevoked("jti-outage"));

        // 3. Redis outage on read for un-revoked token degrades safely without throwing
        when(template.hasKey("ish:auth:revoked:jti-active"))
                .thenThrow(new RedisConnectionFailureException("Connection refused"));
        assertFalse(store.isTokenRevoked("jti-active"));

        // 4. Redis recovers -> queries resume cleanly
        doReturn(Boolean.TRUE).when(template).hasKey("ish:auth:revoked:jti-active");
        assertTrue(store.isTokenRevoked("jti-active"));
    }
}
