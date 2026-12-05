package com.ish.intake.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HouseholdMemberResponse {
    private String memberUuid;
    private String firstName;
    private String lastName;
    private String relationshipToHead;
    private LocalDate dateOfBirth;
    private String gender;
    private String ssnMasked;
    private boolean usCitizen;
    private boolean pregnant;
    private boolean disabled;
    private boolean applyingForBenefits;
    private List<IncomeResponse> incomes;
    private List<AssetResponse> assets;
}
