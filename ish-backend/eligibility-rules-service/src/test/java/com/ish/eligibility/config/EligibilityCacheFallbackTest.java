package com.ish.eligibility.config;

import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.data.redis.RedisConnectionFailureException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EligibilityCacheFallbackTest {

    @Test
    void cacheErrorHandlerShouldSwallowRedisFailureForGracefulDbFallback() {
        EligibilityCacheConfig config = new EligibilityCacheConfig();
        CacheErrorHandler handler = config.errorHandler();
        Cache cache = mock(Cache.class);
        when(cache.getName()).thenReturn(EligibilityCacheConfig.CACHE_ACTIVE_RULES);

        RedisConnectionFailureException ex = new RedisConnectionFailureException("Redis down");
        assertDoesNotThrow(() -> handler.handleCacheGetError(ex, cache, "MEDICAID_MAGI_FPL_THRESHOLD"));
        assertDoesNotThrow(() -> handler.handleCachePutError(ex, cache, "MEDICAID_MAGI_FPL_THRESHOLD", "val"));
        assertDoesNotThrow(() -> handler.handleCacheEvictError(ex, cache, "MEDICAID_MAGI_FPL_THRESHOLD"));
        assertDoesNotThrow(() -> handler.handleCacheClearError(ex, cache));
    }
}
