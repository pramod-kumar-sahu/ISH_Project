package com.ish.eligibility.engine.impl;

import com.ish.eligibility.dto.request.EvaluateEligibilityRequest;
import com.ish.eligibility.dto.response.FplGuidelineResponse;
import com.ish.eligibility.dto.response.ProgramDeterminationResponse;
import com.ish.eligibility.dto.response.RuleConfigurationResponse;
import com.ish.eligibility.dto.response.RuleStepTrace;
import com.ish.eligibility.engine.ProgramRuleEvaluator;
import com.ish.eligibility.entity.DeterminationResult;
import com.ish.eligibility.entity.ProgramType;
import com.ish.eligibility.service.RulesCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class MedicaidRuleEvaluator implements ProgramRuleEvaluator {

    private static final String RULE_KEY = "MEDICAID_MAGI_FPL_THRESHOLD";

    private final RulesCatalogService catalogService;

    @Override
    public ProgramType supportsProgram() {
        return ProgramType.MEDICAID;
    }

    @Override
    public ProgramDeterminationResponse evaluate(EvaluateEligibilityRequest req,
                                                 FplGuidelineResponse fpl,
                                                 String actorUsername) {
        RuleConfigurationResponse rule = catalogService.getActiveRuleByKey(RULE_KEY);
        BigDecimal fplLimitPct = catalogService.readDecimalParam(rule.getRuleExpression(), "fplPercentLimit", new BigDecimal("138.0"));
        boolean assetExempt = catalogService.readBooleanParam(rule.getRuleExpression(), "assetTestExempt", true);
        int certMonths = catalogService.readDecimalParam(rule.getRuleExpression(), "certificationMonths", BigDecimal.valueOf(12)).intValue();

        BigDecimal grossIncome = req.getGrossEarnedMonthlyIncome().add(req.getUnearnedMonthlyIncome()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal maxAllowedIncome = fpl.getMonthlyFpl100()
                .multiply(fplLimitPct)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal actualFplPct = fpl.getMonthlyFpl100().signum() > 0
                ? grossIncome.multiply(BigDecimal.valueOf(100)).divide(fpl.getMonthlyFpl100(), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        List<RuleStepTrace> steps = new ArrayList<>();
        List<String> denialCodes = new ArrayList<>();

        boolean verificationOk = !req.isVerificationPending();
        steps.add(RuleStepTrace.builder()
                .stepCode("MEDICAID_VERIF_GATE")
                .description("Identity & MAGI income verification status check")
                .passed(verificationOk)
                .evaluatedValue(req.isVerificationPending() ? "PENDING" : "VERIFIED")
                .thresholdValue("VERIFIED")
                .build());
        if (!verificationOk) {
            denialCodes.add("PENDING_VERIFICATION");
        }

        steps.add(RuleStepTrace.builder()
                .stepCode("MEDICAID_ASSET_EXEMPT")
                .description("ACA MAGI Medicaid asset test exemption")
                .passed(assetExempt || req.getCountableAssets().compareTo(new BigDecimal("2000.00")) <= 0)
                .evaluatedValue("$" + req.getCountableAssets())
                .thresholdValue(assetExempt ? "EXEMPT" : "$2000.00")
                .build());

        boolean incomePasses = grossIncome.compareTo(maxAllowedIncome) <= 0;
        steps.add(RuleStepTrace.builder()
                .stepCode("MEDICAID_MAGI_INCOME_TEST")
                .description("Monthly MAGI income vs " + fplLimitPct + "% FPL limit")
                .passed(incomePasses)
                .evaluatedValue("$" + grossIncome + " (" + actualFplPct + "% FPL)")
                .thresholdValue("<= $" + maxAllowedIncome + " (" + fplLimitPct + "% FPL)")
                .build());
        if (!incomePasses) {
            denialCodes.add("EXCEEDS_MAGI_FPL_LIMIT");
        }

        DeterminationResult result;
        LocalDate start = null;
        LocalDate end = null;
        if (!verificationOk) {
            result = DeterminationResult.PENDING_VERIFICATION;
        } else if (incomePasses) {
            result = DeterminationResult.ELIGIBLE;
            start = LocalDate.now().withDayOfMonth(1);
            end = start.plusMonths(certMonths).minusDays(1);
        } else {
            result = DeterminationResult.INELIGIBLE;
        }

        return ProgramDeterminationResponse.builder()
                .determinationUuid(UUID.randomUUID().toString())
                .applicationNumber(req.getApplicationNumber())
                .programType(ProgramType.MEDICAID)
                .determinationResult(result)
                .householdSize(req.getHouseholdSize())
                .grossMonthlyIncome(grossIncome)
                .netMonthlyIncome(grossIncome)
                .countableAssets(req.getCountableAssets().setScale(2, RoundingMode.HALF_UP))
                .calculatedMonthlyBenefit(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .benefitStartDate(start)
                .benefitEndDate(end)
                .fplPercentageUsed(actualFplPct)
                .ruleVersionApplied(rule.getVersionNumber())
                .ruleExecutionLog(steps)
                .denialReasonCodes(denialCodes)
                .determinedBy(actorUsername)
                .createdAt(Instant.now())
                .build();
    }
}
