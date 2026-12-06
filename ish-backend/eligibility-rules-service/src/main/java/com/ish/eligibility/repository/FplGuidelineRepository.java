package com.ish.eligibility.repository;

import com.ish.eligibility.entity.FplGuideline;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FplGuidelineRepository extends JpaRepository<FplGuideline, Long> {

    List<FplGuideline> findByEffectiveYearOrderByHouseholdSizeAsc(int effectiveYear);

    Optional<FplGuideline> findByEffectiveYearAndHouseholdSize(int effectiveYear, int householdSize);
}
