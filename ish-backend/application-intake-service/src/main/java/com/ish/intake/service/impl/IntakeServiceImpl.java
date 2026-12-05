package com.ish.intake.service.impl;

import com.ish.common.dto.pagination.PagedResponse;
import com.ish.common.exception.BusinessRuleViolationException;
import com.ish.common.exception.DuplicateEntityException;
import com.ish.common.exception.ResourceNotFoundException;
import com.ish.intake.dto.request.AddAssetRequest;
import com.ish.intake.dto.request.AddExpenseRequest;
import com.ish.intake.dto.request.AddHouseholdMemberRequest;
import com.ish.intake.dto.request.AddIncomeRequest;
import com.ish.intake.dto.request.CreateApplicationRequest;
import com.ish.intake.dto.request.SubmitApplicationRequest;
import com.ish.intake.dto.response.ApplicationResponse;
import com.ish.intake.dto.response.ApplicationStatusResponse;
import com.ish.intake.dto.response.AssetResponse;
import com.ish.intake.dto.response.ExpenseResponse;
import com.ish.intake.dto.response.HouseholdMemberResponse;
import com.ish.intake.dto.response.IncomeResponse;
import com.ish.intake.entity.ApplicationStatus;
import com.ish.intake.entity.BenefitApplication;
import com.ish.intake.entity.DeclaredAsset;
import com.ish.intake.entity.DeclaredExpense;
import com.ish.intake.entity.DeclaredIncome;
import com.ish.intake.entity.DuplicateCheckStatus;
import com.ish.intake.entity.HouseholdMember;
import com.ish.intake.event.ApplicationSubmittedEventPublisher;
import com.ish.intake.mapper.IntakeMapper;
import com.ish.intake.repository.BenefitApplicationRepository;
import com.ish.intake.repository.HouseholdMemberRepository;
import com.ish.intake.service.IntakeService;
import com.ish.intake.util.SsnCryptoHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class IntakeServiceImpl implements IntakeService {

    private static final Set<ApplicationStatus> ACTIVE_DUPLICATE_STATUSES = Set.of(
            ApplicationStatus.DRAFT,
            ApplicationStatus.SUBMITTED,
            ApplicationStatus.UNDER_REVIEW,
            ApplicationStatus.APPROVED
    );
    private static final BigDecimal EXPEDITED_INCOME_CEILING = new BigDecimal("150.00");
    private static final BigDecimal EXPEDITED_ASSET_CEILING = new BigDecimal("100.00");

    private final BenefitApplicationRepository applicationRepository;
    private final HouseholdMemberRepository memberRepository;
    private final SsnCryptoHelper ssnCryptoHelper;
    private final ApplicationSubmittedEventPublisher eventPublisher;

    @Override
    @Transactional
    public ApplicationResponse createApplication(CreateApplicationRequest request,
                                                 String actorUuid, String actorUsername, boolean isStaff) {
        String normalizedSsn = ssnCryptoHelper.normalizeSsn(request.getSsn());
        String maskedSsn = ssnCryptoHelper.maskSsn(normalizedSsn);
        String ssnHash = ssnCryptoHelper.computeBlindIndex(normalizedSsn);

        List<String> normalizedPrograms = request.getProgramsRequested().stream()
                .map(p -> p.trim().toUpperCase())
                .distinct()
                .toList();

        boolean overrideAllowed = isStaff && request.isDuplicateOverride();
        DuplicateCheckStatus duplicateStatus = screenForDuplicates(ssnHash, normalizedPrograms, null, overrideAllowed);

        String appNumber = generateApplicationNumber();
        BenefitApplication app = BenefitApplication.builder()
                .applicationNumber(appNumber)
                .citizenUserUuid(actorUuid)
                .primaryApplicantName(request.getFirstName().trim() + " " + request.getLastName().trim())
                .primaryApplicantSsnEncrypted(normalizedSsn)
                .primaryApplicantSsnMasked(maskedSsn)
                .primaryApplicantSsnSearchHash(ssnHash)
                .dateOfBirth(request.getDateOfBirth())
                .residentialAddressLine1(request.getResidentialAddressLine1().trim())
                .residentialAddressLine2(request.getResidentialAddressLine2() != null
                        ? request.getResidentialAddressLine2().trim() : null)
                .city(request.getCity().trim())
                .state(request.getState().trim().toUpperCase())
                .zipCode(request.getZipCode().trim())
                .county(request.getCounty().trim())
                .phoneNumber(request.getPhoneNumber().trim())
                .email(request.getEmail().trim().toLowerCase())
                .programsRequestedJson(IntakeMapper.writePrograms(normalizedPrograms))
                .status(ApplicationStatus.DRAFT)
                .duplicateCheckStatus(duplicateStatus)
                .createdBy(actorUsername)
                .updatedBy(actorUsername)
                .build();

        // Automatically add the primary applicant as SELF household member
        HouseholdMember primaryMember = HouseholdMember.builder()
                .application(app)
                .memberUuid(UUID.randomUUID().toString())
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .relationshipToHead("SELF")
                .dateOfBirth(request.getDateOfBirth())
                .gender(request.getGender().trim().toUpperCase())
                .ssnEncrypted(normalizedSsn)
                .ssnMasked(maskedSsn)
                .ssnSearchHash(ssnHash)
                .usCitizen(request.isUsCitizen())
                .pregnant(request.isPregnant())
                .disabled(request.isDisabled())
                .applyingForBenefits(true)
                .createdBy(actorUsername)
                .updatedBy(actorUsername)
                .build();

        app.getHouseholdMembers().add(primaryMember);
        BenefitApplication saved = applicationRepository.save(app);

        log.info("Registered draft application {} for citizen {} (programs={}, ssn={})",
                saved.getApplicationNumber(), actorUuid, normalizedPrograms, maskedSsn);
        return IntakeMapper.toApplicationResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationResponse getApplication(String applicationNumber, String actorUuid, boolean isStaff) {
        BenefitApplication app = loadAuthorizedApplication(applicationNumber, actorUuid, isStaff);
        return IntakeMapper.toApplicationResponse(app);
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationStatusResponse getApplicationStatus(String applicationNumber, String actorUuid, boolean isStaff) {
        BenefitApplication app = loadAuthorizedApplication(applicationNumber, actorUuid, isStaff);
        return IntakeMapper.toStatusResponse(app);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ApplicationResponse> listMyApplications(String citizenUuid, Pageable pageable) {
        Page<BenefitApplication> page = applicationRepository.findByCitizenUserUuid(citizenUuid, pageable);
        return toPagedResponse(page);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ApplicationResponse> searchApplications(
            String search, ApplicationStatus status, Boolean expedited, Pageable pageable) {
        Page<BenefitApplication> page = applicationRepository.searchApplications(search, status, expedited, pageable);
        return toPagedResponse(page);
    }

    @Override
    @Transactional
    public HouseholdMemberResponse addHouseholdMember(String applicationNumber, AddHouseholdMemberRequest request,
                                                      String actorUuid, String actorUsername, boolean isStaff) {
        BenefitApplication app = loadAuthorizedMutableDraft(applicationNumber, actorUuid, isStaff);
        String normalizedSsn = ssnCryptoHelper.normalizeSsn(request.getSsn());
        String maskedSsn = ssnCryptoHelper.maskSsn(normalizedSsn);
        String ssnHash = ssnCryptoHelper.computeBlindIndex(normalizedSsn);

        boolean duplicateMemberInApp = app.getHouseholdMembers().stream()
                .anyMatch(m -> m.getSsnSearchHash().equals(ssnHash));
        if (duplicateMemberInApp) {
            throw new DuplicateEntityException("Household member with SSN " + maskedSsn + " is already on this application");
        }

        HouseholdMember member = HouseholdMember.builder()
                .application(app)
                .memberUuid(UUID.randomUUID().toString())
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .relationshipToHead(request.getRelationshipToHead().trim().toUpperCase())
                .dateOfBirth(request.getDateOfBirth())
                .gender(request.getGender().trim().toUpperCase())
                .ssnEncrypted(normalizedSsn)
                .ssnMasked(maskedSsn)
                .ssnSearchHash(ssnHash)
                .usCitizen(request.isUsCitizen())
                .pregnant(request.isPregnant())
                .disabled(request.isDisabled())
                .applyingForBenefits(request.isApplyingForBenefits())
                .createdBy(actorUsername)
                .updatedBy(actorUsername)
                .build();

        app.getHouseholdMembers().add(member);
        app.setUpdatedBy(actorUsername);
        applicationRepository.save(app);

        return IntakeMapper.toMemberResponse(member);
    }

    @Override
    @Transactional
    public IncomeResponse addIncome(String applicationNumber, AddIncomeRequest request, String actorUuid, boolean isStaff) {
        BenefitApplication app = loadAuthorizedMutableDraft(applicationNumber, actorUuid, isStaff);
        HouseholdMember member = memberRepository
                .findByMemberUuidAndApplicationApplicationNumber(request.getMemberUuid(), app.getApplicationNumber())
                .orElseThrow(() -> new ResourceNotFoundException("HouseholdMember", "memberUuid", request.getMemberUuid()));

        BigDecimal standardizedMonthly = request.getFrequency().toMonthlyAmount(request.getGrossAmount());
        DeclaredIncome income = DeclaredIncome.builder()
                .member(member)
                .incomeType(request.getIncomeType().trim().toUpperCase())
                .employerName(request.getEmployerName() != null ? request.getEmployerName().trim() : null)
                .frequency(request.getFrequency())
                .grossAmount(request.getGrossAmount())
                .standardizedMonthlyAmount(standardizedMonthly)
                .build();

        member.getIncomes().add(income);
        applicationRepository.save(app);
        return IntakeMapper.toIncomeResponse(income);
    }

    @Override
    @Transactional
    public AssetResponse addAsset(String applicationNumber, AddAssetRequest request, String actorUuid, boolean isStaff) {
        BenefitApplication app = loadAuthorizedMutableDraft(applicationNumber, actorUuid, isStaff);
        HouseholdMember member = memberRepository
                .findByMemberUuidAndApplicationApplicationNumber(request.getMemberUuid(), app.getApplicationNumber())
                .orElseThrow(() -> new ResourceNotFoundException("HouseholdMember", "memberUuid", request.getMemberUuid()));

        DeclaredAsset asset = DeclaredAsset.builder()
                .member(member)
                .assetType(request.getAssetType().trim().toUpperCase())
                .institutionName(request.getInstitutionName() != null ? request.getInstitutionName().trim() : null)
                .countableValue(request.getCountableValue())
                .exempt(request.isExempt())
                .build();

        member.getAssets().add(asset);
        applicationRepository.save(app);
        return IntakeMapper.toAssetResponse(asset);
    }

    @Override
    @Transactional
    public ExpenseResponse addExpense(String applicationNumber, AddExpenseRequest request, String actorUuid, boolean isStaff) {
        BenefitApplication app = loadAuthorizedMutableDraft(applicationNumber, actorUuid, isStaff);
        DeclaredExpense expense = DeclaredExpense.builder()
                .application(app)
                .expenseType(request.getExpenseType().trim().toUpperCase())
                .monthlyAmount(request.getMonthlyAmount())
                .build();

        app.getExpenses().add(expense);
        applicationRepository.save(app);
        return IntakeMapper.toExpenseResponse(expense);
    }

    @Override
    @Transactional
    public ApplicationResponse submitApplication(String applicationNumber, SubmitApplicationRequest request,
                                                 String actorUuid, String actorUsername, boolean isStaff) {
        BenefitApplication app = loadAuthorizedMutableDraft(applicationNumber, actorUuid, isStaff);

        if (app.getHouseholdMembers().isEmpty()) {
            throw new BusinessRuleViolationException("Application must contain at least one household member before submission");
        }

        List<String> programs = IntakeMapper.parsePrograms(app.getProgramsRequestedJson());
        boolean overrideAllowed = isStaff && request.isDuplicateOverride();
        DuplicateCheckStatus duplicateStatus = screenForDuplicates(
                app.getPrimaryApplicantSsnSearchHash(), programs, app.getApplicationNumber(), overrideAllowed);

        ApplicationResponse preSubmitSnapshot = IntakeMapper.toApplicationResponse(app);
        boolean expedited = programs.contains("SNAP")
                && preSubmitSnapshot.getTotalStandardizedMonthlyIncome().compareTo(EXPEDITED_INCOME_CEILING) < 0
                && preSubmitSnapshot.getTotalCountableAssets().compareTo(EXPEDITED_ASSET_CEILING) <= 0;

        LocalDate today = LocalDate.now();
        app.setStatus(ApplicationStatus.SUBMITTED);
        app.setDuplicateCheckStatus(duplicateStatus);
        app.setExpedited(expedited);
        app.setSubmissionTimestamp(Instant.now());
        app.setStatutoryDeadlineDate(expedited ? today.plusDays(7) : today.plusDays(30));
        app.setUpdatedBy(actorUsername);

        BenefitApplication saved = applicationRepository.save(app);
        ApplicationResponse snapshot = IntakeMapper.toApplicationResponse(saved);

        eventPublisher.publishApplicationSubmitted(snapshot);
        log.info("Submitted application {} (expedited={}, deadline={})",
                saved.getApplicationNumber(), saved.isExpedited(), saved.getStatutoryDeadlineDate());

        return snapshot;
    }

    private BenefitApplication loadAuthorizedApplication(String applicationNumber, String actorUuid, boolean isStaff) {
        BenefitApplication app = applicationRepository.findByApplicationNumber(applicationNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Application", "applicationNumber", applicationNumber));
        if (!isStaff && !app.getCitizenUserUuid().equals(actorUuid)) {
            throw new AccessDeniedException("You are not authorized to access application " + applicationNumber);
        }
        return app;
    }

    private BenefitApplication loadAuthorizedMutableDraft(String applicationNumber, String actorUuid, boolean isStaff) {
        BenefitApplication app = loadAuthorizedApplication(applicationNumber, actorUuid, isStaff);
        if (app.getStatus() != ApplicationStatus.DRAFT) {
            throw new BusinessRuleViolationException(
                    "Application " + applicationNumber + " is in status " + app.getStatus() + " and can no longer be modified");
        }
        return app;
    }

    private DuplicateCheckStatus screenForDuplicates(String ssnHash, List<String> requestedPrograms,
                                                     String selfApplicationNumber, boolean overrideAllowed) {
        List<BenefitApplication> existing = applicationRepository
                .findByPrimaryApplicantSsnSearchHashAndStatusIn(ssnHash, ACTIVE_DUPLICATE_STATUSES);

        for (BenefitApplication candidate : existing) {
            if (selfApplicationNumber != null && selfApplicationNumber.equals(candidate.getApplicationNumber())) {
                continue;
            }
            List<String> existingPrograms = IntakeMapper.parsePrograms(candidate.getProgramsRequestedJson());
            boolean overlaps = requestedPrograms.stream().anyMatch(existingPrograms::contains);
            if (overlaps) {
                if (overrideAllowed) {
                    return DuplicateCheckStatus.OVERRIDDEN;
                }
                throw new DuplicateEntityException(
                        "DUPLICATE_APPLICATION_EXISTS: Active application "
                                + candidate.getApplicationNumber()
                                + " already covers an overlapping benefit program.");
            }
        }
        return DuplicateCheckStatus.CLEAR;
    }

    private PagedResponse<ApplicationResponse> toPagedResponse(Page<BenefitApplication> page) {
        return PagedResponse.<ApplicationResponse>builder()
                .content(page.getContent().stream().map(IntakeMapper::toApplicationResponse).toList())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .first(page.isFirst())
                .build();
    }

    private String generateApplicationNumber() {
        int suffix = ThreadLocalRandom.current().nextInt(10000, 99999);
        String candidate = "APP-" + Year.now().getValue() + "-" + suffix;
        while (applicationRepository.findByApplicationNumber(candidate).isPresent()) {
            suffix = ThreadLocalRandom.current().nextInt(10000, 99999);
            candidate = "APP-" + Year.now().getValue() + "-" + suffix;
        }
        return candidate;
    }
}
