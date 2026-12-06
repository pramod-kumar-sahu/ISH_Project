package com.ish.cases.event;

import com.ish.cases.entity.OutboxEvent;
import com.ish.cases.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Relays unpublished outbox_events rows to Kafka so transient broker outages recover automatically.
 */
@Slf4j
@Component
@EnableScheduling
@ConditionalOnProperty(name = "ish.kafka.enabled", havingValue = "true")
@RequiredArgsConstructor
public class OutboxRelayScheduler {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelayString = "${ish.kafka.outbox-relay-ms:5000}")
    @Transactional
    public int relayPendingOutboxEvents() {
        List<OutboxEvent> pending = outboxEventRepository.findByPublishedFalseOrderByCreatedAtAsc();
        int delivered = 0;
        for (OutboxEvent row : pending) {
            try {
                kafkaTemplate.send(row.getTopic(), row.getAggregateId(), row.getPayload())
                        .get(5, TimeUnit.SECONDS);
                row.setPublished(true);
                outboxEventRepository.save(row);
                delivered++;
            } catch (Exception ex) {
                log.warn("Outbox relay deferred event {} on topic {}: {}",
                        row.getEventId(), row.getTopic(), ex.getMessage());
            }
        }
        return delivered;
    }
}
