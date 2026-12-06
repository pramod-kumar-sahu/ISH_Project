package com.ish.eligibility.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.common.events.BaseDomainEvent;
import com.ish.common.events.EventTopics;
import com.ish.eligibility.dto.response.EligibilityEvaluationResponse;
import com.ish.eligibility.entity.OutboxEvent;
import com.ish.eligibility.repository.OutboxEventRepository;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class EligibilityDeterminedEventPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final boolean kafkaEnabled;

    public EligibilityDeterminedEventPublisher(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            @Autowired(required = false) KafkaTemplate<String, String> kafkaTemplate,
            @Value("${ish.kafka.enabled:false}") boolean kafkaEnabled) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaEnabled = kafkaEnabled;
    }

    public void publishEligibilityDetermined(EligibilityEvaluationResponse response) {
        String correlationId = MDC.get("correlationId");
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        List<Map<String, Object>> summaries = response.getDeterminations().stream()
                .map(d -> Map.<String, Object>of(
                        "determinationUuid", d.getDeterminationUuid(),
                        "programType", d.getProgramType().name(),
                        "result", d.getDeterminationResult().name(),
                        "monthlyBenefit", d.getCalculatedMonthlyBenefit(),
                        "fplPercentageUsed", d.getFplPercentageUsed()
                ))
                .toList();

        Map<String, Object> payload = Map.of(
                "applicationNumber", response.getApplicationNumber(),
                "totalMonthlyBenefit", response.getTotalMonthlyBenefit(),
                "supervisorApprovalRequired", response.isSupervisorApprovalRequired(),
                "determinations", summaries
        );

        BaseDomainEvent<Map<String, Object>> event = BaseDomainEvent.<Map<String, Object>>builder()
                .eventType("ELIGIBILITY_DETERMINED")
                .aggregateType("ELIGIBILITY")
                .aggregateId(response.getApplicationNumber())
                .sourceService("eligibility-rules-service")
                .correlationId(correlationId)
                .payload(payload)
                .build();

        String serialized;
        try {
            serialized = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize EligibilityDetermined event", ex);
        }

        OutboxEvent outbox = outboxEventRepository.save(OutboxEvent.builder()
                .eventId(event.getEventId())
                .topic(EventTopics.RULES_DETERMINED)
                .aggregateId(response.getApplicationNumber())
                .eventType("ELIGIBILITY_DETERMINED")
                .payload(serialized)
                .published(false)
                .build());

        if (!kafkaEnabled || kafkaTemplate == null) {
            log.debug("Kafka disabled; EligibilityDetermined event {} saved in outbox_events for {}",
                    event.getEventId(), response.getApplicationNumber());
            return;
        }

        kafkaTemplate.send(EventTopics.RULES_DETERMINED, response.getApplicationNumber(), serialized)
                .whenComplete((res, ex) -> {
                    if (ex == null) {
                        outbox.setPublished(true);
                        outboxEventRepository.save(outbox);
                    } else {
                        log.warn("Failed dispatching EligibilityDetermined event {}: {}", event.getEventId(), ex.getMessage());
                    }
                });
    }
}
