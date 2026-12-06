package com.ish.cases.dto.response;

import com.ish.cases.entity.ChangeReportStatus;
import com.ish.cases.entity.ChangeType;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChangeReportResponse {

    private String changeUuid;
    private String caseNumber;
    private String citizenUsername;
    private ChangeType changeType;
    private LocalDate reportedEffectiveDate;
    private BigDecimal newMonthlyIncome;
    private Integer newHouseholdSize;
    private String description;
    private ChangeReportStatus reportStatus;
    private String reviewedBy;
    private String reviewNotes;
    private Instant createdAt;
}
