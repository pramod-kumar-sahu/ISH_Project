package com.ish.analytics.service;

import com.ish.analytics.dto.DailyMetricRow;
import com.ish.analytics.dto.ExecutiveDashboardResponse;
import com.ish.analytics.dto.ProgramKpiBreakdown;
import com.ish.analytics.dto.RecordDailyMetricRequest;
import com.ish.analytics.entity.DailyProgramMetric;
import com.ish.analytics.entity.ReportExportAudit;
import com.ish.analytics.repository.DailyProgramMetricRepository;
import com.ish.analytics.repository.ReportExportAuditRepository;
import com.ish.common.security.util.SecurityContextHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final DailyProgramMetricRepository metricRepository;
    private final ReportExportAuditRepository exportAuditRepository;

    @Transactional(readOnly = true)
    public ExecutiveDashboardResponse getExecutiveDashboard() {
        List<DailyProgramMetric> rows = metricRepository.findAllByOrderByMetricDateDescProgramTypeAsc();

        int submitted = rows.stream().mapToInt(DailyProgramMetric::getApplicationsSubmitted).sum();
        int approved = rows.stream().mapToInt(DailyProgramMetric::getApplicationsApproved).sum();
        int denied = rows.stream().mapToInt(DailyProgramMetric::getApplicationsDenied).sum();

        BigDecimal totalDisbursed = rows.stream()
                .map(DailyProgramMetric::getTotalBenefitDisbursed)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal approvalRate = submitted > 0
                ? BigDecimal.valueOf(approved * 100.0 / submitted).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal avgProcDays = averageDecimal(rows.stream().map(DailyProgramMetric::getAvgProcessingDays).toList());
        BigDecimal avgSla = averageDecimal(rows.stream().map(DailyProgramMetric::getExpeditedSlaCompliancePct).toList());

        Map<String, List<DailyProgramMetric>> byProgram = rows.stream()
                .collect(Collectors.groupingBy(DailyProgramMetric::getProgramType));

        List<ProgramKpiBreakdown> breakdown = byProgram.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> {
                    List<DailyProgramMetric> list = e.getValue();
                    return ProgramKpiBreakdown.builder()
                            .programType(e.getKey())
                            .submitted(list.stream().mapToInt(DailyProgramMetric::getApplicationsSubmitted).sum())
                            .approved(list.stream().mapToInt(DailyProgramMetric::getApplicationsApproved).sum())
                            .denied(list.stream().mapToInt(DailyProgramMetric::getApplicationsDenied).sum())
                            .totalDisbursed(list.stream().map(DailyProgramMetric::getTotalBenefitDisbursed)
                                    .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP))
                            .avgProcessingDays(averageDecimal(list.stream().map(DailyProgramMetric::getAvgProcessingDays).toList()))
                            .slaCompliancePct(averageDecimal(list.stream().map(DailyProgramMetric::getExpeditedSlaCompliancePct).toList()))
                            .build();
                })
                .toList();

        List<DailyMetricRow> timeSeries = rows.stream()
                .map(r -> DailyMetricRow.builder()
                        .metricDate(r.getMetricDate())
                        .programType(r.getProgramType())
                        .applicationsSubmitted(r.getApplicationsSubmitted())
                        .applicationsApproved(r.getApplicationsApproved())
                        .applicationsDenied(r.getApplicationsDenied())
                        .avgProcessingDays(r.getAvgProcessingDays())
                        .totalBenefitDisbursed(r.getTotalBenefitDisbursed())
                        .expeditedSlaCompliancePct(r.getExpeditedSlaCompliancePct())
                        .build())
                .toList();

        return ExecutiveDashboardResponse.builder()
                .totalApplicationsSubmitted(submitted)
                .totalApplicationsApproved(approved)
                .totalApplicationsDenied(denied)
                .overallApprovalRatePercent(approvalRate)
                .totalBenefitsDisbursed(totalDisbursed)
                .overallAvgProcessingDays(avgProcDays)
                .overallSlaCompliancePercent(avgSla)
                .programBreakdown(breakdown)
                .timeSeries(timeSeries)
                .build();
    }

    @Transactional
    public DailyMetricRow recordMetric(RecordDailyMetricRequest request) {
        String program = request.getProgramType().trim().toUpperCase();
        DailyProgramMetric metric = metricRepository
                .findByMetricDateAndProgramType(request.getMetricDate(), program)
                .orElseGet(() -> DailyProgramMetric.builder()
                        .metricDate(request.getMetricDate())
                        .programType(program)
                        .build());

        metric.setApplicationsSubmitted(request.getApplicationsSubmitted());
        metric.setApplicationsApproved(request.getApplicationsApproved());
        metric.setApplicationsDenied(request.getApplicationsDenied());
        metric.setAvgProcessingDays(request.getAvgProcessingDays());
        metric.setTotalBenefitDisbursed(request.getTotalBenefitDisbursed());
        metric.setExpeditedSlaCompliancePct(request.getExpeditedSlaCompliancePct());

        DailyProgramMetric saved = metricRepository.save(metric);
        return DailyMetricRow.builder()
                .metricDate(saved.getMetricDate())
                .programType(saved.getProgramType())
                .applicationsSubmitted(saved.getApplicationsSubmitted())
                .applicationsApproved(saved.getApplicationsApproved())
                .applicationsDenied(saved.getApplicationsDenied())
                .avgProcessingDays(saved.getAvgProcessingDays())
                .totalBenefitDisbursed(saved.getTotalBenefitDisbursed())
                .expeditedSlaCompliancePct(saved.getExpeditedSlaCompliancePct())
                .build();
    }

    private static final int EXPORT_BATCH_SIZE = 500;
    private static final String CSV_HEADER =
            "metric_date,program_type,submitted,approved,denied,avg_processing_days,total_disbursed,sla_compliance_pct\n";

    @Transactional
    public String exportCsvReport() {
        StringWriter sw = new StringWriter();
        int totalRows = writePagedCsv(sw);
        recordExportAudit(totalRows);
        return sw.toString();
    }

    /**
     * Streams executive KPI metrics in bounded database pages directly to the HTTP response stream
     * so large historical exports do not buffer the full dataset in JVM heap memory.
     */
    @Transactional
    public int streamCsvReport(OutputStream outputStream) {
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8));
        int totalRows = writePagedCsv(writer);
        try {
            writer.flush();
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed flushing streamed analytics CSV report", ex);
        }
        recordExportAudit(totalRows);
        return totalRows;
    }

    private int writePagedCsv(Writer writer) {
        try {
            writer.write(CSV_HEADER);
            int page = 0;
            int totalRows = 0;
            Page<DailyProgramMetric> slice;
            do {
                slice = metricRepository.findAllByOrderByMetricDateDescProgramTypeAsc(
                        PageRequest.of(page, EXPORT_BATCH_SIZE));
                for (DailyProgramMetric r : slice.getContent()) {
                    appendCsvRow(writer, r);
                    totalRows++;
                }
                writer.flush();
                page++;
            } while (slice.hasNext());
            return totalRows;
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed writing analytics CSV report", ex);
        }
    }

    private void appendCsvRow(Writer writer, DailyProgramMetric r) throws IOException {
        writer.write(String.valueOf(r.getMetricDate()));
        writer.write(',');
        writer.write(sanitizeCsvCell(r.getProgramType()));
        writer.write(',');
        writer.write(String.valueOf(r.getApplicationsSubmitted()));
        writer.write(',');
        writer.write(String.valueOf(r.getApplicationsApproved()));
        writer.write(',');
        writer.write(String.valueOf(r.getApplicationsDenied()));
        writer.write(',');
        writer.write(String.valueOf(r.getAvgProcessingDays()));
        writer.write(',');
        writer.write(String.valueOf(r.getTotalBenefitDisbursed()));
        writer.write(',');
        writer.write(String.valueOf(r.getExpeditedSlaCompliancePct()));
        writer.write('\n');
    }

    private String sanitizeCsvCell(String raw) {
        if (raw == null) {
            return "";
        }
        String safe = (!raw.isEmpty() && "=+-@".indexOf(raw.charAt(0)) >= 0) ? "'" + raw : raw;
        if (safe.indexOf(',') >= 0 || safe.indexOf('"') >= 0 || safe.indexOf('\n') >= 0) {
            return '"' + safe.replace("\"", "\"\"") + '"';
        }
        return safe;
    }

    private void recordExportAudit(int rowCount) {
        String actor = SecurityContextHelper.getCurrentUsername();
        exportAuditRepository.save(ReportExportAudit.builder()
                .reportType("CASELOAD_AND_DISBURSEMENT_SUMMARY")
                .format("CSV")
                .rowCount(rowCount)
                .exportedBy(actor != null ? actor : "SYSTEM")
                .build());
    }

    private BigDecimal averageDecimal(List<BigDecimal> values) {
        if (values == null || values.isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);
    }
}
