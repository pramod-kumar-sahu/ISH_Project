package com.ish.auth.repository;

import com.ish.auth.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:actorId IS NULL OR :actorId = '' OR LOWER(a.actorId) LIKE LOWER(CONCAT('%', :actorId, '%')))
              AND (:actionType IS NULL OR :actionType = '' OR a.actionType = :actionType)
              AND (:correlationId IS NULL OR :correlationId = '' OR a.correlationId = :correlationId)
              AND (:fromTime IS NULL OR a.timestamp >= :fromTime)
              AND (:toTime IS NULL OR a.timestamp <= :toTime)
            """)
    Page<AuditLog> searchAuditLogs(
            @Param("actorId") String actorId,
            @Param("actionType") String actionType,
            @Param("correlationId") String correlationId,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime,
            Pageable pageable);
}
