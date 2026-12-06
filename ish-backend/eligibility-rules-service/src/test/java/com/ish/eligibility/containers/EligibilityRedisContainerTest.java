package com.ish.eligibility.containers;

import com.ish.eligibility.dto.request.UpdateRuleConfigurationRequest;
import com.ish.eligibility.service.RulesCatalogService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class EligibilityRedisContainerTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>(DockerImageName.parse("mysql:8.0.36"))
            .withDatabaseName("ish_eligibility_db")
            .withUsername("ish_migrator")
            .withPassword("TcEligPass!2026");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7.2-alpine"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("ish.redis.enabled", () -> "true");
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }

    @Autowired
    private Flyway flyway;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private RulesCatalogService rulesCatalogService;

    @Test
    void mysqlFlywayAndRedisCacheInvalidationShouldWorkEndToEnd() {
        assertThat(flyway.info().applied()).hasSize(2);
        assertThat(cacheManager).isInstanceOf(RedisCacheManager.class);

        var fpl = rulesCatalogService.getFplGuidelinesByYear(2026);
        assertThat(fpl).hasSize(8);

        var updated = rulesCatalogService.updateRuleConfiguration(
                "MEDICAID_MAGI_FPL_THRESHOLD",
                UpdateRuleConfigurationRequest.builder()
                        .ruleExpression(Map.of("fplPercentLimit", 142.0, "assetTestExempt", true, "certificationMonths", 12))
                        .description("Testcontainers Redis cache eviction validation")
                        .build(),
                "tc-admin");
        assertThat(updated.getVersionNumber()).isEqualTo(2);
        assertThat(rulesCatalogService.getActiveRuleByKey("MEDICAID_MAGI_FPL_THRESHOLD").getVersionNumber()).isEqualTo(2);
    }
}
