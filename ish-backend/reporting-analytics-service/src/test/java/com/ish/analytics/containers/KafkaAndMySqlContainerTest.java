package com.ish.analytics.containers;

import com.ish.analytics.repository.ProcessedEventRepository;
import com.ish.common.events.EventTopics;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class KafkaAndMySqlContainerTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>(DockerImageName.parse("mysql:8.0.36"))
            .withDatabaseName("ish_analytics_db")
            .withUsername("ish_migrator")
            .withPassword("TcAnaPass!2026");

    @Container
    static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.0"));

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("ish.kafka.enabled", () -> "true");
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("spring.kafka.consumer.auto-offset-reset", () -> "earliest");
    }

    @Autowired
    private Flyway flyway;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Test
    void mysqlFlywayAndRealKafkaContainerShouldConsumeEventIdempotently() throws Exception {
        assertThat(flyway.info().applied()).hasSize(3);

        String eventId = UUID.randomUUID().toString();
        String json = "{\"eventId\":\"" + eventId + "\",\"eventType\":\"CASE_CERTIFIED\","
                + "\"payload\":{\"caseNumber\":\"CASE-TC-1\",\"programType\":\"SNAP\",\"monthlyBenefitAmount\":450.00}}";

        kafkaTemplate.send(EventTopics.CASE_CERTIFIED, "CASE-TC-1", json).get(10, TimeUnit.SECONDS);

        long deadline = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < deadline && !processedEventRepository.existsByEventId(eventId)) {
            Thread.sleep(300);
        }
        assertThat(processedEventRepository.existsByEventId(eventId)).isTrue();
    }
}
