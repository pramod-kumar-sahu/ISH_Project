package com.ish.cases.service;

import com.ish.cases.dto.request.ApproveRecertificationRequest;
import com.ish.cases.dto.request.ReportChangeRequest;
import com.ish.cases.dto.request.ReviewChangeReportRequest;
import com.ish.cases.dto.request.SubmitRecertificationRequest;
import com.ish.cases.dto.response.ChangeReportResponse;
import com.ish.cases.dto.response.RecertificationResponse;
import com.ish.cases.entity.*;
import com.ish.cases.event.CaseCertifiedEventPublisher;
import com.ish.cases.repository.BenefitCaseRepository;
import com.ish.cases.repository.CaseTaskRepository;
import com.ish.cases.repository.ChangeReportRepository;
import com.ish.cases.repository.RecertificationRepository;
import com.ish.common.exception.BusinessRuleViolationException;
import com.ish.common.exception.ResourceNotFoundException;
import com.ish.common.security.util.SecurityContextHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CaseLifecycleService {

    private final BenefitCaseRepository caseRepository;
    private final ChangeReportRepository changeReportRepository;
    private final RecertificationRepository recertificationRepository;
    private final CaseTaskRepository taskRepository;
    private final CaseCertifiedEventPublisher eventPublisher;

    @Transactional
    public ChangeReportResponse reportChange(String caseNumber, ReportChangeRequest request) {
        BenefitCase benefitCase = findCaseOrThrow(caseNumber);
        enforceOwnerOrStaff(benefitCase.getCitizenUsername());

        ChangeReport saved = changeReportRepository.save(ChangeReport.builder()
                .caseNumber(benefitCase.getCaseNumber())
                .citizenUsername(benefitCase.getCitizenUsername())
                .changeType(request.getChangeType())
                .reportedEffectiveDate(request.getReportedEffectiveDate())
                .newMonthlyIncome(request.getNewMonthlyIncome())
                .newHouseholdSize(request.getNewHouseholdSize())
                .description(request.getDescription())
                .reportStatus(ChangeReportStatus.SUBMITTED)
                .build());

        taskRepository.save(CaseTask.builder()
                .caseNumber(benefitCase.getCaseNumber())
                .taskType(TaskType.CHANGE_REVIEW)
                .title("Circumstance Change Review: " + request.getChangeType() + " (" + benefitCase.getCaseNumber() + ")")
                .description(request.getDescription())
                .priority(TaskPriority.HIGH)
                .taskStatus(TaskStatus.OPEN)
                .assignedTo(benefitCase.getAssignedCaseworker())
                .dueDate(LocalDate.now().plusDays(10))
                .build());

        eventPublisher.publishChangeReported(saved);
        log.info("Recorded {} change report {} for case {}", request.getChangeType(), saved.getChangeUuid(), benefitCase.getCaseNumber());
        return toChangeResponse(saved);
    }

    @Transactional
    public ChangeReportResponse reviewChange(String changeUuid, ReviewChangeReportRequest request) {
        ChangeReport report = changeReportRepository.findByChangeUuid(changeUuid)
                .orElseThrow(() -> new ResourceNotFoundException("ChangeReport", "changeUuid", changeUuid));
        String reviewer = currentUsername();
        report.setReportStatus(request.getStatus());
        report.setReviewedBy(reviewer);
        report.setReviewNotes(request.getReviewNotes());

        if (request.getStatus() == ChangeReportStatus.APPLIED && request.getAdjustedMonthlyBenefit() != null) {
            BenefitCase c = findCaseOrThrow(report.getCaseNumber());
            c.setMonthlyBenefitAmount(request.getAdjustedMonthlyBenefit());
            caseRepository.save(c);
        }

        return toChangeResponse(changeReportRepository.save(report));
    }

    @Transactional(readOnly = true)
    public List<ChangeReportResponse> getMyChangeReports() {
        return changeReportRepository.findByCitizenUsernameOrderByCreatedAtDesc(currentUsername())
                .stream().map(this::toChangeResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ChangeReportResponse> getAllChangeReports() {
        return changeReportRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toChangeResponse).toList();
    }

    @Transactional
    public RecertificationResponse submitRecertification(String caseNumber, SubmitRecertificationRequest request) {
        BenefitCase benefitCase = findCaseOrThrow(caseNumber);
        enforceOwnerOrStaff(benefitCase.getCitizenUsername());

        Recertification saved = recertificationRepository.save(Recertification.builder()
                .caseNumber(benefitCase.getCaseNumber())
                .citizenUsername(benefitCase.getCitizenUsername())
                .currentEndDate(benefitCase.getCertificationEndDate())
                .selfAttestedIncome(request.getSelfAttestedIncome())
                .householdSize(request.getHouseholdSize())
                .status("SUBMITTED")
                .build());
        return toRecertResponse(saved);
    }

    @Transactional
    public RecertificationResponse processRecertification(String recertUuid, ApproveRecertificationRequest request) {
        Recertification recert = recertificationRepository.findByRecertUuid(recertUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Recertification", "recertUuid", recertUuid));
        if (!"SUBMITTED".equals(recert.getStatus())) {
            throw new BusinessRuleViolationException("Recertification " + recertUuid + " has already been processed.");
        }

        String actor = currentUsername();
        BenefitCase c = findCaseOrThrow(recert.getCaseNumber());
        recert.setProcessedBy(actor);
        recert.setProposedMonthlyBenefit(request.getRenewedMonthlyBenefit());

        if (request.isApproved()) {
            LocalDate nextStart = c.getCertificationEndDate().plusDays(1);
            LocalDate nextEnd = nextStart.plusMonths(request.getRenewalMonths()).minusDays(1);
            c.setCertificationStartDate(nextStart);
            c.setCertificationEndDate(nextEnd);
            c.setNextRecertificationDate(nextEnd.minusDays(30));
            c.setMonthlyBenefitAmount(request.getRenewedMonthlyBenefit());
            c.setCaseStatus(CaseStatus.ACTIVE);
            caseRepository.save(c);

            recert.setStatus("APPROVED");
            recert.setNewCertificationStartDate(nextStart);
            recert.setNewCertificationEndDate(nextEnd);

            taskRepository.findByCaseNumberOrderByDueDateAsc(c.getCaseNumber()).stream()
                    .filter(t -> t.getTaskType() == TaskType.RECERTIFICATION && t.getTaskStatus() != TaskStatus.COMPLETED)
                    .forEach(t -> {
                        t.setTaskStatus(TaskStatus.COMPLETED);
                        t.setCompletedBy(actor);
                        t.setCompletedAt(Instant.now());
                        taskRepository.save(t);
                    });

            eventPublisher.publishCaseCertified(c);
        } else {
            recert.setStatus("DENIED");
            c.setCaseStatus(CaseStatus.CLOSED);
            caseRepository.save(c);
        }

        return toRecertResponse(recertificationRepository.save(recert));
    }

    @Transactional(readOnly = true)
    public List<RecertificationResponse> getAllRecertifications() {
        return recertificationRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toRecertResponse).toList();
    }

    private BenefitCase findCaseOrThrow(String caseNumber) {
        return caseRepository.findByCaseNumber(caseNumber.trim())
                .orElseThrow(() -> new ResourceNotFoundException("BenefitCase", "caseNumber", caseNumber));
    }

    private void enforceOwnerOrStaff(String ownerUsername) {
        boolean isStaff = SecurityContextHelper.hasRole("ROLE_CASEWORKER")
                || SecurityContextHelper.hasRole("ROLE_SUPERVISOR")
                || SecurityContextHelper.hasRole("ROLE_SYS_ADMIN");
        if (!isStaff && !currentUsername().equalsIgnoreCase(ownerUsername)) {
            throw new AccessDeniedException("You do not have permission to modify this case.");
        }
    }

    private String currentUsername() {
        String u = SecurityContextHelper.getCurrentUsername();
        return u != null ? u : "SYSTEM";
    }

    private ChangeReportResponse toChangeResponse(ChangeReport r) {
        return ChangeReportResponse.builder()
                .changeUuid(r.getChangeUuid())
                .caseNumber(r.getCaseNumber())
                .citizenUsername(r.getCitizenUsername())
                .changeType(r.getChangeType())
                .reportedEffectiveDate(r.getReportedEffectiveDate())
                .newMonthlyIncome(r.getNewMonthlyIncome())
                .newHouseholdSize(r.getNewHouseholdSize())
                .description(r.getDescription())
                .reportStatus(r.getReportStatus())
                .reviewedBy(r.getReviewedBy())
                .reviewNotes(r.getReviewNotes())
                .createdAt(r.getCreatedAt())
                .build();
    }

    private RecertificationResponse toRecertResponse(Recertification r) {
        return RecertificationResponse.builder()
                .recertUuid(r.getRecertUuid())
                .caseNumber(r.getCaseNumber())
                .citizenUsername(r.getCitizenUsername())
                .currentEndDate(r.getCurrentEndDate())
                .selfAttestedIncome(r.getSelfAttestedIncome())
                .householdSize(r.getHouseholdSize())
                .proposedMonthlyBenefit(r.getProposedMonthlyBenefit())
                .status(r.getStatus())
                .processedBy(r.getProcessedBy())
                .newCertificationStartDate(r.getNewCertificationStartDate())
                .newCertificationEndDate(r.getNewCertificationEndDate())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
