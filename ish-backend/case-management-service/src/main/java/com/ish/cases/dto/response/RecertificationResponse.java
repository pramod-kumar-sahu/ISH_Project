package com.ish.cases.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecertificationResponse {

    private String recertUuid;
    private String caseNumber;
    private String citizenUsername;
    private LocalDate currentEndDate;
    private BigDecimal selfAttestedIncome;
    private int householdSize;
    private BigDecimal proposedMonthlyBenefit;
    private String status;
    private String processedBy;
    private LocalDate newCertificationStartDate;
    private LocalDate newCertificationEndDate;
    private Instant createdAt;
}
