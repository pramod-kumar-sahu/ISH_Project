import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ExecutiveDashboardResponse } from '../../core/models/analytics.models';
import { AnalyticsService } from '../../core/services/analytics.service';

@Component({
  selector: 'app-analytics-dashboard',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './analytics-dashboard.component.html'
})
export class AnalyticsDashboardComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly analyticsService = inject(AnalyticsService);

  readonly dashboard = signal<ExecutiveDashboardResponse | null>(null);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);
  readonly csvPreview = signal<string | null>(null);

  readonly metricForm = this.fb.nonNullable.group({
    metricDate: ['2026-12-06', Validators.required],
    programType: ['SNAP', Validators.required],
    applicationsSubmitted: [45, [Validators.required, Validators.min(0)]],
    applicationsApproved: [38, [Validators.required, Validators.min(0)]],
    applicationsDenied: [7, [Validators.required, Validators.min(0)]],
    avgProcessingDays: [3.9, [Validators.required, Validators.min(0)]],
    totalBenefitDisbursed: [19500, [Validators.required, Validators.min(0)]],
    expeditedSlaCompliancePct: [98.5, [Validators.required, Validators.min(0)]]
  });

  ngOnInit(): void {
    this.loadDashboard();
  }

  loadDashboard(): void {
    this.analyticsService.getDashboard().subscribe({
      next: (data) => this.dashboard.set(data),
      error: (err) => this.errorMessage.set(err?.error?.detail ?? 'Unable to load executive analytics.')
    });
  }

  saveMetric(): void {
    if (this.metricForm.invalid) return;
    this.errorMessage.set(null);
    this.analyticsService.recordMetric(this.metricForm.getRawValue()).subscribe({
      next: (row) => {
        this.successMessage.set(`Updated ${row.programType} KPI snapshot for ${row.metricDate}.`);
        this.loadDashboard();
      },
      error: (err) => this.errorMessage.set(err?.error?.detail ?? 'Failed to record metric.')
    });
  }

  downloadCsv(): void {
    this.analyticsService.exportCsv().subscribe({
      next: (csv) => {
        this.csvPreview.set(csv);
        this.successMessage.set('Audited CSV executive report generated.');
      },
      error: (err) => this.errorMessage.set(err?.error?.detail ?? 'CSV export failed.')
    });
  }
}
