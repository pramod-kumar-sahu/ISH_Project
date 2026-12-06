package com.ish.cases.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.cases.entity.BenefitCase;
import com.ish.cases.entity.OutboxEvent;
import com.ish.cases.repository.OutboxEventRepository;
import com.ish.common.events.BaseDomainEvent;
import com.ish.common.events.EventTopics;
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
public class CaseCertifiedEventPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final boolean kafkaEnabled;

    public CaseCertifiedEventPublisher(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            @Autowired(required = false) KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${ish.kafka.enabled:false}") boolean kafkaEnabled) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaEnabled = kafkaEnabled;
    }

    public void publishCaseCertified(BenefitCase benefitCase) {
        String correlationId = MDC.get("correlationId");
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        Map<String, Object> payload = Map.of(
                "caseNumber", benefitCase.getCaseNumber(),
                "applicationNumber", benefitCase.getApplicationNumber(),
                "citizenUsername", benefitCase.getCitizenUsername(),
                "programType", benefitCase.getProgramType().name(),
                "monthlyBenefitAmount", benefitCase.getMonthlyBenefitAmount(),
                "certifiedBy", benefitCase.getCertifiedBy() != null ? benefitCase.getCertifiedBy() : "",
                "approvedBySupervisor", benefitCase.getApprovedBySupervisor() != null ? benefitCase.getApprovedBySupervisor() : ""
        );

        BaseDomainEvent<Map<String, Object>> event = BaseDomainEvent.<Map<String, Object>>builder()
                .eventType("CASE_CERTIFIED")
                .aggregateType("CASE")
                .aggregateId(benefitCase.getCaseNumber())
                .sourceService("case-management-service")
                .correlationId(correlationId)
                .payload(payload)
                .build();

        String serialized;
        try {
            serialized = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize CaseCertified event", ex);
        }

        OutboxEvent outbox = outboxEventRepository.save(OutboxEvent.builder()
                .eventId(event.getEventId())
                .topic(EventTopics.CASE_CERTIFIED)
                .aggregateId(benefitCase.getCaseNumber())
                .eventType("CASE_CERTIFIED")
                .payload(serialized)
                .published(false)
                .build());

        if (!kafkaEnabled || kafkaTemplate == null) {
            log.debug("Kafka disabled; CaseCertified event {} recorded in outbox_events for {}",
                    event.getEventId(), benefitCase.getCaseNumber());
            return;
        }

        kafkaTemplate.send(EventTopics.CASE_CERTIFIED, benefitCase.getCaseNumber(), event)
                .whenComplete((res, ex) -> {
                    if (ex == null) {
                        outbox.setPublished(true);
                        outboxEventRepository.save(outbox);
                    } else {
                        log.warn("Failed dispatching CaseCertified event {}: {}", event.getEventId(), ex.getMessage());
                    }
                });
    }
}
