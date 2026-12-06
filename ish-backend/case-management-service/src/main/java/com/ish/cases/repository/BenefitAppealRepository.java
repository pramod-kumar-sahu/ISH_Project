package com.ish.cases.repository;

import com.ish.cases.entity.BenefitAppeal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BenefitAppealRepository extends JpaRepository<BenefitAppeal, Long> {

    Optional<BenefitAppeal> findByAppealUuid(String appealUuid);

    List<BenefitAppeal> findByCitizenUsernameOrderByCreatedAtDesc(String citizenUsername);

    List<BenefitAppeal> findAllByOrderByCreatedAtDesc();
}
