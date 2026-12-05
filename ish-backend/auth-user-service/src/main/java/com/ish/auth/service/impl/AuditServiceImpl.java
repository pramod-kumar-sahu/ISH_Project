package com.ish.auth.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.auth.dto.response.AuditLogResponse;
import com.ish.auth.entity.AuditLog;
import com.ish.auth.event.SecurityAuditEventPublisher;
import com.ish.auth.mapper.UserMapper;
import com.ish.auth.repository.AuditLogRepository;
import com.ish.auth.service.AuditService;
import com.ish.common.dto.pagination.PagedResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;
    private final SecurityAuditEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordEvent(String actorId, String actorRole, String actorIp,
                            String actionType, String resourceType, String resourceId,
                            Object previousState, Object newState) {
        String correlationId = MDC.get("correlationId");
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        AuditLog entry = AuditLog.builder()
                .correlationId(correlationId)
                .actorId(safeValue(actorId, "ANONYMOUS", 100))
                .actorRole(safeValue(actorRole, "NONE", 50))
                .actorIp(safeValue(actorIp, "0.0.0.0", 45))
                .actionType(safeValue(actionType, "UNKNOWN", 100))
                .resourceType(safeValue(resourceType, "UNKNOWN", 100))
                .resourceId(safeValue(resourceId, "UNKNOWN", 100))
                .previousState(toJson(previousState))
                .newState(toJson(newState))
                .timestamp(Instant.now())
                .build();

        AuditLog saved = auditLogRepository.save(entry);
        eventPublisher.publish(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<AuditLogResponse> searchAuditLogs(
            String actorId, String actionType, String correlationId,
            Instant fromTime, Instant toTime, Pageable pageable) {

        Page<AuditLog> page = auditLogRepository.searchAuditLogs(
                actorId, actionType, correlationId, fromTime, toTime, pageable);

        return PagedResponse.<AuditLogResponse>builder()
                .content(page.getContent().stream().map(UserMapper::toAuditLogResponse).toList())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .first(page.isFirst())
                .build();
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String str) {
            return str;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize audit state payload: {}", ex.getMessage());
            return null;
        }
    }

    private String safeValue(String raw, String fallback, int maxLen) {
        String candidate = (raw == null || raw.isBlank()) ? fallback : raw.trim();
        return candidate.length() > maxLen ? candidate.substring(0, maxLen) : candidate;
    }
}
