package com.ish.analytics.controller;

import com.ish.analytics.dto.DailyMetricRow;
import com.ish.analytics.dto.ExecutiveDashboardResponse;
import com.ish.analytics.dto.RecordDailyMetricRequest;
import com.ish.analytics.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Tag(name = "Executive Analytics & Reporting", description = "KPI Dashboards, Caseload Projections & CSV Report Export")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/health")
    @Operation(summary = "Service health check")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "service", "reporting-analytics-service",
                "status", "UP",
                "timestamp", Instant.now().toString()
        ));
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('SUPERVISOR','POLICY_ADMIN','FINANCE_OFFICER','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "Retrieve aggregated executive caseload & financial disbursement dashboard")
    public ResponseEntity<ExecutiveDashboardResponse> dashboard() {
        return ResponseEntity.ok(analyticsService.getExecutiveDashboard());
    }

    @PostMapping("/metrics/record")
    @PreAuthorize("hasAnyRole('SUPERVISOR','FINANCE_OFFICER','SYS_ADMIN')")
    @Operation(summary = "Upsert a daily program metric snapshot")
    public ResponseEntity<DailyMetricRow> recordMetric(@Valid @RequestBody RecordDailyMetricRequest request) {
        return ResponseEntity.ok(analyticsService.recordMetric(request));
    }

    @GetMapping(value = "/export/csv", produces = "text/csv")
    @PreAuthorize("hasAnyRole('SUPERVISOR','POLICY_ADMIN','FINANCE_OFFICER','QA_AUDITOR','SYS_ADMIN')")
    @Operation(summary = "Stream caseload and disbursement KPI report as RFC-4180 CSV with audit log")
    public void exportCsv(HttpServletResponse response) throws IOException {
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"ish-executive-report.csv\"");
        analyticsService.streamCsvReport(response.getOutputStream());
    }
}
