package com.ish.intake.dto.response;

import com.ish.intake.entity.ApplicationStatus;
import com.ish.intake.entity.DuplicateCheckStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationResponse {
    private String applicationNumber;
    private String citizenUserUuid;
    private String primaryApplicantName;
    private String primaryApplicantSsnMasked;
    private LocalDate dateOfBirth;
    private String residentialAddressLine1;
    private String residentialAddressLine2;
    private String city;
    private String state;
    private String zipCode;
    private String county;
    private String phoneNumber;
    private String email;
    private List<String> programsRequested;
    private ApplicationStatus status;
    private boolean expedited;
    private Instant submissionTimestamp;
    private LocalDate statutoryDeadlineDate;
    private DuplicateCheckStatus duplicateCheckStatus;
    private BigDecimal totalStandardizedMonthlyIncome;
    private BigDecimal totalCountableAssets;
    private BigDecimal totalMonthlyExpenses;
    private List<HouseholdMemberResponse> householdMembers;
    private List<ExpenseResponse> expenses;
    private Instant createdAt;
    private Instant updatedAt;
}
