package com.ish.cases.event;

import com.ish.cases.dto.request.OpenCaseRequest;
import com.ish.cases.entity.OutboxEvent;
import com.ish.cases.entity.ProgramType;
import com.ish.cases.repository.OutboxEventRepository;
import com.ish.cases.service.CaseService;
import com.ish.common.events.EventTopics;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext
@EmbeddedKafka(partitions = 1, topics = {EventTopics.CASE_CERTIFIED, EventTopics.CHANGE_REPORTED})
@TestPropertySource(properties = {
        "ish.kafka.enabled=true",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "ish.kafka.outbox-relay-ms=60000"
})
class KafkaOutboxRelayIntegrationTest {

    @Autowired
    private CaseService caseService;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private OutboxRelayScheduler outboxRelayScheduler;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafka;

    @Test
    void shouldPublishOutboxEventsToRealBrokerAndRecoverUnpublishedRows() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("cw.kafka", null, List.of(new SimpleGrantedAuthority("ROLE_CASEWORKER"))));

        try {
            var created = caseService.openCase(OpenCaseRequest.builder()
                    .applicationNumber("APP-KAFKA-1001")
                    .citizenUsername("cit.kafka")
                    .primaryApplicantName("Kafka Citizen")
                    .programType(ProgramType.SNAP)
                    .monthlyBenefitAmount(new BigDecimal("490.00"))
                    .certificationMonths(6)
                    .build());

            // Simulate a missed/deferred event left in outbox_events during transient broker downtime
            String recoveredEventId = UUID.randomUUID().toString();
            outboxEventRepository.save(OutboxEvent.builder()
                    .eventId(recoveredEventId)
                    .topic(EventTopics.CASE_CERTIFIED)
                    .aggregateId(created.getCaseNumber())
                    .eventType("CASE_CERTIFIED")
                    .payload("{\"eventId\":\"" + recoveredEventId + "\",\"eventType\":\"CASE_CERTIFIED\",\"payload\":{\"caseNumber\":\""
                            + created.getCaseNumber() + "\",\"programType\":\"SNAP\"}}")
                    .published(false)
                    .build());

            int relayed = outboxRelayScheduler.relayPendingOutboxEvents();
            assertThat(relayed).isGreaterThanOrEqualTo(1);
            assertThat(outboxEventRepository.findByPublishedFalseOrderByCreatedAtAsc()).isEmpty();

            Map<String, Object> props = KafkaTestUtils.consumerProps("test-case-outbox-verifier", "true", embeddedKafka);
            props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
            try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(
                    props, new StringDeserializer(), new StringDeserializer()).createConsumer()) {
                consumer.subscribe(Collections.singletonList(EventTopics.CASE_CERTIFIED));
                ConsumerRecords<String, String> records = KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(10));
                assertThat(records.count()).isGreaterThanOrEqualTo(1);
                assertThat(records.records(EventTopics.CASE_CERTIFIED))
                        .anyMatch(r -> r.value().contains(created.getCaseNumber()));
            }
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
