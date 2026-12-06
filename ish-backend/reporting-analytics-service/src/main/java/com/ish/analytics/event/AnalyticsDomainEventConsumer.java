package com.ish.analytics.event;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.analytics.entity.DailyProgramMetric;
import com.ish.analytics.entity.ProcessedEvent;
import com.ish.analytics.repository.DailyProgramMetricRepository;
import com.ish.analytics.repository.ProcessedEventRepository;
import com.ish.common.events.EventTopics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Idempotent Kafka consumer projecting cross-service ISH domain events
 * into real-time analytical rollups in ish_analytics_db.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnalyticsDomainEventConsumer {

    public static final String CONSUMER_GROUP = "analytics-projection-group";

    private final ProcessedEventRepository processedEventRepository;
    private final DailyProgramMetricRepository metricRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = {
                    EventTopics.APP_SUBMITTED,
                    EventTopics.VERIF_COMPLETED,
                    EventTopics.RULES_DETERMINED,
                    EventTopics.CASE_CERTIFIED,
                    EventTopics.BENEFIT_DISBURSED,
                    EventTopics.CHANGE_REPORTED
            },
            groupId = CONSUMER_GROUP,
            autoStartup = "${ish.kafka.enabled:false}"
    )
    @Transactional
    public void onDomainEvent(String rawJson, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {
        try {
            JsonNode root = objectMapper.readTree(rawJson);
            String eventId = root.hasNonNull("eventId")
                    ? root.get("eventId").asText()
                    : UUID.nameUUIDFromBytes(rawJson.getBytes()).toString();

            if (processedEventRepository.existsByEventId(eventId)) {
                log.debug("Skipping duplicate Kafka event {} on topic {}", eventId, topic);
                return;
            }

            JsonNode payload = root.path("payload");
            String program = payload.hasNonNull("programType")
                    ? payload.get("programType").asText().toUpperCase()
                    : "SNAP";
            LocalDate today = LocalDate.now();

            DailyProgramMetric metric = metricRepository.findByMetricDateAndProgramType(today, program)
                    .orElseGet(() -> DailyProgramMetric.builder()
                            .metricDate(today)
                            .programType(program)
                            .build());

            if (EventTopics.CASE_CERTIFIED.equals(topic)) {
                metric.setApplicationsApproved(metric.getApplicationsApproved() + 1);
            } else if (EventTopics.BENEFIT_DISBURSED.equals(topic) && payload.hasNonNull("amount")) {
                BigDecimal amount = new BigDecimal(payload.get("amount").asText());
                metric.setTotalBenefitDisbursed(metric.getTotalBenefitDisbursed().add(amount));
            } else if (EventTopics.APP_SUBMITTED.equals(topic)) {
                metric.setApplicationsSubmitted(metric.getApplicationsSubmitted() + 1);
            }

            metricRepository.save(metric);
            processedEventRepository.save(ProcessedEvent.builder()
                    .eventId(eventId)
                    .topic(topic)
                    .consumerGroup(CONSUMER_GROUP)
                    .build());

            log.info("Projected Kafka event {} from topic {} into daily_program_metrics ({})", eventId, topic, program);
        } catch (Exception ex) {
            log.error("Failed processing domain event from topic {}: {}", topic, ex.getMessage(), ex);
            throw new IllegalStateException("Kafka consumer error on topic " + topic, ex);
        }
    }
}
