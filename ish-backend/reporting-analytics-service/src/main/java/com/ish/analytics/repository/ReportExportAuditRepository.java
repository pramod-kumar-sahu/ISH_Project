package com.ish.analytics.repository;

import com.ish.analytics.entity.ReportExportAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportExportAuditRepository extends JpaRepository<ReportExportAudit, Long> {

    List<ReportExportAudit> findAllByOrderByCreatedAtDesc();
}
