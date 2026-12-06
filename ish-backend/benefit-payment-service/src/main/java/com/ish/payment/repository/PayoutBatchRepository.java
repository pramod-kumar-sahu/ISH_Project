package com.ish.payment.repository;

import com.ish.payment.entity.PayoutBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PayoutBatchRepository extends JpaRepository<PayoutBatch, Long> {

    List<PayoutBatch> findAllByOrderByCreatedAtDesc();
}
