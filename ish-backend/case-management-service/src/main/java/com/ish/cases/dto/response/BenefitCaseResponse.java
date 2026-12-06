package com.ish.cases.dto.response;

import com.ish.cases.entity.CaseStatus;
import com.ish.cases.entity.ProgramType;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BenefitCaseResponse {

    private String caseUuid;
    private String caseNumber;
    private String applicationNumber;
    private String citizenUsername;
    private String primaryApplicantName;
    private ProgramType programType;
    private CaseStatus caseStatus;
    private BigDecimal monthlyBenefitAmount;
    private LocalDate certificationStartDate;
    private LocalDate certificationEndDate;
    private LocalDate nextRecertificationDate;
    private String assignedCaseworker;
    private String certifiedBy;
    private String approvedBySupervisor;
    private boolean supervisorApprovalRequired;
    private String supervisorDecisionNotes;
    private Instant createdAt;
    private Instant updatedAt;
}
