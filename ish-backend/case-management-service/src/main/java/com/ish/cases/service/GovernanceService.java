package com.ish.cases.service;

import com.ish.cases.dto.request.*;
import com.ish.cases.entity.*;
import com.ish.cases.repository.*;
import com.ish.common.exception.BusinessRuleViolationException;
import com.ish.common.exception.ResourceNotFoundException;
import com.ish.common.security.util.SecurityContextHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GovernanceService {

    private final BenefitCaseRepository caseRepository;
    private final BenefitAppealRepository appealRepository;
    private final QaAuditRepository qaAuditRepository;
    private final ComplianceHoldRepository holdRepository;
    private final SupportTicketRepository ticketRepository;

    @Transactional
    public BenefitAppeal fileAppeal(FileAppealRequest request) {
        BenefitCase c = caseRepository.findByCaseNumber(request.getCaseNumber().trim())
                .orElseThrow(() -> new ResourceNotFoundException("BenefitCase", "caseNumber", request.getCaseNumber()));

        String current = currentUsername();
        if (!isStaff() && !current.equalsIgnoreCase(c.getCitizenUsername())) {
            throw new AccessDeniedException("You can only file appeals for your own cases.");
        }

        return appealRepository.save(BenefitAppeal.builder()
                .caseNumber(c.getCaseNumber())
                .citizenUsername(c.getCitizenUsername())
                .disputedDecision(request.getDisputedDecision())
                .appealReason(request.getAppealReason())
                .appealStatus("FILED")
                .build());
    }

    @Transactional
    public BenefitAppeal decideAppeal(String appealUuid, DecideAppealRequest request) {
        BenefitAppeal appeal = appealRepository.findByAppealUuid(appealUuid)
                .orElseThrow(() -> new ResourceNotFoundException("BenefitAppeal", "appealUuid", appealUuid));
        BenefitCase c = caseRepository.findByCaseNumber(appeal.getCaseNumber())
                .orElseThrow(() -> new ResourceNotFoundException("BenefitCase", "caseNumber", appeal.getCaseNumber()));

        String officer = currentUsername();
        // Separation of Duties: certifying/assigned caseworker cannot preside as Hearing Officer
        if (officer.equalsIgnoreCase(c.getAssignedCaseworker())
                || (c.getCertifiedBy() != null && officer.equalsIgnoreCase(c.getCertifiedBy()))) {
            throw new BusinessRuleViolationException(
                    "Impartiality violation: certifying caseworker '" + officer + "' cannot preside over this Fair Hearing appeal.");
        }

        appeal.setHearingOfficer(officer);
        appeal.setRulingNotes(request.getRulingNotes());
        appeal.setDecidedAt(Instant.now());
        appeal.setAppealStatus(request.isOverturnedInFavorOfCitizen()
                ? "OVERTURNED_IN_FAVOR_OF_CITIZEN"
                : "UPHELD_AGENCY");

        if (request.isOverturnedInFavorOfCitizen() && c.getCaseStatus() == CaseStatus.SUSPENDED) {
            c.setCaseStatus(CaseStatus.ACTIVE);
            caseRepository.save(c);
        }

        return appealRepository.save(appeal);
    }

    @Transactional(readOnly = true)
    public List<BenefitAppeal> getMyAppeals() {
        return appealRepository.findByCitizenUsernameOrderByCreatedAtDesc(currentUsername());
    }

    @Transactional(readOnly = true)
    public List<BenefitAppeal> listAllAppeals() {
        return appealRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public QaAudit recordAudit(RecordQaAuditRequest request) {
        caseRepository.findByCaseNumber(request.getCaseNumber().trim())
                .orElseThrow(() -> new ResourceNotFoundException("BenefitCase", "caseNumber", request.getCaseNumber()));

        boolean remediation = request.getAccuracyScore() < 90;
        return qaAuditRepository.save(QaAudit.builder()
                .caseNumber(request.getCaseNumber().trim())
                .auditorUsername(currentUsername())
                .accuracyScore(request.getAccuracyScore())
                .defectCategory(request.getDefectCategory())
                .findings(request.getFindings())
                .remediationRequired(remediation)
                .auditStatus(remediation ? "REMEDIATION_REQUIRED" : "PASSED")
                .build());
    }

    @Transactional(readOnly = true)
    public List<QaAudit> listAudits() {
        return qaAuditRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public ComplianceHold placeHold(PlaceComplianceHoldRequest request) {
        BenefitCase c = caseRepository.findByCaseNumber(request.getCaseNumber().trim())
                .orElseThrow(() -> new ResourceNotFoundException("BenefitCase", "caseNumber", request.getCaseNumber()));
        c.setCaseStatus(CaseStatus.SUSPENDED);
        caseRepository.save(c);

        return holdRepository.save(ComplianceHold.builder()
                .caseNumber(c.getCaseNumber())
                .holdType(request.getHoldType())
                .reason(request.getReason())
                .activeHold(true)
                .placedBy(currentUsername())
                .build());
    }

    @Transactional
    public ComplianceHold releaseHold(String holdUuid) {
        ComplianceHold hold = holdRepository.findByHoldUuid(holdUuid)
                .orElseThrow(() -> new ResourceNotFoundException("ComplianceHold", "holdUuid", holdUuid));
        hold.setActiveHold(false);
        hold.setReleasedBy(currentUsername());
        hold.setReleasedAt(Instant.now());

        caseRepository.findByCaseNumber(hold.getCaseNumber()).ifPresent(c -> {
            if (c.getCaseStatus() == CaseStatus.SUSPENDED) {
                c.setCaseStatus(CaseStatus.ACTIVE);
                caseRepository.save(c);
            }
        });
        return holdRepository.save(hold);
    }

    @Transactional(readOnly = true)
    public List<ComplianceHold> listHolds() {
        return holdRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public SupportTicket createTicket(CreateSupportTicketRequest request) {
        return ticketRepository.save(SupportTicket.builder()
                .citizenUsername(currentUsername())
                .caseNumber(request.getCaseNumber())
                .category(request.getCategory())
                .subject(request.getSubject())
                .description(request.getDescription())
                .priority(request.getPriority() != null ? request.getPriority() : "MEDIUM")
                .ticketStatus("OPEN")
                .build());
    }

    @Transactional
    public SupportTicket resolveTicket(String ticketUuid, String resolutionNotes) {
        SupportTicket ticket = ticketRepository.findByTicketUuid(ticketUuid)
                .orElseThrow(() -> new ResourceNotFoundException("SupportTicket", "ticketUuid", ticketUuid));
        ticket.setTicketStatus("RESOLVED");
        ticket.setAssignedAgent(currentUsername());
        ticket.setResolutionNotes(resolutionNotes);
        return ticketRepository.save(ticket);
    }

    @Transactional(readOnly = true)
    public List<SupportTicket> getMyTickets() {
        return ticketRepository.findByCitizenUsernameOrderByCreatedAtDesc(currentUsername());
    }

    @Transactional(readOnly = true)
    public List<SupportTicket> listAllTickets() {
        return ticketRepository.findAllByOrderByCreatedAtDesc();
    }

    private boolean isStaff() {
        return SecurityContextHelper.hasRole("ROLE_CASEWORKER")
                || SecurityContextHelper.hasRole("ROLE_SUPERVISOR")
                || SecurityContextHelper.hasRole("ROLE_APPEALS_OFFICER")
                || SecurityContextHelper.hasRole("ROLE_QA_AUDITOR")
                || SecurityContextHelper.hasRole("ROLE_SYS_ADMIN");
    }

    private String currentUsername() {
        String u = SecurityContextHelper.getCurrentUsername();
        return u != null ? u : "SYSTEM";
    }
}
