package com.ish.intake.controller;

import com.ish.common.dto.pagination.PagedResponse;
import com.ish.common.security.util.SecurityContextHelper;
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
import com.ish.intake.service.IntakeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/applications")
@RequiredArgsConstructor
@Tag(name = "Application Intake", description = "Citizen intake, household composition, financial data collection, duplicate screening, and status tracking")
public class ApplicationIntakeController {

    private final IntakeService intakeService;

    @Value("${spring.application.name:application-intake-service}")
    private String serviceName;

    @GetMapping("/health")
    @Operation(summary = "Intake Service Health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", serviceName,
                "timestamp", Instant.now().toString()
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_CITIZEN', 'ROLE_AUTH_REP', 'ROLE_CASEWORKER', 'ROLE_SUPERVISOR', 'ROLE_SYS_ADMIN', 'APP_CREATE')")
    @Operation(summary = "Register Draft Benefit Application")
    public ResponseEntity<ApplicationResponse> createApplication(@Valid @RequestBody CreateApplicationRequest request) {
        ApplicationResponse created = intakeService.createApplication(
                request,
                SecurityContextHelper.getCurrentUserUuid(),
                SecurityContextHelper.getCurrentUsername(),
                isStaffUser());

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{appNumber}")
                .buildAndExpand(created.getApplicationNumber())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/mine")
    @Operation(summary = "List Authenticated Citizen's Applications")
    public ResponseEntity<PagedResponse<ApplicationResponse>> listMyApplications(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(intakeService.listMyApplications(SecurityContextHelper.getCurrentUserUuid(), pageable));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_CASEWORKER', 'ROLE_SUPERVISOR', 'ROLE_QA_AUDITOR', 'ROLE_SYS_ADMIN')")
    @Operation(summary = "Search All Applications (Staff)")
    public ResponseEntity<PagedResponse<ApplicationResponse>> searchApplications(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) Boolean expedited,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(intakeService.searchApplications(search, status, expedited, pageable));
    }

    @GetMapping("/{appNumber}")
    @Operation(summary = "Get Full Application Details")
    public ResponseEntity<ApplicationResponse> getApplication(@PathVariable String appNumber) {
        return ResponseEntity.ok(intakeService.getApplication(
                appNumber, SecurityContextHelper.getCurrentUserUuid(), isStaffUser()));
    }

    @GetMapping("/status/{appNumber}")
    @Operation(summary = "Get Application Status Milestones")
    public ResponseEntity<ApplicationStatusResponse> getApplicationStatus(@PathVariable String appNumber) {
        return ResponseEntity.ok(intakeService.getApplicationStatus(
                appNumber, SecurityContextHelper.getCurrentUserUuid(), isStaffUser()));
    }

    @PostMapping("/{appNumber}/household-members")
    @Operation(summary = "Add Household Member")
    public ResponseEntity<HouseholdMemberResponse> addHouseholdMember(
            @PathVariable String appNumber,
            @Valid @RequestBody AddHouseholdMemberRequest request) {
        return ResponseEntity.ok(intakeService.addHouseholdMember(
                appNumber, request,
                SecurityContextHelper.getCurrentUserUuid(),
                SecurityContextHelper.getCurrentUsername(),
                isStaffUser()));
    }

    @PostMapping("/{appNumber}/incomes")
    @Operation(summary = "Declare Member Income")
    public ResponseEntity<IncomeResponse> addIncome(
            @PathVariable String appNumber,
            @Valid @RequestBody AddIncomeRequest request) {
        return ResponseEntity.ok(intakeService.addIncome(
                appNumber, request, SecurityContextHelper.getCurrentUserUuid(), isStaffUser()));
    }

    @PostMapping("/{appNumber}/assets")
    @Operation(summary = "Declare Member Asset")
    public ResponseEntity<AssetResponse> addAsset(
            @PathVariable String appNumber,
            @Valid @RequestBody AddAssetRequest request) {
        return ResponseEntity.ok(intakeService.addAsset(
                appNumber, request, SecurityContextHelper.getCurrentUserUuid(), isStaffUser()));
    }

    @PostMapping("/{appNumber}/expenses")
    @Operation(summary = "Declare Shelter or Utility Expense")
    public ResponseEntity<ExpenseResponse> addExpense(
            @PathVariable String appNumber,
            @Valid @RequestBody AddExpenseRequest request) {
        return ResponseEntity.ok(intakeService.addExpense(
                appNumber, request, SecurityContextHelper.getCurrentUserUuid(), isStaffUser()));
    }

    @PostMapping("/{appNumber}/submit")
    @Operation(summary = "Submit Benefit Application")
    public ResponseEntity<ApplicationResponse> submitApplication(
            @PathVariable String appNumber,
            @Valid @RequestBody SubmitApplicationRequest request) {
        return ResponseEntity.ok(intakeService.submitApplication(
                appNumber, request,
                SecurityContextHelper.getCurrentUserUuid(),
                SecurityContextHelper.getCurrentUsername(),
                isStaffUser()));
    }

    private boolean isStaffUser() {
        return SecurityContextHelper.hasRole("ROLE_CASEWORKER")
                || SecurityContextHelper.hasRole("ROLE_SUPERVISOR")
                || SecurityContextHelper.hasRole("ROLE_SYS_ADMIN")
                || SecurityContextHelper.hasRole("ROLE_QA_AUDITOR");
    }
}
