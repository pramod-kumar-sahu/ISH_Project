package com.ish.analytics.config;

import com.ish.analytics.entity.DailyProgramMetric;
import com.ish.analytics.repository.DailyProgramMetricRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Seeds baseline 2026 executive KPI snapshots when running under H2 test profile (matches V2 migration).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnalyticsBaselineSeeder implements CommandLineRunner {

    private final DailyProgramMetricRepository metricRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (metricRepository.count() == 0) {
            LocalDate baseDate = LocalDate.of(2026, 12, 1);
            metricRepository.saveAll(List.of(
                    DailyProgramMetric.builder()
                            .metricDate(baseDate)
                            .programType("MEDICAID")
                            .applicationsSubmitted(140)
                            .applicationsApproved(112)
                            .applicationsDenied(28)
                            .avgProcessingDays(new BigDecimal("6.40"))
                            .totalBenefitDisbursed(BigDecimal.ZERO)
                            .expeditedSlaCompliancePct(new BigDecimal("98.50"))
                            .build(),
                    DailyProgramMetric.builder()
                            .metricDate(baseDate)
                            .programType("SNAP")
                            .applicationsSubmitted(210)
                            .applicationsApproved(178)
                            .applicationsDenied(32)
                            .avgProcessingDays(new BigDecimal("4.20"))
                            .totalBenefitDisbursed(new BigDecimal("94600.00"))
                            .expeditedSlaCompliancePct(new BigDecimal("97.20"))
                            .build(),
                    DailyProgramMetric.builder()
                            .metricDate(baseDate)
                            .programType("TANF")
                            .applicationsSubmitted(65)
                            .applicationsApproved(42)
                            .applicationsDenied(23)
                            .avgProcessingDays(new BigDecimal("8.90"))
                            .totalBenefitDisbursed(new BigDecimal("21450.00"))
                            .expeditedSlaCompliancePct(new BigDecimal("95.40"))
                            .build()
            ));
            log.info("Seeded baseline KPI metrics across MEDICAID, SNAP, and TANF");
        }
    }
}
