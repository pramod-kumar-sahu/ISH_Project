package com.ish.cases.dto.request;

import com.ish.cases.entity.ProgramType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OpenCaseRequest {

    @NotBlank(message = "Application number is required")
    @Size(max = 32)
    private String applicationNumber;

    @NotBlank(message = "Citizen username is required")
    @Size(max = 100)
    private String citizenUsername;

    @NotBlank(message = "Primary applicant name is required")
    @Size(max = 150)
    private String primaryApplicantName;

    @NotNull(message = "Program type is required")
    private ProgramType programType;

    @NotNull(message = "Monthly benefit amount is required")
    @DecimalMin("0.00")
    @Builder.Default
    private BigDecimal monthlyBenefitAmount = BigDecimal.ZERO;

    @Min(1)
    @Max(24)
    @Builder.Default
    private int certificationMonths = 6;
}
