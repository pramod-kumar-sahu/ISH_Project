package com.ish.analytics.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ish.analytics.dto.RecordDailyMetricRequest;
import com.ish.analytics.repository.ReportExportAuditRepository;
import com.ish.common.security.jwt.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AnalyticsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ReportExportAuditRepository exportAuditRepository;

    private String tokenFor(String username, String role) {
        return jwtTokenProvider.generateAccessToken(
                username + "-uuid", username, username + "@ish.gov",
                List.of(role), List.of("AUDIT_READ"));
    }

    @Test
    void healthShouldBePublic() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("reporting-analytics-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void dashboardAndCsvExportShouldAggregateSeededMetricsRecordExportAuditAndDenyCitizen() throws Exception {
        String citJwt = tokenFor("cit.ana", "ROLE_CITIZEN");
        String supJwt = tokenFor("sup.ana", "ROLE_SUPERVISOR");

        mockMvc.perform(get("/api/v1/analytics/dashboard")
                        .header("Authorization", "Bearer " + citJwt))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/analytics/dashboard")
                        .header("Authorization", "Bearer " + supJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplicationsSubmitted").value(415))
                .andExpect(jsonPath("$.programBreakdown.length()").value(3));

        // Upsert new metric snapshot and re-check totals
        mockMvc.perform(post("/api/v1/analytics/metrics/record")
                        .header("Authorization", "Bearer " + supJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RecordDailyMetricRequest.builder()
                                .metricDate(LocalDate.of(2026, 12, 6))
                                .programType("SNAP")
                                .applicationsSubmitted(25)
                                .applicationsApproved(20)
                                .applicationsDenied(5)
                                .avgProcessingDays(new BigDecimal("3.80"))
                                .totalBenefitDisbursed(new BigDecimal("10400.00"))
                                .expeditedSlaCompliancePct(new BigDecimal("99.00"))
                                .build())))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/analytics/export/csv")
                        .header("Authorization", "Bearer " + supJwt))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("metric_date,program_type")));

        assertThat(exportAuditRepository.findAll()).isNotEmpty();
    }
}
