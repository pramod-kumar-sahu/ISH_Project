package com.ish.intake.dto.request;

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
public class AddExpenseRequest {

    @NotBlank(message = "Expense type is required")
    @Size(max = 50)
    private String expenseType;

    @NotNull(message = "Monthly amount is required")
    @DecimalMin(value = "0.00", message = "Monthly amount cannot be negative")
    private BigDecimal monthlyAmount;
}
