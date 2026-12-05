package com.ish.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {
    private Long id;
    private String correlationId;
    private String actorId;
    private String actorRole;
    private String actorIp;
    private String actionType;
    private String resourceType;
    private String resourceId;
    private String previousState;
    private String newState;
    private Instant timestamp;
}
