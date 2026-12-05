package com.ish.gateway.config;

import com.ish.common.security.jwt.JwtProperties;
import com.ish.common.security.jwt.JwtTokenProvider;
import com.ish.common.security.revocation.InMemoryTokenRevocationStore;
import com.ish.common.security.revocation.RedisTokenRevocationStore;
import com.ish.common.security.revocation.TokenRevocationStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * Configures JWT verification and token revocation checking at the API Gateway perimeter.
 */
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class GatewaySecurityConfig {

    @Bean
    public JwtTokenProvider jwtTokenProvider(JwtProperties properties) {
        return new JwtTokenProvider(properties);
    }

    @Bean
    @ConditionalOnProperty(name = "ish.redis.enabled", havingValue = "true")
    public TokenRevocationStore redisTokenRevocationStore(StringRedisTemplate redisTemplate) {
        return new RedisTokenRevocationStore(redisTemplate);
    }

    @Bean
    @ConditionalOnMissingBean(TokenRevocationStore.class)
    public TokenRevocationStore inMemoryTokenRevocationStore() {
        return new InMemoryTokenRevocationStore();
    }
}
