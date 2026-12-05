package com.ish.intake.mapper;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.intake.dto.response.ApplicationResponse;
import com.ish.intake.dto.response.ApplicationStatusResponse;
import com.ish.intake.dto.response.AssetResponse;
import com.ish.intake.dto.response.ExpenseResponse;
import com.ish.intake.dto.response.HouseholdMemberResponse;
import com.ish.intake.dto.response.IncomeResponse;
import com.ish.intake.entity.BenefitApplication;
import com.ish.intake.entity.DeclaredAsset;
import com.ish.intake.entity.DeclaredExpense;
import com.ish.intake.entity.DeclaredIncome;
import com.ish.intake.entity.HouseholdMember;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

public final class IntakeMapper {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private IntakeMapper() {}

    public static List<String> parsePrograms(String programsJson) {
        if (programsJson == null || programsJson.isBlank()) {
            return Collections.emptyList();
        }
        try {
            var node = OBJECT_MAPPER.readTree(programsJson);
            int guard = 0;
            while (node.isTextual() && guard++ < 5) {
                node = OBJECT_MAPPER.readTree(node.asText());
            }
            if (node.isArray()) {
                return OBJECT_MAPPER.convertValue(node, new TypeReference<>() {});
            }
            return Collections.emptyList();
        } catch (Exception ex) {
            return Collections.emptyList();
        }
    }

    public static String writePrograms(List<String> programs) {
        try {
            return OBJECT_MAPPER.writeValueAsString(programs);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize programs list", ex);
        }
    }

    public static IncomeResponse toIncomeResponse(DeclaredIncome income) {
        return IncomeResponse.builder()
                .id(income.getId())
                .incomeType(income.getIncomeType())
                .employerName(income.getEmployerName())
                .frequency(income.getFrequency())
                .grossAmount(income.getGrossAmount())
                .standardizedMonthlyAmount(income.getStandardizedMonthlyAmount())
                .build();
    }

    public static AssetResponse toAssetResponse(DeclaredAsset asset) {
        return AssetResponse.builder()
                .id(asset.getId())
                .assetType(asset.getAssetType())
                .institutionName(asset.getInstitutionName())
                .countableValue(asset.getCountableValue())
                .exempt(asset.isExempt())
                .build();
    }

    public static ExpenseResponse toExpenseResponse(DeclaredExpense expense) {
        return ExpenseResponse.builder()
                .id(expense.getId())
                .expenseType(expense.getExpenseType())
                .monthlyAmount(expense.getMonthlyAmount())
                .build();
    }

    public static HouseholdMemberResponse toMemberResponse(HouseholdMember member) {
        return HouseholdMemberResponse.builder()
                .memberUuid(member.getMemberUuid())
                .firstName(member.getFirstName())
                .lastName(member.getLastName())
                .relationshipToHead(member.getRelationshipToHead())
                .dateOfBirth(member.getDateOfBirth())
                .gender(member.getGender())
                .ssnMasked(member.getSsnMasked())
                .usCitizen(member.isUsCitizen())
                .pregnant(member.isPregnant())
                .disabled(member.isDisabled())
                .applyingForBenefits(member.isApplyingForBenefits())
                .incomes(member.getIncomes().stream().map(IntakeMapper::toIncomeResponse).toList())
                .assets(member.getAssets().stream().map(IntakeMapper::toAssetResponse).toList())
                .build();
    }

    public static ApplicationResponse toApplicationResponse(BenefitApplication app) {
        BigDecimal totalIncome = app.getHouseholdMembers().stream()
                .flatMap(m -> m.getIncomes().stream())
                .map(DeclaredIncome::getStandardizedMonthlyAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalAssets = app.getHouseholdMembers().stream()
                .flatMap(m -> m.getAssets().stream())
                .filter(a -> !a.isExempt())
                .map(DeclaredAsset::getCountableValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpenses = app.getExpenses().stream()
                .map(DeclaredExpense::getMonthlyAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return ApplicationResponse.builder()
                .applicationNumber(app.getApplicationNumber())
                .citizenUserUuid(app.getCitizenUserUuid())
                .primaryApplicantName(app.getPrimaryApplicantName())
                .primaryApplicantSsnMasked(app.getPrimaryApplicantSsnMasked())
                .dateOfBirth(app.getDateOfBirth())
                .residentialAddressLine1(app.getResidentialAddressLine1())
                .residentialAddressLine2(app.getResidentialAddressLine2())
                .city(app.getCity())
                .state(app.getState())
                .zipCode(app.getZipCode())
                .county(app.getCounty())
                .phoneNumber(app.getPhoneNumber())
                .email(app.getEmail())
                .programsRequested(parsePrograms(app.getProgramsRequestedJson()))
                .status(app.getStatus())
                .expedited(app.isExpedited())
                .submissionTimestamp(app.getSubmissionTimestamp())
                .statutoryDeadlineDate(app.getStatutoryDeadlineDate())
                .duplicateCheckStatus(app.getDuplicateCheckStatus())
                .totalStandardizedMonthlyIncome(totalIncome)
                .totalCountableAssets(totalAssets)
                .totalMonthlyExpenses(totalExpenses)
                .householdMembers(app.getHouseholdMembers().stream().map(IntakeMapper::toMemberResponse).toList())
                .expenses(app.getExpenses().stream().map(IntakeMapper::toExpenseResponse).toList())
                .createdAt(app.getCreatedAt())
                .updatedAt(app.getUpdatedAt())
                .build();
    }

    public static ApplicationStatusResponse toStatusResponse(BenefitApplication app) {
        return ApplicationStatusResponse.builder()
                .applicationNumber(app.getApplicationNumber())
                .status(app.getStatus())
                .expedited(app.isExpedited())
                .duplicateCheckStatus(app.getDuplicateCheckStatus())
                .programsRequested(parsePrograms(app.getProgramsRequestedJson()))
                .submissionTimestamp(app.getSubmissionTimestamp())
                .statutoryDeadlineDate(app.getStatutoryDeadlineDate())
                .lastUpdatedAt(app.getUpdatedAt())
                .build();
    }
}
