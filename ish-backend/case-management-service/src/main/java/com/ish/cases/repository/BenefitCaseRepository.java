package com.ish.cases.repository;

import com.ish.cases.entity.BenefitCase;
import com.ish.cases.entity.CaseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BenefitCaseRepository extends JpaRepository<BenefitCase, Long> {

    Optional<BenefitCase> findByCaseNumber(String caseNumber);

    Page<BenefitCase> findByCitizenUsernameOrderByCreatedAtDesc(String citizenUsername, Pageable pageable);

    Page<BenefitCase> findByCaseStatusOrderByCreatedAtDesc(CaseStatus status, Pageable pageable);

    Page<BenefitCase> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<BenefitCase> findByApplicationNumber(String applicationNumber);
}
