package com.ish.cases.repository;

import com.ish.cases.entity.ChangeReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChangeReportRepository extends JpaRepository<ChangeReport, Long> {

    Optional<ChangeReport> findByChangeUuid(String changeUuid);

    List<ChangeReport> findByCitizenUsernameOrderByCreatedAtDesc(String citizenUsername);

    List<ChangeReport> findByCaseNumberOrderByCreatedAtDesc(String caseNumber);

    List<ChangeReport> findAllByOrderByCreatedAtDesc();
}
