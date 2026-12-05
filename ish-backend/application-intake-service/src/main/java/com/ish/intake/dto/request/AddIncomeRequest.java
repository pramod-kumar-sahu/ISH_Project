package com.ish.intake.dto.request;

import com.ish.intake.entity.IncomeFrequency;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddIncomeRequest {

    @NotBlank(message = "Member UUID is required")
    private String memberUuid;

    @NotBlank(message = "Income type is required")
    @Size(max = 50)
    private String incomeType;

    @Size(max = 150)
    private String employerName;

    @NotNull(message = "Frequency must be one of: WEEKLY, BI_WEEKLY, MONTHLY, ANNUAL")
    private IncomeFrequency frequency;

    @NotNull(message = "Gross amount is required")
    @DecimalMin(value = "0.00", message = "Gross amount cannot be negative")
    private BigDecimal grossAmount;
}
