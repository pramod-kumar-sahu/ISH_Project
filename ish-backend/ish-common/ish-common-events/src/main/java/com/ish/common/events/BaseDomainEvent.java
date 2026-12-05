package com.ish.common.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Standard Domain Event Envelope for all Kafka topics.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BaseDomainEvent<T> {

    @Builder.Default
    private String eventId = UUID.randomUUID().toString();
    private String eventType;
    private String aggregateType;
    private String aggregateId;
    private String sourceService;
    private String correlationId;

    @Builder.Default
    private String schemaVersion = "1.0";

    @Builder.Default
    private Instant timestamp = Instant.now();

    private T payload;
}
