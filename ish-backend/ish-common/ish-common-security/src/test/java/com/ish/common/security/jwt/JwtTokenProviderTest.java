package com.ish.common.security.jwt;

import com.ish.common.security.revocation.InMemoryTokenRevocationStore;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtTokenProviderTest {

    private static final String TEST_SECRET =
            "TEST_ONLY_HS512_SIGNING_KEY_64_BYTES_LONG_FOR_UNIT_TESTS_0123456789";

    @Test
    void shouldGenerateAndValidateAccessAndRefreshTokens() {
        JwtProperties props = new JwtProperties();
        props.setSecret(TEST_SECRET);
        props.setAccessTokenExpirationSeconds(900);
        props.setRefreshTokenExpirationSeconds(604800);

        JwtTokenProvider provider = new JwtTokenProvider(props);
        String accessToken = provider.generateAccessToken(
                "uuid-1001", "worker.jane", "jane@ish.test",
                List.of("ROLE_CASEWORKER"), List.of("APP_READ", "TASK_WORK"));

        assertTrue(provider.isValidAccessToken(accessToken));
        JwtTokenClaims claims = provider.parseAndValidate(accessToken);
        assertEquals("uuid-1001", claims.getUserUuid());
        assertEquals("worker.jane", claims.getUsername());
        assertEquals("jane@ish.test", claims.getEmail());
        assertEquals(List.of("ROLE_CASEWORKER"), claims.getRoles());
        assertEquals(List.of("APP_READ", "TASK_WORK"), claims.getPermissions());
        assertEquals(JwtTokenProvider.TOKEN_TYPE_ACCESS, claims.getTokenType());
        assertNotNull(claims.getJti());

        String refreshToken = provider.generateRefreshToken("uuid-1001", "worker.jane");
        assertFalse(provider.isValidAccessToken(refreshToken));
        JwtTokenClaims refreshClaims = provider.parseAndValidate(refreshToken);
        assertEquals(JwtTokenProvider.TOKEN_TYPE_REFRESH, refreshClaims.getTokenType());
    }

    @Test
    void shouldRejectShortSigningSecretAndTamperedTokens() {
        JwtProperties shortProps = new JwtProperties();
        shortProps.setSecret("too-short");
        assertThrows(IllegalStateException.class, () -> new JwtTokenProvider(shortProps));

        JwtProperties validProps = new JwtProperties();
        validProps.setSecret(TEST_SECRET);
        JwtTokenProvider provider = new JwtTokenProvider(validProps);
        assertThrows(JwtException.class, () -> provider.parseAndValidate("invalid.jwt.token"));
    }

    @Test
    void shouldTrackRevokedTokenInMemoryStore() {
        InMemoryTokenRevocationStore store = new InMemoryTokenRevocationStore();
        assertFalse(store.isTokenRevoked("jti-123"));
        store.revokeToken("jti-123", Duration.ofMinutes(5));
        assertTrue(store.isTokenRevoked("jti-123"));
    }
}
