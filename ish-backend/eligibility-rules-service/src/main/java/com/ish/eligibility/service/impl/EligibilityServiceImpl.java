package com.ish.eligibility.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.ish.common.security.util.SecurityContextHelper;
import com.ish.eligibility.dto.request.EvaluateEligibilityRequest;
import com.ish.eligibility.dto.response.EligibilityEvaluationResponse;
import com.ish.eligibility.dto.response.FplGuidelineResponse;
import com.ish.eligibility.dto.response.ProgramDeterminationResponse;
import com.ish.eligibility.dto.response.RuleStepTrace;
import com.ish.eligibility.engine.ProgramRuleEvaluator;
import com.ish.eligibility.entity.EligibilityDetermination;
import com.ish.eligibility.entity.ProgramType;
import com.ish.eligibility.event.EligibilityDeterminedEventPublisher;
import com.ish.eligibility.repository.EligibilityDeterminationRepository;
import com.ish.eligibility.service.EligibilityService;
import com.ish.eligibility.service.RulesCatalogService;
import com.ish.eligibility.util.JsonColumnHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class EligibilityServiceImpl implements EligibilityService {

    private final Map<ProgramType, ProgramRuleEvaluator> evaluatorMap;
    private final RulesCatalogService rulesCatalogService;
    private final EligibilityDeterminationRepository determinationRepository;
    private final EligibilityDeterminedEventPublisher eventPublisher;
    private final JsonColumnHelper jsonHelper;
    private final BigDecimal supervisorApprovalThreshold;

    public EligibilityServiceImpl(
            List<ProgramRuleEvaluator> evaluators,
            RulesCatalogService rulesCatalogService,
            EligibilityDeterminationRepository determinationRepository,
            EligibilityDeterminedEventPublisher eventPublisher,
            JsonColumnHelper jsonHelper,
            @Value("${ish.eligibility.supervisor-approval-threshold:1000.00}") BigDecimal supervisorApprovalThreshold) {
        this.evaluatorMap = evaluators.stream()
                .collect(Collectors.toMap(ProgramRuleEvaluator::supportsProgram, Function.identity()));
        this.rulesCatalogService = rulesCatalogService;
        this.determinationRepository = determinationRepository;
        this.eventPublisher = eventPublisher;
        this.jsonHelper = jsonHelper;
        this.supervisorApprovalThreshold = supervisorApprovalThreshold;
    }

    @Override
    @Transactional
    public EligibilityEvaluationResponse evaluateOfficial(EvaluateEligibilityRequest request) {
        String actor = resolveActor();
        EligibilityEvaluationResponse evaluated = runRules(request, actor, false);

        for (ProgramDeterminationResponse item : evaluated.getDeterminations()) {
            EligibilityDetermination entity = EligibilityDetermination.builder()
                    .determinationUuid(item.getDeterminationUuid())
                    .applicationNumber(item.getApplicationNumber())
                    .programType(item.getProgramType())
                    .householdSize(item.getHouseholdSize())
                    .grossMonthlyIncome(item.getGrossMonthlyIncome())
                    .netMonthlyIncome(item.getNetMonthlyIncome())
                    .countableAssets(item.getCountableAssets())
                    .determinationResult(item.getDeterminationResult())
                    .calculatedMonthlyBenefit(item.getCalculatedMonthlyBenefit())
                    .benefitStartDate(item.getBenefitStartDate())
                    .benefitEndDate(item.getBenefitEndDate())
                    .fplPercentageUsed(item.getFplPercentageUsed())
                    .ruleVersionApplied(item.getRuleVersionApplied())
                    .ruleExecutionLog(jsonHelper.writeJson(item.getRuleExecutionLog()))
                    .denialReasonCodes(jsonHelper.writeJson(item.getDenialReasonCodes()))
                    .determinedBy(actor)
                    .build();
            determinationRepository.save(entity);
        }

        eventPublisher.publishEligibilityDetermined(evaluated);
        log.info("Official eligibility determined for application {} across {} program(s), totalMonthly=${}, supervisorRequired={}",
                request.getApplicationNumber(), evaluated.getDeterminations().size(),
                evaluated.getTotalMonthlyBenefit(), evaluated.isSupervisorApprovalRequired());
        return evaluated;
    }

    @Override
    @Transactional(readOnly = true)
    public EligibilityEvaluationResponse simulateWhatIf(EvaluateEligibilityRequest request) {
        String actor = resolveActor();
        return runRules(request, actor, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProgramDeterminationResponse> getDeterminationsByApplicationNumber(String applicationNumber) {
        return determinationRepository.findByApplicationNumberOrderByCreatedAtDesc(applicationNumber.trim())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private EligibilityEvaluationResponse runRules(EvaluateEligibilityRequest request, String actor, boolean simulation) {
        FplGuidelineResponse fpl = rulesCatalogService.resolveFplForHousehold(
                request.getFplYear(), request.getHouseholdSize());

        List<ProgramDeterminationResponse> results = request.getPrograms().stream()
                .distinct()
                .map(program -> {
                    ProgramRuleEvaluator evaluator = evaluatorMap.get(program);
                    if (evaluator == null) {
                        throw new IllegalArgumentException("No evaluator registered for program: " + program);
                    }
                    return evaluator.evaluate(request, fpl, actor);
                })
                .toList();

        BigDecimal totalMonthlyBenefit = results.stream()
                .map(ProgramDeterminationResponse::getCalculatedMonthlyBenefit)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        boolean supervisorRequired = totalMonthlyBenefit.compareTo(supervisorApprovalThreshold) > 0;

        return EligibilityEvaluationResponse.builder()
                .applicationNumber(request.getApplicationNumber().trim())
                .simulation(simulation)
                .fplYear(fpl.getEffectiveYear())
                .totalMonthlyBenefit(totalMonthlyBenefit)
                .supervisorApprovalRequired(supervisorRequired)
                .determinations(results)
                .evaluatedAt(Instant.now())
                .build();
    }

    private ProgramDeterminationResponse toResponse(EligibilityDetermination entity) {
        List<RuleStepTrace> steps = jsonHelper.readJson(
                entity.getRuleExecutionLog(), new TypeReference<>() {}, List.of());
        List<String> denials = jsonHelper.readJson(
                entity.getDenialReasonCodes(), new TypeReference<>() {}, List.of());

        return ProgramDeterminationResponse.builder()
                .determinationUuid(entity.getDeterminationUuid())
                .applicationNumber(entity.getApplicationNumber())
                .programType(entity.getProgramType())
                .determinationResult(entity.getDeterminationResult())
                .householdSize(entity.getHouseholdSize())
                .grossMonthlyIncome(entity.getGrossMonthlyIncome())
                .netMonthlyIncome(entity.getNetMonthlyIncome())
                .countableAssets(entity.getCountableAssets())
                .calculatedMonthlyBenefit(entity.getCalculatedMonthlyBenefit())
                .benefitStartDate(entity.getBenefitStartDate())
                .benefitEndDate(entity.getBenefitEndDate())
                .fplPercentageUsed(entity.getFplPercentageUsed())
                .ruleVersionApplied(entity.getRuleVersionApplied())
                .ruleExecutionLog(steps)
                .denialReasonCodes(denials)
                .determinedBy(entity.getDeterminedBy())
                .createdAt(entity.getCreatedAt())
                .build();
    }

    private String resolveActor() {
        String username = SecurityContextHelper.getCurrentUsername();
        return username != null ? username : "SYSTEM";
    }
}
