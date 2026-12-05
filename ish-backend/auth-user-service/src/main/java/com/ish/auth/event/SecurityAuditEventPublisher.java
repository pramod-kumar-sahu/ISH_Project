package com.ish.auth.event;

import com.ish.auth.entity.AuditLog;
import com.ish.common.events.BaseDomainEvent;
import com.ish.common.events.EventTopics;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publishes security audit events to Apache Kafka when ish.kafka.enabled=true,
 * and logs cleanly when running standalone without a Kafka broker.
 */
@Slf4j
@Component
public class SecurityAuditEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final boolean kafkaEnabled;

    public SecurityAuditEventPublisher(
            @Autowired(required = false) KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${ish.kafka.enabled:false}") boolean kafkaEnabled) {
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaEnabled = kafkaEnabled;
    }

    public void publish(AuditLog auditLog) {
        SecurityAuditEventPayload payload = SecurityAuditEventPayload.builder()
                .actorId(auditLog.getActorId())
                .actorRole(auditLog.getActorRole())
                .actorIp(auditLog.getActorIp())
                .actionType(auditLog.getActionType())
                .resourceType(auditLog.getResourceType())
                .resourceId(auditLog.getResourceId())
                .occurredAt(auditLog.getTimestamp())
                .build();

        BaseDomainEvent<SecurityAuditEventPayload> event = BaseDomainEvent.<SecurityAuditEventPayload>builder()
                .eventType(auditLog.getActionType())
                .aggregateType(auditLog.getResourceType())
                .aggregateId(auditLog.getResourceId())
                .sourceService("auth-user-service")
                .correlationId(auditLog.getCorrelationId())
                .payload(payload)
                .build();

        if (!kafkaEnabled || kafkaTemplate == null) {
            log.debug("Kafka disabled; security audit event [{}] persisted locally (correlationId={})",
                    auditLog.getActionType(), auditLog.getCorrelationId());
            return;
        }

        kafkaTemplate.send(EventTopics.AUDIT_SECURITY, auditLog.getResourceId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.warn("Failed to publish security audit event {} to {}: {}",
                                event.getEventId(), EventTopics.AUDIT_SECURITY, ex.getMessage());
                    }
                });
    }
}
