package com.ish.cases.repository;

import com.ish.cases.entity.Recertification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecertificationRepository extends JpaRepository<Recertification, Long> {

    Optional<Recertification> findByRecertUuid(String recertUuid);

    List<Recertification> findByCaseNumberOrderByCreatedAtDesc(String caseNumber);

    List<Recertification> findAllByOrderByCreatedAtDesc();
}
