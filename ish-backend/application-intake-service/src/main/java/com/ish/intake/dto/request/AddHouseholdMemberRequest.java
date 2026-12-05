package com.ish.intake.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddHouseholdMemberRequest {

    @NotBlank(message = "First name is required")
    @Size(max = 100)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 100)
    private String lastName;

    @NotBlank(message = "Relationship to head of household is required")
    @Size(max = 50)
    private String relationshipToHead;

    @NotNull(message = "Date of birth is required")
    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    @NotBlank(message = "Gender is required")
    @Size(max = 20)
    private String gender;

    @NotBlank(message = "Synthetic SSN is required")
    @Pattern(regexp = "^\\d{3}-?\\d{2}-?\\d{4}$", message = "Synthetic SSN must match 999-XX-XXXX or 9 digits")
    private String ssn;

    private boolean usCitizen = true;
    private boolean pregnant = false;
    private boolean disabled = false;
    private boolean applyingForBenefits = true;
}
