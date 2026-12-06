import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ChangeReportResponse, ChangeType, RecertificationResponse } from '../../core/models/case.models';
import { OverpaymentClaimResponse } from '../../core/models/payment.models';
import { AuthService } from '../../core/services/auth.service';
import { CaseService } from '../../core/services/case.service';
import { PaymentService } from '../../core/services/payment.service';

@Component({
  selector: 'app-lifecycle-workbench',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './lifecycle-workbench.component.html'
})
export class LifecycleWorkbenchComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly caseService = inject(CaseService);
  private readonly paymentService = inject(PaymentService);
  readonly authService = inject(AuthService);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly changeReports = signal<ChangeReportResponse[]>([]);
  readonly recertifications = signal<RecertificationResponse[]>([]);
  readonly overpaymentClaims = signal<OverpaymentClaimResponse[]>([]);

  readonly changeForm = this.fb.nonNullable.group({
    caseNumber: ['CASE-2026-80001', Validators.required],
    changeType: ['INCOME_CHANGE' as ChangeType, Validators.required],
    reportedEffectiveDate: ['2026-12-06', Validators.required],
    newMonthlyIncome: [600],
    description: ['Household income decreased due to reduced shift hours.', Validators.required]
  });

  readonly recertForm = this.fb.nonNullable.group({
    caseNumber: ['CASE-2026-80001', Validators.required],
    selfAttestedIncome: [600, [Validators.required, Validators.min(0)]],
    householdSize: [3, [Validators.required, Validators.min(1)]]
  });

  readonly isStaff = () =>
    this.authService.hasAnyRole(['ROLE_CASEWORKER', 'ROLE_SUPERVISOR', 'ROLE_FINANCE_OFFICER', 'ROLE_SYS_ADMIN']);

  ngOnInit(): void {
    this.refreshAll();
  }

  refreshAll(): void {
    const changes$ = this.isStaff() ? this.caseService.getAllChangeReports() : this.caseService.getMyChangeReports();
    changes$.subscribe({
      next: (rows) => this.changeReports.set(rows),
      error: () => {}
    });

    const claims$ = this.isStaff() ? this.paymentService.listAllOverpayments() : this.paymentService.getMyOverpayments();
    claims$.subscribe({
      next: (rows) => this.overpaymentClaims.set(rows),
      error: () => {}
    });

    if (this.isStaff()) {
      this.caseService.getAllRecertifications().subscribe({
        next: (rows) => this.recertifications.set(rows),
        error: () => {}
      });
    }
  }

  submitChange(): void {
    if (this.changeForm.invalid) return;
    const v = this.changeForm.getRawValue();
    this.loading.set(true);
    this.errorMessage.set(null);
    this.caseService
      .reportChange(v.caseNumber, {
        changeType: v.changeType,
        reportedEffectiveDate: v.reportedEffectiveDate,
        newMonthlyIncome: v.newMonthlyIncome,
        description: v.description
      })
      .subscribe({
        next: (res) => {
          this.loading.set(false);
          this.successMessage.set(`Reported ${res.changeType} for ${res.caseNumber}.`);
          this.refreshAll();
        },
        error: (err) => {
          this.loading.set(false);
          this.errorMessage.set(err?.error?.detail ?? 'Failed to report change.');
        }
      });
  }

  submitRecert(): void {
    if (this.recertForm.invalid) return;
    const v = this.recertForm.getRawValue();
    this.loading.set(true);
    this.errorMessage.set(null);
    this.caseService.submitRecertification(v.caseNumber, v.selfAttestedIncome, v.householdSize).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.successMessage.set(`Recertification submitted for ${res.caseNumber}.`);
        this.refreshAll();
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err?.error?.detail ?? 'Failed to submit recertification.');
      }
    });
  }

  applyChange(changeUuid: string): void {
    this.caseService
      .reviewChangeReport(changeUuid, 'APPLIED', 'Reviewed and applied updated income.', 525)
      .subscribe({
        next: () => this.refreshAll(),
        error: (err) => this.errorMessage.set(err?.error?.detail ?? 'Review failed.')
      });
  }

  approveRecert(recertUuid: string): void {
    this.caseService.processRecertification(recertUuid, true, 540, 6).subscribe({
      next: () => this.refreshAll(),
      error: (err) => this.errorMessage.set(err?.error?.detail ?? 'Recertification processing failed.')
    });
  }

  recoupClaim(claim: OverpaymentClaimResponse): void {
    const key = `UI-REC-${claim.claimUuid.slice(0, 8)}-${Date.now()}`;
    this.paymentService
      .executeRecoupment(claim.claimUuid, key, claim.monthlyRecoupmentCap, '2026-12')
      .subscribe({
        next: () => {
          this.successMessage.set(`Executed $${claim.monthlyRecoupmentCap} recoupment on ${claim.caseNumber}.`);
          this.refreshAll();
        },
        error: (err) => this.errorMessage.set(err?.error?.detail ?? 'Recoupment failed.')
      });
  }
}
