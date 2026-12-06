package com.ish.document.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.common.events.BaseDomainEvent;
import com.ish.document.entity.CorrespondenceNotice;
import com.ish.document.entity.OutboxEvent;
import com.ish.document.repository.OutboxEventRepository;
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
public class CorrespondenceEventPublisher {

    public static final String TOPIC_CORRESPONDENCE_DISPATCHED = "ish.doc.correspondence.dispatched.v1";

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final boolean kafkaEnabled;

    public CorrespondenceEventPublisher(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            @Autowired(required = false) KafkaTemplate<String, String> kafkaTemplate,
            @Value("${ish.kafka.enabled:false}") boolean kafkaEnabled) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaEnabled = kafkaEnabled;
    }

    public void publishNoticeDispatched(CorrespondenceNotice notice) {
        String correlationId = MDC.get("correlationId");
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        Map<String, Object> payload = Map.of(
                "noticeUuid", notice.getNoticeUuid(),
                "citizenUsername", notice.getCitizenUsername(),
                "templateCode", notice.getTemplateCode().name(),
                "deliveryChannel", notice.getDeliveryChannel().name(),
                "caseNumber", notice.getCaseNumber() != null ? notice.getCaseNumber() : ""
        );

        BaseDomainEvent<Map<String, Object>> event = BaseDomainEvent.<Map<String, Object>>builder()
                .eventType("NOTICE_DISPATCHED")
                .aggregateType("NOTICE")
                .aggregateId(notice.getNoticeUuid())
                .sourceService("document-correspondence-service")
                .correlationId(correlationId)
                .payload(payload)
                .build();

        String serialized;
        try {
            serialized = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize NoticeDispatched event", ex);
        }

        OutboxEvent outbox = outboxEventRepository.save(OutboxEvent.builder()
                .eventId(event.getEventId())
                .topic(TOPIC_CORRESPONDENCE_DISPATCHED)
                .aggregateId(notice.getNoticeUuid())
                .eventType("NOTICE_DISPATCHED")
                .payload(serialized)
                .published(false)
                .build());

        if (!kafkaEnabled || kafkaTemplate == null) {
            log.debug("Kafka disabled; NoticeDispatched event {} saved in outbox_events", event.getEventId());
            return;
        }

        kafkaTemplate.send(TOPIC_CORRESPONDENCE_DISPATCHED, notice.getCitizenUsername(), serialized)
                .whenComplete((res, ex) -> {
                    if (ex == null) {
                        outbox.setPublished(true);
                        outboxEventRepository.save(outbox);
                    }
                });
    }
}
