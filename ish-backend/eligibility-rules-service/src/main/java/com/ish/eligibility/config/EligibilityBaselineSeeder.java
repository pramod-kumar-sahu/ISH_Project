package com.ish.eligibility.config;

import com.ish.eligibility.entity.FplGuideline;
import com.ish.eligibility.entity.ProgramType;
import com.ish.eligibility.entity.RuleConfiguration;
import com.ish.eligibility.repository.FplGuidelineRepository;
import com.ish.eligibility.repository.RuleConfigurationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * Ensures baseline 2026 FPL guidelines and default program rules exist when running in
 * H2/test profile with Flyway disabled (matches V2__seed_2026_fpl_and_rules.sql).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EligibilityBaselineSeeder implements CommandLineRunner {

    private final FplGuidelineRepository fplGuidelineRepository;
    private final RuleConfigurationRepository ruleConfigurationRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (fplGuidelineRepository.count() == 0) {
            seedFpl2026();
            log.info("Seeded baseline 2026 FPL guidelines (8 household sizes)");
        }
        if (ruleConfigurationRepository.count() == 0) {
            seedBaselineRules();
            log.info("Seeded baseline MEDICAID, SNAP, and TANF policy rules");
        }
    }

    private void seedFpl2026() {
        BigDecimal[] annuals = {
                new BigDecimal("15650.00"), new BigDecimal("21150.00"), new BigDecimal("26650.00"), new BigDecimal("32150.00"),
                new BigDecimal("37650.00"), new BigDecimal("43150.00"), new BigDecimal("48650.00"), new BigDecimal("54150.00")
        };
        BigDecimal[] snapMax = {
                new BigDecimal("292.00"), new BigDecimal("536.00"), new BigDecimal("768.00"), new BigDecimal("975.00"),
                new BigDecimal("1158.00"), new BigDecimal("1390.00"), new BigDecimal("1536.00"), new BigDecimal("1756.00")
        };
        for (int i = 0; i < annuals.length; i++) {
            BigDecimal m100 = annuals[i].divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
            fplGuidelineRepository.save(FplGuideline.builder()
                    .effectiveYear(2026)
                    .householdSize(i + 1)
                    .annualFplAmount(annuals[i])
                    .monthlyFpl100(m100)
                    .monthlyFpl130(m100.multiply(new BigDecimal("1.30")).setScale(2, RoundingMode.HALF_UP))
                    .monthlyFpl138(m100.multiply(new BigDecimal("1.38")).setScale(2, RoundingMode.HALF_UP))
                    .monthlyFpl200(m100.multiply(new BigDecimal("2.00")).setScale(2, RoundingMode.HALF_UP))
                    .maxSnapAllotment(snapMax[i])
                    .build());
        }
    }

    private void seedBaselineRules() {
        LocalDate effective = LocalDate.of(2026, 1, 1);
        ruleConfigurationRepository.saveAll(List.of(
                RuleConfiguration.builder()
                        .ruleKey("MEDICAID_MAGI_FPL_THRESHOLD")
                        .programType(ProgramType.MEDICAID)
                        .versionNumber(1)
                        .effectiveFrom(effective)
                        .ruleExpressionJson("{\"fplPercentLimit\":138.0,\"assetTestExempt\":true,\"certificationMonths\":12}")
                        .description("ACA Adult & Family Medicaid MAGI income threshold at 138% Federal Poverty Level")
                        .active(true)
                        .createdByUserId("SYSTEM_SEED")
                        .build(),
                RuleConfiguration.builder()
                        .ruleKey("SNAP_GROSS_NET_LIMITS")
                        .programType(ProgramType.SNAP)
                        .versionNumber(1)
                        .effectiveFrom(effective)
                        .ruleExpressionJson("{\"grossFplPercentLimit\":130.0,\"netFplPercentLimit\":100.0,\"standardDeduction\":198.0,\"earnedIncomeDeductionRate\":0.20,\"assetLimit\":2750.0,\"elderlyDisabledAssetLimit\":4250.0,\"certificationMonths\":6}")
                        .description("SNAP Federal Food Assistance 130% gross / 100% net FPL test with 20% earned deduction and $2,750/$4,250 asset cap")
                        .active(true)
                        .createdByUserId("SYSTEM_SEED")
                        .build(),
                RuleConfiguration.builder()
                        .ruleKey("SNAP_MAX_ALLOTMENT_FORMULA")
                        .programType(ProgramType.SNAP)
                        .versionNumber(1)
                        .effectiveFrom(effective)
                        .ruleExpressionJson("{\"benefitReductionRate\":0.30,\"minimumAllotment\":23.0}")
                        .description("Thrifty Food Plan SNAP monthly benefit formula: MaxAllotment - (0.30 * NetIncome)")
                        .active(true)
                        .createdByUserId("SYSTEM_SEED")
                        .build(),
                RuleConfiguration.builder()
                        .ruleKey("TANF_FAMILY_NEED_STANDARD")
                        .programType(ProgramType.TANF)
                        .versionNumber(1)
                        .effectiveFrom(effective)
                        .ruleExpressionJson("{\"needStandardBase\":450.0,\"perDependentAddition\":175.0,\"assetLimit\":2000.0,\"requiresDependentChild\":true,\"paymentPercentage\":0.65,\"certificationMonths\":12}")
                        .description("Temporary Assistance for Needy Families cash grant standard requiring at least 1 dependent child")
                        .active(true)
                        .createdByUserId("SYSTEM_SEED")
                        .build()
        ));
    }
}
