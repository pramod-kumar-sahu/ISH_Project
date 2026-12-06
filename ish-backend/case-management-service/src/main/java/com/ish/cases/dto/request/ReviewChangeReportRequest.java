package com.ish.cases.dto.request;

import com.ish.cases.entity.ChangeReportStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewChangeReportRequest {

    @NotNull
    private ChangeReportStatus status;

    @DecimalMin("0.00")
    private BigDecimal adjustedMonthlyBenefit;

    @NotBlank
    @Size(max = 500)
    private String reviewNotes;
}
