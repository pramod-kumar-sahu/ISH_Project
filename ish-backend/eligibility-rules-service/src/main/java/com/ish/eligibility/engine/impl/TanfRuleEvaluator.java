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
public class TanfRuleEvaluator implements ProgramRuleEvaluator {

    private static final String RULE_KEY = "TANF_FAMILY_NEED_STANDARD";

    private final RulesCatalogService catalogService;

    @Override
    public ProgramType supportsProgram() {
        return ProgramType.TANF;
    }

    @Override
    public ProgramDeterminationResponse evaluate(EvaluateEligibilityRequest req,
                                                 FplGuidelineResponse fpl,
                                                 String actorUsername) {
        RuleConfigurationResponse rule = catalogService.getActiveRuleByKey(RULE_KEY);
        BigDecimal baseNeed = catalogService.readDecimalParam(rule.getRuleExpression(), "needStandardBase", new BigDecimal("450.00"));
        BigDecimal perDependent = catalogService.readDecimalParam(rule.getRuleExpression(), "perDependentAddition", new BigDecimal("175.00"));
        BigDecimal assetLimit = catalogService.readDecimalParam(rule.getRuleExpression(), "assetLimit", new BigDecimal("2000.00"));
        boolean requiresDependent = catalogService.readBooleanParam(rule.getRuleExpression(), "requiresDependentChild", true);
        BigDecimal paymentPct = catalogService.readDecimalParam(rule.getRuleExpression(), "paymentPercentage", new BigDecimal("0.65"));
        int certMonths = catalogService.readDecimalParam(rule.getRuleExpression(), "certificationMonths", BigDecimal.valueOf(12)).intValue();

        BigDecimal grossIncome = req.getGrossEarnedMonthlyIncome().add(req.getUnearnedMonthlyIncome()).setScale(2, RoundingMode.HALF_UP);
        // TANF applies a 50% earned-income disregard for work incentive
        BigDecimal countableEarned = req.getGrossEarnedMonthlyIncome().multiply(new BigDecimal("0.50")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal countableIncome = countableEarned.add(req.getUnearnedMonthlyIncome()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal needStandard = baseNeed.add(perDependent.multiply(BigDecimal.valueOf(req.getDependentChildrenCount())))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal actualFplPct = fpl.getMonthlyFpl100().signum() > 0
                ? grossIncome.multiply(BigDecimal.valueOf(100)).divide(fpl.getMonthlyFpl100(), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        List<RuleStepTrace> steps = new ArrayList<>();
        List<String> denialCodes = new ArrayList<>();

        boolean verificationOk = !req.isVerificationPending();
        steps.add(RuleStepTrace.builder()
                .stepCode("TANF_VERIF_GATE")
                .description("Identity & family composition verification check")
                .passed(verificationOk)
                .evaluatedValue(req.isVerificationPending() ? "PENDING" : "VERIFIED")
                .thresholdValue("VERIFIED")
                .build());
        if (!verificationOk) {
            denialCodes.add("PENDING_VERIFICATION");
        }

        boolean dependentOk = !requiresDependent || req.getDependentChildrenCount() >= 1;
        steps.add(RuleStepTrace.builder()
                .stepCode("TANF_DEPENDENT_CHILD")
                .description("Household includes at least one minor dependent child")
                .passed(dependentOk)
                .evaluatedValue(String.valueOf(req.getDependentChildrenCount()))
                .thresholdValue(requiresDependent ? ">= 1" : ">= 0")
                .build());
        if (!dependentOk) {
            denialCodes.add("NO_DEPENDENT_CHILD");
        }

        boolean assetsOk = req.getCountableAssets().compareTo(assetLimit) <= 0;
        steps.add(RuleStepTrace.builder()
                .stepCode("TANF_ASSET_LIMIT")
                .description("TANF countable family resource limit check")
                .passed(assetsOk)
                .evaluatedValue("$" + req.getCountableAssets())
                .thresholdValue("<= $" + assetLimit)
                .build());
        if (!assetsOk) {
            denialCodes.add("ASSET_LIMIT_EXCEEDED");
        }

        boolean incomeOk = countableIncome.compareTo(needStandard) < 0;
        steps.add(RuleStepTrace.builder()
                .stepCode("TANF_NEED_STANDARD_TEST")
                .description("Countable income (after 50% earned disregard) below family need standard")
                .passed(incomeOk)
                .evaluatedValue("$" + countableIncome)
                .thresholdValue("< $" + needStandard)
                .build());
        if (!incomeOk) {
            denialCodes.add("EXCEEDS_TANF_NEED_STANDARD");
        }

        DeterminationResult result;
        BigDecimal cashBenefit = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        LocalDate start = null;
        LocalDate end = null;

        if (!verificationOk) {
            result = DeterminationResult.PENDING_VERIFICATION;
        } else if (dependentOk && assetsOk && incomeOk) {
            cashBenefit = needStandard.subtract(countableIncome).multiply(paymentPct).setScale(2, RoundingMode.HALF_UP);
            result = cashBenefit.signum() > 0 ? DeterminationResult.ELIGIBLE : DeterminationResult.INELIGIBLE;
            if (result == DeterminationResult.ELIGIBLE) {
                start = LocalDate.now().withDayOfMonth(1);
                end = start.plusMonths(certMonths).minusDays(1);
            }
        } else {
            result = DeterminationResult.INELIGIBLE;
        }

        return ProgramDeterminationResponse.builder()
                .determinationUuid(UUID.randomUUID().toString())
                .applicationNumber(req.getApplicationNumber())
                .programType(ProgramType.TANF)
                .determinationResult(result)
                .householdSize(req.getHouseholdSize())
                .grossMonthlyIncome(grossIncome)
                .netMonthlyIncome(countableIncome)
                .countableAssets(req.getCountableAssets().setScale(2, RoundingMode.HALF_UP))
                .calculatedMonthlyBenefit(cashBenefit)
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
