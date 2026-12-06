package com.ish.cases.repository;

import com.ish.cases.entity.QaAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QaAuditRepository extends JpaRepository<QaAudit, Long> {

    List<QaAudit> findAllByOrderByCreatedAtDesc();
}
