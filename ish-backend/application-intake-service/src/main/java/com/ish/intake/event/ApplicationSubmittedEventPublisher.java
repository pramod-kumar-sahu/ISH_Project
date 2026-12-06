package com.ish.intake.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.common.events.BaseDomainEvent;
import com.ish.common.events.EventTopics;
import com.ish.intake.dto.response.ApplicationResponse;
import com.ish.intake.entity.OutboxEvent;
import com.ish.intake.repository.OutboxEventRepository;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/**
 * Persists ApplicationSubmitted events to transactional outbox_events and dispatches to Kafka when enabled.
 */
@Slf4j
@Component
public class ApplicationSubmittedEventPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final boolean kafkaEnabled;

    public ApplicationSubmittedEventPublisher(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            @Autowired(required = false) KafkaTemplate<String, String> kafkaTemplate,
            @Value("${ish.kafka.enabled:false}") boolean kafkaEnabled) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaEnabled = kafkaEnabled;
    }

    public void publishApplicationSubmitted(ApplicationResponse snapshot) {
        String correlationId = MDC.get("correlationId");
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        Map<String, Object> payload = Map.of(
                "applicationNumber", snapshot.getApplicationNumber(),
                "citizenUserUuid", snapshot.getCitizenUserUuid(),
                "programsRequested", snapshot.getProgramsRequested(),
                "householdSize", snapshot.getHouseholdMembers().size(),
                "expedited", snapshot.isExpedited(),
                "totalStandardizedMonthlyIncome", snapshot.getTotalStandardizedMonthlyIncome(),
                "totalCountableAssets", snapshot.getTotalCountableAssets(),
                "submissionDate", snapshot.getSubmissionTimestamp().toString()
        );

        BaseDomainEvent<Map<String, Object>> event = BaseDomainEvent.<Map<String, Object>>builder()
                .eventType("APPLICATION_SUBMITTED")
                .aggregateType("APPLICATION")
                .aggregateId(snapshot.getApplicationNumber())
                .sourceService("application-intake-service")
                .correlationId(correlationId)
                .payload(payload)
                .build();

        String serialized;
        try {
            serialized = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize ApplicationSubmitted event", ex);
        }

        OutboxEvent outbox = outboxEventRepository.save(OutboxEvent.builder()
                .eventId(event.getEventId())
                .topic(EventTopics.APP_SUBMITTED)
                .aggregateId(snapshot.getApplicationNumber())
                .eventType("APPLICATION_SUBMITTED")
                .payload(serialized)
                .published(false)
                .build());

        if (!kafkaEnabled || kafkaTemplate == null) {
            log.debug("Kafka disabled; ApplicationSubmitted event {} recorded in outbox_events for {}",
                    event.getEventId(), snapshot.getApplicationNumber());
            return;
        }

        kafkaTemplate.send(EventTopics.APP_SUBMITTED, snapshot.getApplicationNumber(), serialized)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        outbox.setPublished(true);
                        outboxEventRepository.save(outbox);
                    } else {
                        log.warn("Kafka send failed for {}: {}", snapshot.getApplicationNumber(), ex.getMessage());
                    }
                });
    }
}
