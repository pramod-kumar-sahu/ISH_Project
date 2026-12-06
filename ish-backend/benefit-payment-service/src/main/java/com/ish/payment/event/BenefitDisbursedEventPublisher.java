package com.ish.payment.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.common.events.BaseDomainEvent;
import com.ish.common.events.EventTopics;
import com.ish.payment.entity.OutboxEvent;
import com.ish.payment.entity.PaymentTransaction;
import com.ish.payment.repository.OutboxEventRepository;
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
public class BenefitDisbursedEventPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final boolean kafkaEnabled;

    public BenefitDisbursedEventPublisher(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            @Autowired(required = false) KafkaTemplate<String, String> kafkaTemplate,
            @Value("${ish.kafka.enabled:false}") boolean kafkaEnabled) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaEnabled = kafkaEnabled;
    }

    public void publishDisbursement(PaymentTransaction txn) {
        String correlationId = MDC.get("correlationId");
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        Map<String, Object> payload = Map.of(
                "transactionUuid", txn.getTransactionUuid(),
                "caseNumber", txn.getCaseNumber(),
                "citizenUsername", txn.getCitizenUsername(),
                "programType", txn.getProgramType().name(),
                "entryType", txn.getEntryType().name(),
                "amount", txn.getAmount(),
                "balanceAfter", txn.getBalanceAfter(),
                "billingPeriod", txn.getBillingPeriod()
        );

        BaseDomainEvent<Map<String, Object>> event = BaseDomainEvent.<Map<String, Object>>builder()
                .eventType("BENEFIT_DISBURSED")
                .aggregateType("PAYMENT")
                .aggregateId(txn.getCaseNumber())
                .sourceService("benefit-payment-service")
                .correlationId(correlationId)
                .payload(payload)
                .build();

        String serialized;
        try {
            serialized = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize BenefitDisbursed event", ex);
        }

        OutboxEvent outbox = outboxEventRepository.save(OutboxEvent.builder()
                .eventId(event.getEventId())
                .topic(EventTopics.BENEFIT_DISBURSED)
                .aggregateId(txn.getCaseNumber())
                .eventType("BENEFIT_DISBURSED")
                .payload(serialized)
                .published(false)
                .build());

        if (!kafkaEnabled || kafkaTemplate == null) {
            log.debug("Kafka disabled; BenefitDisbursed event {} persisted to outbox for {}",
                    event.getEventId(), txn.getCaseNumber());
            return;
        }

        kafkaTemplate.send(EventTopics.BENEFIT_DISBURSED, txn.getCaseNumber(), serialized)
                .whenComplete((res, ex) -> {
                    if (ex == null) {
                        outbox.setPublished(true);
                        outboxEventRepository.save(outbox);
                    } else {
                        log.warn("Failed dispatching BenefitDisbursed event {}: {}", event.getEventId(), ex.getMessage());
                    }
                });
    }
}
