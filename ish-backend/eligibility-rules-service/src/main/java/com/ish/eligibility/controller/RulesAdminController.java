package com.ish.eligibility.controller;

import com.ish.common.security.util.SecurityContextHelper;
import com.ish.eligibility.dto.request.UpdateRuleConfigurationRequest;
import com.ish.eligibility.dto.request.UpsertFplGuidelineRequest;
import com.ish.eligibility.dto.response.FplGuidelineResponse;
import com.ish.eligibility.dto.response.RuleConfigurationResponse;
import com.ish.eligibility.service.RulesCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/rules")
@RequiredArgsConstructor
@Tag(name = "Policy Rules & FPL", description = "Federal Poverty Level guidelines and versioned policy rule administration")
public class RulesAdminController {

    private final RulesCatalogService catalogService;

    @GetMapping("/fpl")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List Federal Poverty Level guidelines by effective year")
    public ResponseEntity<List<FplGuidelineResponse>> listFpl(
            @RequestParam(defaultValue = "2026") int year) {
        return ResponseEntity.ok(catalogService.getFplGuidelinesByYear(year));
    }

    @PostMapping("/fpl")
    @PreAuthorize("hasAnyRole('POLICY_ADMIN','SYS_ADMIN')")
    @Operation(summary = "Create or update an FPL guideline row (evicts FPL cache)")
    public ResponseEntity<FplGuidelineResponse> upsertFpl(
            @Valid @RequestBody UpsertFplGuidelineRequest request) {
        return ResponseEntity.ok(catalogService.upsertFplGuideline(request));
    }

    @GetMapping("/configurations")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List active program rule configurations")
    public ResponseEntity<List<RuleConfigurationResponse>> listActiveRules() {
        return ResponseEntity.ok(catalogService.getAllActiveRules());
    }

    @PutMapping("/configurations/{ruleKey}")
    @PreAuthorize("hasAnyRole('POLICY_ADMIN','SYS_ADMIN')")
    @Operation(summary = "Publish a new active version of a policy rule configuration (evicts rule cache)")
    public ResponseEntity<RuleConfigurationResponse> updateRule(
            @PathVariable String ruleKey,
            @Valid @RequestBody UpdateRuleConfigurationRequest request) {
        String actor = SecurityContextHelper.getCurrentUserUuid();
        return ResponseEntity.ok(catalogService.updateRuleConfiguration(
                ruleKey, request, actor != null ? actor : SecurityContextHelper.getCurrentUsername()));
    }
}
