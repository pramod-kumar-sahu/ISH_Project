package com.ish.analytics.event;

import com.ish.analytics.repository.DailyProgramMetricRepository;
import com.ish.analytics.repository.ProcessedEventRepository;
import com.ish.common.events.EventTopics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext
@EmbeddedKafka(partitions = 1, topics = {
        EventTopics.APP_SUBMITTED,
        EventTopics.VERIF_COMPLETED,
        EventTopics.RULES_DETERMINED,
        EventTopics.CASE_CERTIFIED,
        EventTopics.BENEFIT_DISBURSED,
        EventTopics.CHANGE_REPORTED
})
@TestPropertySource(properties = {
        "ish.kafka.enabled=true",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.kafka.consumer.auto-offset-reset=earliest"
})
class KafkaConsumerIntegrationTest {

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Autowired
    private DailyProgramMetricRepository metricRepository;

    @Test
    void shouldConsumeDomainEventsFromRealBrokerAndDeduplicateRedeliveriesIdempotently() throws Exception {
        String certEventId = UUID.randomUUID().toString();
        String certJson = "{\"eventId\":\"" + certEventId + "\",\"eventType\":\"CASE_CERTIFIED\","
                + "\"payload\":{\"caseNumber\":\"CASE-EMB-1\",\"programType\":\"TANF\",\"monthlyBenefitAmount\":350.00}}";

        String payEventId = UUID.randomUUID().toString();
        String payJson = "{\"eventId\":\"" + payEventId + "\",\"eventType\":\"BENEFIT_DISBURSED\","
                + "\"payload\":{\"caseNumber\":\"CASE-EMB-1\",\"programType\":\"TANF\",\"amount\":350.00}}";

        // Send certification twice with SAME eventId (simulate at-least-once broker redelivery)
        kafkaTemplate.send(EventTopics.CASE_CERTIFIED, "CASE-EMB-1", certJson).get(5, TimeUnit.SECONDS);
        kafkaTemplate.send(EventTopics.CASE_CERTIFIED, "CASE-EMB-1", certJson).get(5, TimeUnit.SECONDS);
        kafkaTemplate.send(EventTopics.BENEFIT_DISBURSED, "CASE-EMB-1", payJson).get(5, TimeUnit.SECONDS);

        long deadline = System.currentTimeMillis() + 12_000;
        while (System.currentTimeMillis() < deadline) {
            if (processedEventRepository.existsByEventId(certEventId)
                    && processedEventRepository.existsByEventId(payEventId)) {
                break;
            }
            Thread.sleep(250);
        }

        assertThat(processedEventRepository.existsByEventId(certEventId)).isTrue();
        assertThat(processedEventRepository.existsByEventId(payEventId)).isTrue();

        var tanfToday = metricRepository.findByMetricDateAndProgramType(LocalDate.now(), "TANF").orElseThrow();
        // Duplicate certEventId MUST increment approved count only once!
        assertThat(tanfToday.getApplicationsApproved()).isEqualTo(1);
        assertThat(tanfToday.getTotalBenefitDisbursed()).isEqualByComparingTo("350.00");
    }
}
