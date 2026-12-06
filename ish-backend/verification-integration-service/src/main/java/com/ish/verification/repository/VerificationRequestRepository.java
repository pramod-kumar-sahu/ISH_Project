package com.ish.verification.repository;

import com.ish.verification.entity.VerificationRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VerificationRequestRepository extends JpaRepository<VerificationRequest, Long> {

    List<VerificationRequest> findByApplicationNumberOrderByRequestTimestampDesc(String applicationNumber);

    Optional<VerificationRequest> findByRequestUuid(String requestUuid);

    boolean existsByApplicationNumber(String applicationNumber);
}
