package com.ish.payment.repository;

import com.ish.payment.entity.OverpaymentClaim;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OverpaymentClaimRepository extends JpaRepository<OverpaymentClaim, Long> {

    Optional<OverpaymentClaim> findByClaimUuid(String claimUuid);

    List<OverpaymentClaim> findByCitizenUsernameOrderByCreatedAtDesc(String citizenUsername);

    List<OverpaymentClaim> findAllByOrderByCreatedAtDesc();
}
