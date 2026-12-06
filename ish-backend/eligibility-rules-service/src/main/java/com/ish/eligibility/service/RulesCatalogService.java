package com.ish.eligibility.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.ish.common.exception.ResourceNotFoundException;
import com.ish.eligibility.config.EligibilityCacheConfig;
import com.ish.eligibility.dto.request.UpdateRuleConfigurationRequest;
import com.ish.eligibility.dto.request.UpsertFplGuidelineRequest;
import com.ish.eligibility.dto.response.FplGuidelineResponse;
import com.ish.eligibility.dto.response.RuleConfigurationResponse;
import com.ish.eligibility.entity.FplGuideline;
import com.ish.eligibility.entity.RuleConfiguration;
import com.ish.eligibility.repository.FplGuidelineRepository;
import com.ish.eligibility.repository.RuleConfigurationRepository;
import com.ish.eligibility.util.JsonColumnHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RulesCatalogService {

    private static final BigDecimal ADDITIONAL_MEMBER_ANNUAL_FPL = new BigDecimal("5500.00");
    private static final BigDecimal ADDITIONAL_MEMBER_SNAP_ALLOTMENT = new BigDecimal("220.00");

    private final FplGuidelineRepository fplRepository;
    private final RuleConfigurationRepository ruleRepository;
    private final JsonColumnHelper jsonHelper;

    @Cacheable(value = EligibilityCacheConfig.CACHE_FPL_GUIDELINES, key = "#year")
    @Transactional(readOnly = true)
    public List<FplGuidelineResponse> getFplGuidelinesByYear(int year) {
        return fplRepository.findByEffectiveYearOrderByHouseholdSizeAsc(year)
                .stream()
                .map(this::toFplResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FplGuidelineResponse resolveFplForHousehold(int year, int householdSize) {
        return fplRepository.findByEffectiveYearAndHouseholdSize(year, householdSize)
                .map(this::toFplResponse)
                .orElseGet(() -> extrapolateHouseholdFpl(year, householdSize));
    }

    @CacheEvict(value = EligibilityCacheConfig.CACHE_FPL_GUIDELINES, key = "#request.effectiveYear")
    @Transactional
    public FplGuidelineResponse upsertFplGuideline(UpsertFplGuidelineRequest request) {
        BigDecimal annual = request.getAnnualFplAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal m100 = annual.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);

        FplGuideline entity = fplRepository
                .findByEffectiveYearAndHouseholdSize(request.getEffectiveYear(), request.getHouseholdSize())
                .orElseGet(FplGuideline::new);

        entity.setEffectiveYear(request.getEffectiveYear());
        entity.setHouseholdSize(request.getHouseholdSize());
        entity.setAnnualFplAmount(annual);
        entity.setMonthlyFpl100(m100);
        entity.setMonthlyFpl130(m100.multiply(new BigDecimal("1.30")).setScale(2, RoundingMode.HALF_UP));
        entity.setMonthlyFpl138(m100.multiply(new BigDecimal("1.38")).setScale(2, RoundingMode.HALF_UP));
        entity.setMonthlyFpl200(m100.multiply(new BigDecimal("2.00")).setScale(2, RoundingMode.HALF_UP));
        entity.setMaxSnapAllotment(request.getMaxSnapAllotment().setScale(2, RoundingMode.HALF_UP));

        return toFplResponse(fplRepository.save(entity));
    }

    @Cacheable(value = EligibilityCacheConfig.CACHE_ACTIVE_RULES, key = "'ALL'")
    @Transactional(readOnly = true)
    public List<RuleConfigurationResponse> getAllActiveRules() {
        return ruleRepository.findByActiveTrueOrderByProgramTypeAscRuleKeyAsc()
                .stream()
                .map(this::toRuleResponse)
                .toList();
    }

    @Cacheable(value = EligibilityCacheConfig.CACHE_ACTIVE_RULES, key = "#ruleKey")
    @Transactional(readOnly = true)
    public RuleConfigurationResponse getActiveRuleByKey(String ruleKey) {
        RuleConfiguration rule = ruleRepository.findFirstByRuleKeyAndActiveTrueOrderByVersionNumberDesc(ruleKey)
                .orElseThrow(() -> new ResourceNotFoundException("RuleConfiguration", "ruleKey", ruleKey));
        return toRuleResponse(rule);
    }

    @CacheEvict(value = EligibilityCacheConfig.CACHE_ACTIVE_RULES, allEntries = true)
    @Transactional
    public RuleConfigurationResponse updateRuleConfiguration(String ruleKey,
                                                           UpdateRuleConfigurationRequest request,
                                                           String actorUserId) {
        RuleConfiguration current = ruleRepository.findTopByRuleKeyOrderByVersionNumberDesc(ruleKey)
                .orElseThrow(() -> new ResourceNotFoundException("RuleConfiguration", "ruleKey", ruleKey));

        LocalDate newEffectiveFrom = request.getEffectiveFrom() != null ? request.getEffectiveFrom() : LocalDate.now();
        current.setActive(false);
        current.setEffectiveTo(newEffectiveFrom.minusDays(1));
        ruleRepository.save(current);

        RuleConfiguration nextVersion = RuleConfiguration.builder()
                .ruleKey(current.getRuleKey())
                .programType(current.getProgramType())
                .versionNumber(current.getVersionNumber() + 1)
                .effectiveFrom(newEffectiveFrom)
                .ruleExpressionJson(jsonHelper.writeJson(request.getRuleExpression()))
                .description(request.getDescription())
                .active(true)
                .createdByUserId(actorUserId != null ? actorUserId : "SYSTEM")
                .build();

        return toRuleResponse(ruleRepository.save(nextVersion));
    }

    public BigDecimal readDecimalParam(Map<String, Object> expr, String key, BigDecimal defaultVal) {
        Object val = expr != null ? expr.get(key) : null;
        if (val instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue());
        }
        if (val != null) {
            try {
                return new BigDecimal(val.toString());
            } catch (NumberFormatException ignored) {
                return defaultVal;
            }
        }
        return defaultVal;
    }

    public boolean readBooleanParam(Map<String, Object> expr, String key, boolean defaultVal) {
        Object val = expr != null ? expr.get(key) : null;
        if (val instanceof Boolean b) {
            return b;
        }
        return val != null ? Boolean.parseBoolean(val.toString()) : defaultVal;
    }

    private FplGuidelineResponse extrapolateHouseholdFpl(int year, int householdSize) {
        FplGuideline base8 = fplRepository.findByEffectiveYearAndHouseholdSize(year, 8)
                .orElseThrow(() -> new ResourceNotFoundException("FplGuideline", "effectiveYear/householdSize", year + "-size-" + householdSize));
        int extraMembers = Math.max(0, householdSize - 8);
        BigDecimal annual = base8.getAnnualFplAmount()
                .add(ADDITIONAL_MEMBER_ANNUAL_FPL.multiply(BigDecimal.valueOf(extraMembers)));
        BigDecimal m100 = annual.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
        BigDecimal snap = base8.getMaxSnapAllotment()
                .add(ADDITIONAL_MEMBER_SNAP_ALLOTMENT.multiply(BigDecimal.valueOf(extraMembers)));

        return FplGuidelineResponse.builder()
                .effectiveYear(year)
                .householdSize(householdSize)
                .annualFplAmount(annual)
                .monthlyFpl100(m100)
                .monthlyFpl130(m100.multiply(new BigDecimal("1.30")).setScale(2, RoundingMode.HALF_UP))
                .monthlyFpl138(m100.multiply(new BigDecimal("1.38")).setScale(2, RoundingMode.HALF_UP))
                .monthlyFpl200(m100.multiply(new BigDecimal("2.00")).setScale(2, RoundingMode.HALF_UP))
                .maxSnapAllotment(snap)
                .build();
    }

    private FplGuidelineResponse toFplResponse(FplGuideline g) {
        return FplGuidelineResponse.builder()
                .id(g.getId())
                .effectiveYear(g.getEffectiveYear())
                .householdSize(g.getHouseholdSize())
                .annualFplAmount(g.getAnnualFplAmount())
                .monthlyFpl100(g.getMonthlyFpl100())
                .monthlyFpl130(g.getMonthlyFpl130())
                .monthlyFpl138(g.getMonthlyFpl138())
                .monthlyFpl200(g.getMonthlyFpl200())
                .maxSnapAllotment(g.getMaxSnapAllotment())
                .build();
    }

    private RuleConfigurationResponse toRuleResponse(RuleConfiguration r) {
        Map<String, Object> expr = jsonHelper.readJson(r.getRuleExpressionJson(), new TypeReference<>() {}, Map.of());
        return RuleConfigurationResponse.builder()
                .id(r.getId())
                .ruleKey(r.getRuleKey())
                .programType(r.getProgramType())
                .versionNumber(r.getVersionNumber())
                .effectiveFrom(r.getEffectiveFrom())
                .effectiveTo(r.getEffectiveTo())
                .ruleExpression(expr)
                .description(r.getDescription())
                .active(r.isActive())
                .createdByUserId(r.getCreatedByUserId())
                .updatedAt(r.getUpdatedAt())
                .build();
    }
}
