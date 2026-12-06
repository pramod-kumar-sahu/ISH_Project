package com.ish.verification.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TriggerVerificationRequest {

    @NotBlank(message = "Application number is required")
    private String applicationNumber;

    @NotBlank(message = "Member UUID is required")
    private String memberUuid;

    @NotBlank(message = "Applicant full name is required")
    private String applicantName;

    @NotBlank(message = "Synthetic SSN is required")
    @Pattern(regexp = "^\\d{3}-?\\d{2}-?\\d{4}$", message = "Synthetic SSN must match 999-XX-XXXX or 9 digits")
    private String ssn;

    @NotNull(message = "Declared monthly income is required")
    @DecimalMin(value = "0.00", message = "Declared monthly income cannot be negative")
    private BigDecimal declaredMonthlyIncome;

    @NotNull(message = "Declared countable assets value is required")
    @DecimalMin(value = "0.00", message = "Declared countable assets cannot be negative")
    private BigDecimal declaredCountableAssets;

    private String employerName;
    private boolean simulateExternalFault;
}
