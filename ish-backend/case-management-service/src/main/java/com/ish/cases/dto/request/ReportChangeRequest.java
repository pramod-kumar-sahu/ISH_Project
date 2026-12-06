package com.ish.cases.dto.request;

import com.ish.cases.entity.ChangeType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportChangeRequest {

    @NotNull
    private ChangeType changeType;

    @NotNull
    private LocalDate reportedEffectiveDate;

    @DecimalMin("0.00")
    private BigDecimal newMonthlyIncome;

    private Integer newHouseholdSize;

    @NotBlank
    @Size(max = 500)
    private String description;
}
