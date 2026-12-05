package com.ish.auth.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Payload published onto ish.audit.security.event.v1 for security events.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityAuditEventPayload {
    private String actorId;
    private String actorRole;
    private String actorIp;
    private String actionType;
    private String resourceType;
    private String resourceId;
    private Instant occurredAt;
}
