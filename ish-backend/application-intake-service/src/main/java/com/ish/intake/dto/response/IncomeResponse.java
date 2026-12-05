package com.ish.intake.dto.response;

import com.ish.intake.entity.IncomeFrequency;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IncomeResponse {
    private Long id;
    private String incomeType;
    private String employerName;
    private IncomeFrequency frequency;
    private BigDecimal grossAmount;
    private BigDecimal standardizedMonthlyAmount;
}
