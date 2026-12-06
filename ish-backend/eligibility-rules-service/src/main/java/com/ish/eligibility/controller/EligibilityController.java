package com.ish.eligibility.controller;

import com.ish.eligibility.dto.request.EvaluateEligibilityRequest;
import com.ish.eligibility.dto.response.EligibilityEvaluationResponse;
import com.ish.eligibility.dto.response.ProgramDeterminationResponse;
import com.ish.eligibility.service.EligibilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/eligibility")
@RequiredArgsConstructor
@Tag(name = "Eligibility Engine", description = "Deterministic MEDICAID, SNAP, and TANF determination & simulation APIs")
public class EligibilityController {

    private final EligibilityService eligibilityService;

    @GetMapping("/health")
    @Operation(summary = "Service health check")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "service", "eligibility-rules-service",
                "status", "UP",
                "timestamp", Instant.now().toString()
        ));
    }

    @PostMapping("/evaluate")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','POLICY_ADMIN','SYS_ADMIN')")
    @Operation(summary = "Run official eligibility rules evaluation, persist results, and publish outbox event")
    public ResponseEntity<EligibilityEvaluationResponse> evaluateOfficial(
            @Valid @RequestBody EvaluateEligibilityRequest request) {
        return ResponseEntity.ok(eligibilityService.evaluateOfficial(request));
    }

    @PostMapping("/simulate")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Run non-persisted What-If eligibility & benefit simulation")
    public ResponseEntity<EligibilityEvaluationResponse> simulateWhatIf(
            @Valid @RequestBody EvaluateEligibilityRequest request) {
        return ResponseEntity.ok(eligibilityService.simulateWhatIf(request));
    }

    @GetMapping("/application/{applicationNumber}")
    @PreAuthorize("hasAnyRole('CASEWORKER','SUPERVISOR','POLICY_ADMIN','QA_AUDITOR','SYS_ADMIN','CITIZEN')")
    @Operation(summary = "Retrieve persisted eligibility determinations for an application")
    public ResponseEntity<List<ProgramDeterminationResponse>> getByApplication(
            @PathVariable String applicationNumber) {
        return ResponseEntity.ok(eligibilityService.getDeterminationsByApplicationNumber(applicationNumber));
    }
}
