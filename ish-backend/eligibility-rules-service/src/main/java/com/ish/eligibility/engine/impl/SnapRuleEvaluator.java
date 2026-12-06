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
public class SnapRuleEvaluator implements ProgramRuleEvaluator {

    private static final String LIMITS_RULE_KEY = "SNAP_GROSS_NET_LIMITS";
    private static final String ALLOTMENT_RULE_KEY = "SNAP_MAX_ALLOTMENT_FORMULA";

    private final RulesCatalogService catalogService;

    @Override
    public ProgramType supportsProgram() {
        return ProgramType.SNAP;
    }

    @Override
    public ProgramDeterminationResponse evaluate(EvaluateEligibilityRequest req,
                                                 FplGuidelineResponse fpl,
                                                 String actorUsername) {
        RuleConfigurationResponse limitsRule = catalogService.getActiveRuleByKey(LIMITS_RULE_KEY);
        RuleConfigurationResponse formulaRule = catalogService.getActiveRuleByKey(ALLOTMENT_RULE_KEY);

        BigDecimal grossLimitPct = catalogService.readDecimalParam(limitsRule.getRuleExpression(), "grossFplPercentLimit", new BigDecimal("130.0"));
        BigDecimal netLimitPct = catalogService.readDecimalParam(limitsRule.getRuleExpression(), "netFplPercentLimit", new BigDecimal("100.0"));
        BigDecimal stdDeduction = catalogService.readDecimalParam(limitsRule.getRuleExpression(), "standardDeduction", new BigDecimal("198.00"));
        BigDecimal earnedDedRate = catalogService.readDecimalParam(limitsRule.getRuleExpression(), "earnedIncomeDeductionRate", new BigDecimal("0.20"));
        BigDecimal stdAssetLimit = catalogService.readDecimalParam(limitsRule.getRuleExpression(), "assetLimit", new BigDecimal("2750.00"));
        BigDecimal edAssetLimit = catalogService.readDecimalParam(limitsRule.getRuleExpression(), "elderlyDisabledAssetLimit", new BigDecimal("4250.00"));
        int certMonths = catalogService.readDecimalParam(limitsRule.getRuleExpression(), "certificationMonths", BigDecimal.valueOf(6)).intValue();

        BigDecimal reductionRate = catalogService.readDecimalParam(formulaRule.getRuleExpression(), "benefitReductionRate", new BigDecimal("0.30"));
        BigDecimal minAllotment = catalogService.readDecimalParam(formulaRule.getRuleExpression(), "minimumAllotment", new BigDecimal("23.00"));

        BigDecimal grossIncome = req.getGrossEarnedMonthlyIncome().add(req.getUnearnedMonthlyIncome()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal earnedDeduction = req.getGrossEarnedMonthlyIncome().multiply(earnedDedRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal incomeAfterStdAndEarned = grossIncome.subtract(earnedDeduction).subtract(stdDeduction).max(BigDecimal.ZERO);

        // Excess shelter deduction: shelter costs exceeding 50% of preliminary net income
        BigDecimal halfNet = incomeAfterStdAndEarned.multiply(new BigDecimal("0.50")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal shelterDeduction = req.getMonthlyShelterExpense().subtract(halfNet).max(BigDecimal.ZERO);
        BigDecimal netIncome = incomeAfterStdAndEarned.subtract(shelterDeduction).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        BigDecimal grossThreshold = fpl.getMonthlyFpl100().multiply(grossLimitPct).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal netThreshold = fpl.getMonthlyFpl100().multiply(netLimitPct).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal applicableAssetLimit = req.isElderlyOrDisabledPresent() ? edAssetLimit : stdAssetLimit;
        BigDecimal actualFplPct = fpl.getMonthlyFpl100().signum() > 0
                ? grossIncome.multiply(BigDecimal.valueOf(100)).divide(fpl.getMonthlyFpl100(), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        List<RuleStepTrace> steps = new ArrayList<>();
        List<String> denialCodes = new ArrayList<>();

        boolean verificationOk = !req.isVerificationPending();
        steps.add(RuleStepTrace.builder()
                .stepCode("SNAP_VERIF_GATE")
                .description("Identity & wage verification completion check")
                .passed(verificationOk)
                .evaluatedValue(req.isVerificationPending() ? "PENDING" : "VERIFIED")
                .thresholdValue("VERIFIED")
                .build());
        if (!verificationOk) {
            denialCodes.add("PENDING_VERIFICATION");
        }

        boolean assetsPass = req.getCountableAssets().compareTo(applicableAssetLimit) <= 0;
        steps.add(RuleStepTrace.builder()
                .stepCode("SNAP_ASSET_LIMIT")
                .description(req.isElderlyOrDisabledPresent() ? "Elderly/Disabled resource cap check" : "Standard SNAP countable resource limit")
                .passed(assetsPass)
                .evaluatedValue("$" + req.getCountableAssets())
                .thresholdValue("<= $" + applicableAssetLimit)
                .build());
        if (!assetsPass) {
            denialCodes.add("ASSET_LIMIT_EXCEEDED");
        }

        boolean grossPasses = grossIncome.compareTo(grossThreshold) <= 0;
        steps.add(RuleStepTrace.builder()
                .stepCode("SNAP_GROSS_INCOME_TEST")
                .description("Gross monthly income <= " + grossLimitPct + "% FPL")
                .passed(grossPasses)
                .evaluatedValue("$" + grossIncome + " (" + actualFplPct + "% FPL)")
                .thresholdValue("<= $" + grossThreshold)
                .build());
        if (!grossPasses) {
            denialCodes.add("GROSS_INCOME_EXCEEDED");
        }

        boolean netPasses = netIncome.compareTo(netThreshold) <= 0;
        steps.add(RuleStepTrace.builder()
                .stepCode("SNAP_NET_INCOME_TEST")
                .description("Net income after 20% earned, $" + stdDeduction + " standard & shelter deductions <= " + netLimitPct + "% FPL")
                .passed(netPasses)
                .evaluatedValue("$" + netIncome)
                .thresholdValue("<= $" + netThreshold)
                .build());
        if (!netPasses) {
            denialCodes.add("NET_INCOME_EXCEEDED");
        }

        DeterminationResult result;
        BigDecimal monthlyBenefit = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        LocalDate start = null;
        LocalDate end = null;

        if (!verificationOk) {
            result = DeterminationResult.PENDING_VERIFICATION;
        } else if (assetsPass && grossPasses && netPasses) {
            BigDecimal reduction = netIncome.multiply(reductionRate).setScale(2, RoundingMode.HALF_UP);
            monthlyBenefit = fpl.getMaxSnapAllotment().subtract(reduction).max(BigDecimal.ZERO);
            if (req.getHouseholdSize() <= 2 && monthlyBenefit.compareTo(minAllotment) < 0) {
                monthlyBenefit = minAllotment;
            }
            result = monthlyBenefit.signum() > 0 ? DeterminationResult.ELIGIBLE : DeterminationResult.INELIGIBLE;
            if (result == DeterminationResult.ELIGIBLE) {
                start = LocalDate.now().withDayOfMonth(1);
                end = start.plusMonths(certMonths).minusDays(1);
            } else {
                denialCodes.add("CALCULATED_BENEFIT_ZERO");
            }
        } else {
            result = DeterminationResult.INELIGIBLE;
        }

        return ProgramDeterminationResponse.builder()
                .determinationUuid(UUID.randomUUID().toString())
                .applicationNumber(req.getApplicationNumber())
                .programType(ProgramType.SNAP)
                .determinationResult(result)
                .householdSize(req.getHouseholdSize())
                .grossMonthlyIncome(grossIncome)
                .netMonthlyIncome(netIncome)
                .countableAssets(req.getCountableAssets().setScale(2, RoundingMode.HALF_UP))
                .calculatedMonthlyBenefit(monthlyBenefit.setScale(2, RoundingMode.HALF_UP))
                .benefitStartDate(start)
                .benefitEndDate(end)
                .fplPercentageUsed(actualFplPct)
                .ruleVersionApplied(limitsRule.getVersionNumber())
                .ruleExecutionLog(steps)
                .denialReasonCodes(denialCodes)
                .determinedBy(actorUsername)
                .createdAt(Instant.now())
                .build();
    }
}
