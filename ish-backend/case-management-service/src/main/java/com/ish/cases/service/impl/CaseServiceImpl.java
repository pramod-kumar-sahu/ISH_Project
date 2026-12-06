package com.ish.cases.service.impl;

import com.ish.cases.dto.request.*;
import com.ish.cases.dto.response.*;
import com.ish.cases.entity.*;
import com.ish.cases.event.CaseCertifiedEventPublisher;
import com.ish.cases.repository.*;
import com.ish.cases.service.CaseService;
import com.ish.common.dto.pagination.PagedResponse;
import com.ish.common.exception.BusinessRuleViolationException;
import com.ish.common.exception.ResourceNotFoundException;
import com.ish.common.security.util.SecurityContextHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
public class CaseServiceImpl implements CaseService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final BenefitCaseRepository caseRepository;
    private final CaseTaskRepository taskRepository;
    private final CaseNoteRepository noteRepository;
    private final AppointmentRepository appointmentRepository;
    private final CaseCertifiedEventPublisher eventPublisher;
    private final BigDecimal supervisorThreshold;

    public CaseServiceImpl(
            BenefitCaseRepository caseRepository,
            CaseTaskRepository taskRepository,
            CaseNoteRepository noteRepository,
            AppointmentRepository appointmentRepository,
            CaseCertifiedEventPublisher eventPublisher,
            @Value("${ish.cases.supervisor-threshold:1000.00}") BigDecimal supervisorThreshold) {
        this.caseRepository = caseRepository;
        this.taskRepository = taskRepository;
        this.noteRepository = noteRepository;
        this.appointmentRepository = appointmentRepository;
        this.eventPublisher = eventPublisher;
        this.supervisorThreshold = supervisorThreshold;
    }

    @Override
    @Transactional
    public BenefitCaseResponse openCase(OpenCaseRequest request) {
        String actor = currentUsername();
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = start.plusMonths(request.getCertificationMonths()).minusDays(1);
        LocalDate recertDate = end.minusDays(30);

        boolean requiresSupervisor = request.getMonthlyBenefitAmount().compareTo(supervisorThreshold) > 0;
        CaseStatus initialStatus = requiresSupervisor ? CaseStatus.PENDING_SUPERVISOR_APPROVAL : CaseStatus.ACTIVE;

        String caseNumber = generateCaseNumber();
        BenefitCase benefitCase = BenefitCase.builder()
                .caseNumber(caseNumber)
                .applicationNumber(request.getApplicationNumber().trim())
                .citizenUsername(request.getCitizenUsername().trim())
                .primaryApplicantName(request.getPrimaryApplicantName().trim())
                .programType(request.getProgramType())
                .caseStatus(initialStatus)
                .monthlyBenefitAmount(request.getMonthlyBenefitAmount())
                .certificationStartDate(start)
                .certificationEndDate(end)
                .nextRecertificationDate(recertDate)
                .assignedCaseworker(actor)
                .certifiedBy(actor)
                .supervisorApprovalRequired(requiresSupervisor)
                .build();

        benefitCase = caseRepository.save(benefitCase);

        if (requiresSupervisor) {
            taskRepository.save(CaseTask.builder()
                    .caseNumber(caseNumber)
                    .taskType(TaskType.SUPERVISOR_SIGNOFF)
                    .title("Supervisor Four-Eyes Approval Needed: " + caseNumber)
                    .description("Monthly benefit $" + request.getMonthlyBenefitAmount() + " exceeds $" + supervisorThreshold + " threshold.")
                    .priority(TaskPriority.URGENT)
                    .taskStatus(TaskStatus.OPEN)
                    .assignedTo("supervisor")
                    .dueDate(LocalDate.now().plusDays(2))
                    .build());
        } else {
            createRecertificationTask(benefitCase, actor);
            eventPublisher.publishCaseCertified(benefitCase);
        }

        log.info("Opened case {} for application {} with status {} (monthly=${}, supervisorRequired={})",
                caseNumber, benefitCase.getApplicationNumber(), initialStatus,
                benefitCase.getMonthlyBenefitAmount(), requiresSupervisor);
        return toCaseResponse(benefitCase);
    }

    @Override
    @Transactional
    public BenefitCaseResponse supervisorApprove(String caseNumber, SupervisorApprovalRequest request) {
        String supervisor = currentUsername();
        BenefitCase benefitCase = findCaseOrThrow(caseNumber);

        if (benefitCase.getCaseStatus() != CaseStatus.PENDING_SUPERVISOR_APPROVAL) {
            throw new BusinessRuleViolationException(
                    "Case " + caseNumber + " is not awaiting supervisor approval (current: " + benefitCase.getCaseStatus() + ")");
        }

        // Strict Four-Eyes Separation of Duties invariant
        if (supervisor.equalsIgnoreCase(benefitCase.getAssignedCaseworker())
                || (benefitCase.getCertifiedBy() != null && supervisor.equalsIgnoreCase(benefitCase.getCertifiedBy()))) {
            throw new BusinessRuleViolationException(
                    "Four-eyes Separation of Duties violation: certifying caseworker '" + supervisor + "' cannot approve their own case.");
        }

        benefitCase.setApprovedBySupervisor(supervisor);
        benefitCase.setSupervisorDecisionNotes(request.getNotes());

        if (request.isApproved()) {
            benefitCase.setCaseStatus(CaseStatus.ACTIVE);
            createRecertificationTask(benefitCase, benefitCase.getAssignedCaseworker());
            eventPublisher.publishCaseCertified(benefitCase);
        } else {
            benefitCase.setCaseStatus(CaseStatus.SUSPENDED);
        }

        // Close open supervisor signoff tasks on this case
        taskRepository.findByCaseNumberOrderByDueDateAsc(caseNumber).stream()
                .filter(t -> t.getTaskType() == TaskType.SUPERVISOR_SIGNOFF && t.getTaskStatus() != TaskStatus.COMPLETED)
                .forEach(t -> {
                    t.setTaskStatus(TaskStatus.COMPLETED);
                    t.setCompletedBy(supervisor);
                    t.setCompletedAt(Instant.now());
                    taskRepository.save(t);
                });

        noteRepository.save(CaseNote.builder()
                .caseNumber(caseNumber)
                .authorUsername(supervisor)
                .authorRole("ROLE_SUPERVISOR")
                .noteType("SUPERVISOR_REVIEW")
                .content((request.isApproved() ? "APPROVED: " : "REJECTED: ") + request.getNotes())
                .build());

        return toCaseResponse(caseRepository.save(benefitCase));
    }

    @Override
    @Transactional(readOnly = true)
    public BenefitCaseResponse getCaseByNumber(String caseNumber) {
        BenefitCase benefitCase = findCaseOrThrow(caseNumber);
        enforceCaseAccess(benefitCase);
        return toCaseResponse(benefitCase);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<BenefitCaseResponse> getMyCases(int page, int size) {
        Page<BenefitCase> result = caseRepository.findByCitizenUsernameOrderByCreatedAtDesc(
                currentUsername(), PageRequest.of(page, size));
        return toPagedCaseResponse(result);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<BenefitCaseResponse> searchCases(CaseStatus status, int page, int size) {
        Page<BenefitCase> result = status != null
                ? caseRepository.findByCaseStatusOrderByCreatedAtDesc(status, PageRequest.of(page, size))
                : caseRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
        return toPagedCaseResponse(result);
    }

    @Override
    @Transactional
    public BenefitCaseResponse updateCaseStatus(String caseNumber, UpdateCaseStatusRequest request) {
        String actor = currentUsername();
        BenefitCase benefitCase = findCaseOrThrow(caseNumber);

        if (request.getNewStatus() == CaseStatus.ACTIVE
                && benefitCase.isSupervisorApprovalRequired()
                && benefitCase.getApprovedBySupervisor() == null) {
            throw new BusinessRuleViolationException(
                    "Cannot activate high-benefit case " + caseNumber + " without supervisor approval.");
        }

        benefitCase.setCaseStatus(request.getNewStatus());
        noteRepository.save(CaseNote.builder()
                .caseNumber(caseNumber)
                .authorUsername(actor)
                .authorRole(resolvePrimaryRole())
                .noteType("GENERAL")
                .content("Status changed to " + request.getNewStatus() + ": " + request.getReason())
                .build());

        return toCaseResponse(caseRepository.save(benefitCase));
    }

    @Override
    @Transactional
    public CaseNoteResponse addNote(String caseNumber, CreateCaseNoteRequest request) {
        findCaseOrThrow(caseNumber);
        CaseNote note = noteRepository.save(CaseNote.builder()
                .caseNumber(caseNumber)
                .authorUsername(currentUsername())
                .authorRole(resolvePrimaryRole())
                .noteType(request.getNoteType() != null ? request.getNoteType() : "GENERAL")
                .content(request.getContent())
                .build());
        return toNoteResponse(note);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CaseNoteResponse> getNotesForCase(String caseNumber) {
        BenefitCase benefitCase = findCaseOrThrow(caseNumber);
        enforceCaseAccess(benefitCase);
        return noteRepository.findByCaseNumberOrderByCreatedAtDesc(caseNumber)
                .stream()
                .map(this::toNoteResponse)
                .toList();
    }

    @Override
    @Transactional
    public CaseTaskResponse createTask(CreateCaseTaskRequest request) {
        BenefitCase benefitCase = findCaseOrThrow(request.getCaseNumber());
        String assignee = request.getAssignedTo() != null && !request.getAssignedTo().isBlank()
                ? request.getAssignedTo().trim()
                : benefitCase.getAssignedCaseworker();

        CaseTask task = taskRepository.save(CaseTask.builder()
                .caseNumber(benefitCase.getCaseNumber())
                .taskType(request.getTaskType())
                .title(request.getTitle())
                .description(request.getDescription())
                .priority(request.getPriority() != null ? request.getPriority() : TaskPriority.MEDIUM)
                .taskStatus(TaskStatus.OPEN)
                .assignedTo(assignee)
                .dueDate(request.getDueDate() != null ? request.getDueDate() : LocalDate.now().plusDays(7))
                .build());
        return toTaskResponse(task);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CaseTaskResponse> getMyTaskQueue() {
        List<TaskStatus> activeStatuses = List.of(TaskStatus.OPEN, TaskStatus.IN_PROGRESS);
        if (SecurityContextHelper.hasRole("ROLE_SUPERVISOR") || SecurityContextHelper.hasRole("ROLE_SYS_ADMIN")) {
            return taskRepository.findAllByOrderByDueDateAsc()
                    .stream()
                    .filter(t -> activeStatuses.contains(t.getTaskStatus()))
                    .map(this::toTaskResponse)
                    .toList();
        }
        return taskRepository.findByAssignedToAndTaskStatusInOrderByDueDateAsc(currentUsername(), activeStatuses)
                .stream()
                .map(this::toTaskResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CaseTaskResponse> getTasksForCase(String caseNumber) {
        findCaseOrThrow(caseNumber);
        return taskRepository.findByCaseNumberOrderByDueDateAsc(caseNumber)
                .stream()
                .map(this::toTaskResponse)
                .toList();
    }

    @Override
    @Transactional
    public CaseTaskResponse updateTaskStatus(String taskUuid, UpdateTaskStatusRequest request) {
        CaseTask task = taskRepository.findByTaskUuid(taskUuid)
                .orElseThrow(() -> new ResourceNotFoundException("CaseTask", "taskUuid", taskUuid));
        task.setTaskStatus(request.getStatus());
        if (request.getStatus() == TaskStatus.COMPLETED) {
            task.setCompletedBy(currentUsername());
            task.setCompletedAt(Instant.now());
        }
        return toTaskResponse(taskRepository.save(task));
    }

    @Override
    @Transactional
    public AppointmentResponse scheduleAppointment(CreateAppointmentRequest request) {
        BenefitCase benefitCase = findCaseOrThrow(request.getCaseNumber());
        Appointment appt = appointmentRepository.save(Appointment.builder()
                .caseNumber(benefitCase.getCaseNumber())
                .citizenUsername(benefitCase.getCitizenUsername())
                .caseworkerUsername(currentUsername())
                .appointmentType(request.getAppointmentType())
                .channel(request.getChannel() != null ? request.getChannel() : AppointmentChannel.PHONE)
                .scheduledAt(request.getScheduledAt())
                .status(AppointmentStatus.SCHEDULED)
                .meetingNotes(request.getMeetingNotes())
                .build());
        return toAppointmentResponse(appt);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponse> getAppointmentsForCase(String caseNumber) {
        BenefitCase benefitCase = findCaseOrThrow(caseNumber);
        enforceCaseAccess(benefitCase);
        return appointmentRepository.findByCaseNumberOrderByScheduledAtAsc(caseNumber)
                .stream()
                .map(this::toAppointmentResponse)
                .toList();
    }

    @Override
    @Transactional
    public AppointmentResponse updateAppointmentStatus(String appointmentUuid, AppointmentStatus status) {
        Appointment appt = appointmentRepository.findByAppointmentUuid(appointmentUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", "appointmentUuid", appointmentUuid));
        appt.setStatus(status);
        return toAppointmentResponse(appointmentRepository.save(appt));
    }

    private BenefitCase findCaseOrThrow(String caseNumber) {
        return caseRepository.findByCaseNumber(caseNumber.trim())
                .orElseThrow(() -> new ResourceNotFoundException("BenefitCase", "caseNumber", caseNumber));
    }

    private void enforceCaseAccess(BenefitCase benefitCase) {
        boolean isStaff = SecurityContextHelper.hasRole("ROLE_CASEWORKER")
                || SecurityContextHelper.hasRole("ROLE_SUPERVISOR")
                || SecurityContextHelper.hasRole("ROLE_QA_AUDITOR")
                || SecurityContextHelper.hasRole("ROLE_SYS_ADMIN");
        if (!isStaff && !currentUsername().equalsIgnoreCase(benefitCase.getCitizenUsername())) {
            throw new AccessDeniedException("You do not have permission to view case " + benefitCase.getCaseNumber());
        }
    }

    private void createRecertificationTask(BenefitCase benefitCase, String assignee) {
        taskRepository.save(CaseTask.builder()
                .caseNumber(benefitCase.getCaseNumber())
                .taskType(TaskType.RECERTIFICATION)
                .title("Upcoming Recertification Review: " + benefitCase.getCaseNumber())
                .description("Scheduled renewal for " + benefitCase.getProgramType() + " before " + benefitCase.getCertificationEndDate())
                .priority(TaskPriority.MEDIUM)
                .taskStatus(TaskStatus.OPEN)
                .assignedTo(assignee)
                .dueDate(benefitCase.getNextRecertificationDate())
                .build());
    }

    private String generateCaseNumber() {
        return String.format("CASE-%d-%05d", LocalDate.now().getYear(), 10000 + RANDOM.nextInt(90000));
    }

    private String currentUsername() {
        String u = SecurityContextHelper.getCurrentUsername();
        return u != null ? u : "SYSTEM";
    }

    private String resolvePrimaryRole() {
        if (SecurityContextHelper.hasRole("ROLE_SUPERVISOR")) return "ROLE_SUPERVISOR";
        if (SecurityContextHelper.hasRole("ROLE_CASEWORKER")) return "ROLE_CASEWORKER";
        if (SecurityContextHelper.hasRole("ROLE_SYS_ADMIN")) return "ROLE_SYS_ADMIN";
        return "ROLE_CITIZEN";
    }

    private PagedResponse<BenefitCaseResponse> toPagedCaseResponse(Page<BenefitCase> page) {
        return PagedResponse.<BenefitCaseResponse>builder()
                .content(page.getContent().stream().map(this::toCaseResponse).toList())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }

    private BenefitCaseResponse toCaseResponse(BenefitCase c) {
        return BenefitCaseResponse.builder()
                .caseUuid(c.getCaseUuid())
                .caseNumber(c.getCaseNumber())
                .applicationNumber(c.getApplicationNumber())
                .citizenUsername(c.getCitizenUsername())
                .primaryApplicantName(c.getPrimaryApplicantName())
                .programType(c.getProgramType())
                .caseStatus(c.getCaseStatus())
                .monthlyBenefitAmount(c.getMonthlyBenefitAmount())
                .certificationStartDate(c.getCertificationStartDate())
                .certificationEndDate(c.getCertificationEndDate())
                .nextRecertificationDate(c.getNextRecertificationDate())
                .assignedCaseworker(c.getAssignedCaseworker())
                .certifiedBy(c.getCertifiedBy())
                .approvedBySupervisor(c.getApprovedBySupervisor())
                .supervisorApprovalRequired(c.isSupervisorApprovalRequired())
                .supervisorDecisionNotes(c.getSupervisorDecisionNotes())
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .build();
    }

    private CaseTaskResponse toTaskResponse(CaseTask t) {
        return CaseTaskResponse.builder()
                .taskUuid(t.getTaskUuid())
                .caseNumber(t.getCaseNumber())
                .taskType(t.getTaskType())
                .title(t.getTitle())
                .description(t.getDescription())
                .priority(t.getPriority())
                .taskStatus(t.getTaskStatus())
                .assignedTo(t.getAssignedTo())
                .dueDate(t.getDueDate())
                .completedBy(t.getCompletedBy())
                .completedAt(t.getCompletedAt())
                .createdAt(t.getCreatedAt())
                .build();
    }

    private CaseNoteResponse toNoteResponse(CaseNote n) {
        return CaseNoteResponse.builder()
                .noteUuid(n.getNoteUuid())
                .caseNumber(n.getCaseNumber())
                .authorUsername(n.getAuthorUsername())
                .authorRole(n.getAuthorRole())
                .noteType(n.getNoteType())
                .content(n.getContent())
                .createdAt(n.getCreatedAt())
                .build();
    }

    private AppointmentResponse toAppointmentResponse(Appointment a) {
        return AppointmentResponse.builder()
                .appointmentUuid(a.getAppointmentUuid())
                .caseNumber(a.getCaseNumber())
                .citizenUsername(a.getCitizenUsername())
                .caseworkerUsername(a.getCaseworkerUsername())
                .appointmentType(a.getAppointmentType())
                .channel(a.getChannel())
                .scheduledAt(a.getScheduledAt())
                .status(a.getStatus())
                .meetingNotes(a.getMeetingNotes())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
