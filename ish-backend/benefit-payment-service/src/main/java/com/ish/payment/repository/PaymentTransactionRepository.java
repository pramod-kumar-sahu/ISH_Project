package com.ish.payment.repository;

import com.ish.payment.entity.PaymentTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    Optional<PaymentTransaction> findByIdempotencyKey(String idempotencyKey);

    List<PaymentTransaction> findByCaseNumberOrderByCreatedAtDesc(String caseNumber);

    Page<PaymentTransaction> findByCaseNumberOrderByCreatedAtDesc(String caseNumber, Pageable pageable);

    List<PaymentTransaction> findByCitizenUsernameOrderByCreatedAtDesc(String citizenUsername);

    Page<PaymentTransaction> findByCitizenUsernameOrderByCreatedAtDesc(String citizenUsername, Pageable pageable);
}
