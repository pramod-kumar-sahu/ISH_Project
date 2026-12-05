package com.ish.auth.service;

import com.ish.auth.dto.response.AuditLogResponse;
import com.ish.common.dto.pagination.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.time.Instant;

public interface AuditService {

    void recordEvent(String actorId, String actorRole, String actorIp,
                     String actionType, String resourceType, String resourceId,
                     Object previousState, Object newState);

    PagedResponse<AuditLogResponse> searchAuditLogs(
            String actorId, String actionType, String correlationId,
            Instant fromTime, Instant toTime, Pageable pageable);
}
