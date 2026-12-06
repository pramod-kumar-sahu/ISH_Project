package com.ish.eligibility.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FplGuidelineResponse {

    private Long id;
    private int effectiveYear;
    private int householdSize;
    private BigDecimal annualFplAmount;
    private BigDecimal monthlyFpl100;
    private BigDecimal monthlyFpl130;
    private BigDecimal monthlyFpl138;
    private BigDecimal monthlyFpl200;
    private BigDecimal maxSnapAllotment;
}
