package com.ish.intake.flyway;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:fw_intake_val;DB_CLOSE_DELAY=-1;MODE=MYSQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class FlywaySchemaValidationTest {

    static {
        System.setProperty("ish.encryption.secret", "TEST_ONLY_32_BYTE_AES256_KEY_001");
    }

    @Autowired
    private Flyway flyway;

    @Test
    void flywayMigrationsMatchJpaEntitiesAndValidateCleanly() {
        assertThat(flyway.info().applied()).isNotEmpty();
        flyway.validate();
    }
}
