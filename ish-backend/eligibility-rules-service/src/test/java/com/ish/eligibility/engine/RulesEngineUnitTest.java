package com.ish.eligibility.engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.eligibility.dto.request.EvaluateEligibilityRequest;
import com.ish.eligibility.dto.response.FplGuidelineResponse;
import com.ish.eligibility.dto.response.ProgramDeterminationResponse;
import com.ish.eligibility.dto.response.RuleConfigurationResponse;
import com.ish.eligibility.engine.impl.MedicaidRuleEvaluator;
import com.ish.eligibility.engine.impl.SnapRuleEvaluator;
import com.ish.eligibility.engine.impl.TanfRuleEvaluator;
import com.ish.eligibility.entity.DeterminationResult;
import com.ish.eligibility.entity.ProgramType;
import com.ish.eligibility.service.RulesCatalogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RulesEngineUnitTest {

    @Mock
    private RulesCatalogService catalogService;

    private FplGuidelineResponse household3Fpl;

    @BeforeEach
    void setUp() {
        household3Fpl = FplGuidelineResponse.builder()
                .effectiveYear(2026)
                .householdSize(3)
                .annualFplAmount(new BigDecimal("26650.00"))
                .monthlyFpl100(new BigDecimal("2220.83"))
                .monthlyFpl130(new BigDecimal("2887.08"))
                .monthlyFpl138(new BigDecimal("3064.75"))
                .monthlyFpl200(new BigDecimal("4441.67"))
                .maxSnapAllotment(new BigDecimal("768.00"))
                .build();

        lenient().when(catalogService.readDecimalParam(org.mockito.ArgumentMatchers.anyMap(), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any()))
                .thenAnswer(inv -> {
                    Map<String, Object> m = inv.getArgument(0);
                    String key = inv.getArgument(1);
                    BigDecimal def = inv.getArgument(2);
                    Object v = m.get(key);
                    return v instanceof Number n ? BigDecimal.valueOf(n.doubleValue()) : def;
                });
        lenient().when(catalogService.readBooleanParam(org.mockito.ArgumentMatchers.anyMap(), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyBoolean()))
                .thenAnswer(inv -> {
                    Map<String, Object> m = inv.getArgument(0);
                    String key = inv.getArgument(1);
                    boolean def = inv.getArgument(2);
                    Object v = m.get(key);
                    return v instanceof Boolean b ? b : def;
                });
    }

    @Test
    void medicaidEvaluator_shouldApproveUnder138FplAndDenyAbove() {
        when(catalogService.getActiveRuleByKey("MEDICAID_MAGI_FPL_THRESHOLD")).thenReturn(
                RuleConfigurationResponse.builder()
                        .ruleKey("MEDICAID_MAGI_FPL_THRESHOLD")
                        .versionNumber(1)
                        .ruleExpression(Map.of("fplPercentLimit", 138.0, "assetTestExempt", true, "certificationMonths", 12))
                        .build()
        );
        MedicaidRuleEvaluator evaluator = new MedicaidRuleEvaluator(catalogService);

        ProgramDeterminationResponse eligible = evaluator.evaluate(
                EvaluateEligibilityRequest.builder()
                        .applicationNumber("ISH-2026-10001")
                        .programs(List.of(ProgramType.MEDICAID))
                        .householdSize(3)
                        .grossEarnedMonthlyIncome(new BigDecimal("2500.00"))
                        .build(),
                household3Fpl, "cw1");
        assertThat(eligible.getDeterminationResult()).isEqualTo(DeterminationResult.ELIGIBLE);
        assertThat(eligible.getRuleExecutionLog()).hasSize(3);

        ProgramDeterminationResponse denied = evaluator.evaluate(
                EvaluateEligibilityRequest.builder()
                        .applicationNumber("ISH-2026-10002")
                        .programs(List.of(ProgramType.MEDICAID))
                        .householdSize(3)
                        .grossEarnedMonthlyIncome(new BigDecimal("3500.00"))
                        .build(),
                household3Fpl, "cw1");
        assertThat(denied.getDeterminationResult()).isEqualTo(DeterminationResult.INELIGIBLE);
        assertThat(denied.getDenialReasonCodes()).contains("EXCEEDS_MAGI_FPL_LIMIT");
    }

    @Test
    void snapEvaluator_shouldComputeThriftyFoodPlanAllotmentAndEnforceAssetLimit() {
        when(catalogService.getActiveRuleByKey("SNAP_GROSS_NET_LIMITS")).thenReturn(
                RuleConfigurationResponse.builder()
                        .ruleKey("SNAP_GROSS_NET_LIMITS")
                        .versionNumber(1)
                        .ruleExpression(Map.of(
                                "grossFplPercentLimit", 130.0,
                                "netFplPercentLimit", 100.0,
                                "standardDeduction", 198.0,
                                "earnedIncomeDeductionRate", 0.20,
                                "assetLimit", 2750.0,
                                "elderlyDisabledAssetLimit", 4250.0,
                                "certificationMonths", 6))
                        .build()
        );
        when(catalogService.getActiveRuleByKey("SNAP_MAX_ALLOTMENT_FORMULA")).thenReturn(
                RuleConfigurationResponse.builder()
                        .ruleKey("SNAP_MAX_ALLOTMENT_FORMULA")
                        .versionNumber(1)
                        .ruleExpression(Map.of("benefitReductionRate", 0.30, "minimumAllotment", 23.0))
                        .build()
        );
        SnapRuleEvaluator evaluator = new SnapRuleEvaluator(catalogService);

        ProgramDeterminationResponse eligible = evaluator.evaluate(
                EvaluateEligibilityRequest.builder()
                        .applicationNumber("ISH-2026-20001")
                        .programs(List.of(ProgramType.SNAP))
                        .householdSize(3)
                        .grossEarnedMonthlyIncome(new BigDecimal("1000.00"))
                        .unearnedMonthlyIncome(BigDecimal.ZERO)
                        .monthlyShelterExpense(new BigDecimal("800.00"))
                        .countableAssets(new BigDecimal("500.00"))
                        .build(),
                household3Fpl, "cw1");
        assertThat(eligible.getDeterminationResult()).isEqualTo(DeterminationResult.ELIGIBLE);
        assertThat(eligible.getCalculatedMonthlyBenefit()).isPositive();
        assertThat(eligible.getCalculatedMonthlyBenefit()).isLessThanOrEqualTo(new BigDecimal("768.00"));

        ProgramDeterminationResponse assetDenied = evaluator.evaluate(
                EvaluateEligibilityRequest.builder()
                        .applicationNumber("ISH-2026-20002")
                        .programs(List.of(ProgramType.SNAP))
                        .householdSize(3)
                        .grossEarnedMonthlyIncome(new BigDecimal("500.00"))
                        .countableAssets(new BigDecimal("3500.00"))
                        .elderlyOrDisabledPresent(false)
                        .build(),
                household3Fpl, "cw1");
        assertThat(assetDenied.getDeterminationResult()).isEqualTo(DeterminationResult.INELIGIBLE);
        assertThat(assetDenied.getDenialReasonCodes()).contains("ASSET_LIMIT_EXCEEDED");
    }

    @Test
    void tanfEvaluator_shouldRequireDependentChildAndComputeNeedStandardGrant() {
        when(catalogService.getActiveRuleByKey("TANF_FAMILY_NEED_STANDARD")).thenReturn(
                RuleConfigurationResponse.builder()
                        .ruleKey("TANF_FAMILY_NEED_STANDARD")
                        .versionNumber(1)
                        .ruleExpression(Map.of(
                                "needStandardBase", 450.0,
                                "perDependentAddition", 175.0,
                                "assetLimit", 2000.0,
                                "requiresDependentChild", true,
                                "paymentPercentage", 0.65,
                                "certificationMonths", 12))
                        .build()
        );
        TanfRuleEvaluator evaluator = new TanfRuleEvaluator(catalogService);

        ProgramDeterminationResponse eligible = evaluator.evaluate(
                EvaluateEligibilityRequest.builder()
                        .applicationNumber("ISH-2026-30001")
                        .programs(List.of(ProgramType.TANF))
                        .householdSize(3)
                        .dependentChildrenCount(2)
                        .grossEarnedMonthlyIncome(new BigDecimal("400.00"))
                        .countableAssets(new BigDecimal("300.00"))
                        .build(),
                household3Fpl, "cw1");
        assertThat(eligible.getDeterminationResult()).isEqualTo(DeterminationResult.ELIGIBLE);
        // Need standard = 450 + 2*175 = 800; countable income = 200 -> (800 - 200)*0.65 = 390.00
        assertThat(eligible.getCalculatedMonthlyBenefit()).isEqualByComparingTo("390.00");

        ProgramDeterminationResponse noChildDenied = evaluator.evaluate(
                EvaluateEligibilityRequest.builder()
                        .applicationNumber("ISH-2026-30002")
                        .programs(List.of(ProgramType.TANF))
                        .householdSize(1)
                        .dependentChildrenCount(0)
                        .grossEarnedMonthlyIncome(BigDecimal.ZERO)
                        .build(),
                household3Fpl, "cw1");
        assertThat(noChildDenied.getDeterminationResult()).isEqualTo(DeterminationResult.INELIGIBLE);
        assertThat(noChildDenied.getDenialReasonCodes()).contains("NO_DEPENDENT_CHILD");
    }
}
