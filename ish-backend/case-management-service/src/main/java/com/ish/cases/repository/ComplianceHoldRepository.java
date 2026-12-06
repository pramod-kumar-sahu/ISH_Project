package com.ish.cases.repository;

import com.ish.cases.entity.ComplianceHold;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ComplianceHoldRepository extends JpaRepository<ComplianceHold, Long> {

    Optional<ComplianceHold> findByHoldUuid(String holdUuid);

    List<ComplianceHold> findAllByOrderByCreatedAtDesc();
}
