package com.ish.eligibility.repository;

import com.ish.eligibility.entity.EligibilityDetermination;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EligibilityDeterminationRepository extends JpaRepository<EligibilityDetermination, Long> {

    List<EligibilityDetermination> findByApplicationNumberOrderByCreatedAtDesc(String applicationNumber);
}
