package com.ish.verification.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.common.events.BaseDomainEvent;
import com.ish.common.events.EventTopics;
import com.ish.verification.dto.response.VerificationReportResponse;
import com.ish.verification.entity.OutboxEvent;
import com.ish.verification.repository.OutboxEventRepository;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class VerificationCompletedEventPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final boolean kafkaEnabled;

    public VerificationCompletedEventPublisher(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            @Autowired(required = false) KafkaTemplate<String, String> kafkaTemplate,
            @Value("${ish.kafka.enabled:false}") boolean kafkaEnabled) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaEnabled = kafkaEnabled;
    }

    public void publishVerificationCompleted(VerificationReportResponse report) {
        String correlationId = MDC.get("correlationId");
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        Map<String, Object> payload = Map.of(
                "applicationNumber", report.getApplicationNumber(),
                "overallStatus", report.getOverallStatus(),
                "maxDiscrepancyScore", report.getMaxDiscrepancyScore(),
                "manualReviewRequired", report.isManualReviewRequired(),
                "checksCount", report.getChecks().size()
        );

        BaseDomainEvent<Map<String, Object>> event = BaseDomainEvent.<Map<String, Object>>builder()
                .eventType("VERIFICATION_COMPLETED")
                .aggregateType("VERIFICATION")
                .aggregateId(report.getApplicationNumber())
                .sourceService("verification-integration-service")
                .correlationId(correlationId)
                .payload(payload)
                .build();

        String serialized;
        try {
            serialized = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize VerificationCompleted event", ex);
        }

        OutboxEvent outbox = outboxEventRepository.save(OutboxEvent.builder()
                .eventId(event.getEventId())
                .topic(EventTopics.VERIF_COMPLETED)
                .aggregateId(report.getApplicationNumber())
                .eventType("VERIFICATION_COMPLETED")
                .payload(serialized)
                .published(false)
                .build());

        if (!kafkaEnabled || kafkaTemplate == null) {
            log.debug("Kafka disabled; VerificationCompleted event {} recorded in outbox_events for {}",
                    event.getEventId(), report.getApplicationNumber());
            return;
        }

        kafkaTemplate.send(EventTopics.VERIF_COMPLETED, report.getApplicationNumber(), serialized)
                .whenComplete((res, ex) -> {
                    if (ex == null) {
                        outbox.setPublished(true);
                        outboxEventRepository.save(outbox);
                    } else {
                        log.warn("Kafka send failed for verification {}: {}", report.getApplicationNumber(), ex.getMessage());
                    }
                });
    }
}
