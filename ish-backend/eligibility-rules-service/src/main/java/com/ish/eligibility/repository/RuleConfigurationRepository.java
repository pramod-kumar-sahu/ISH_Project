package com.ish.eligibility.repository;

import com.ish.eligibility.entity.ProgramType;
import com.ish.eligibility.entity.RuleConfiguration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RuleConfigurationRepository extends JpaRepository<RuleConfiguration, Long> {

    List<RuleConfiguration> findByActiveTrueOrderByProgramTypeAscRuleKeyAsc();

    List<RuleConfiguration> findByProgramTypeAndActiveTrueOrderByRuleKeyAsc(ProgramType programType);

    Optional<RuleConfiguration> findFirstByRuleKeyAndActiveTrueOrderByVersionNumberDesc(String ruleKey);

    Optional<RuleConfiguration> findTopByRuleKeyOrderByVersionNumberDesc(String ruleKey);
}
