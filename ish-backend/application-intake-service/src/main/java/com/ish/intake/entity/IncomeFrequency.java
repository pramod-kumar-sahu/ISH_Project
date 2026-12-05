package com.ish.intake.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;

public enum IncomeFrequency {
    WEEKLY(new BigDecimal("4.3333")),
    BI_WEEKLY(new BigDecimal("2.1667")),
    MONTHLY(BigDecimal.ONE),
    ANNUAL(new BigDecimal("0.0833333"));

    private final BigDecimal monthlyFactor;

    IncomeFrequency(BigDecimal monthlyFactor) {
        this.monthlyFactor = monthlyFactor;
    }

    public BigDecimal toMonthlyAmount(BigDecimal grossAmount) {
        if (grossAmount == null) {
            return BigDecimal.ZERO;
        }
        if (this == ANNUAL) {
            return grossAmount.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
        }
        return grossAmount.multiply(monthlyFactor).setScale(2, RoundingMode.HALF_UP);
    }
}
