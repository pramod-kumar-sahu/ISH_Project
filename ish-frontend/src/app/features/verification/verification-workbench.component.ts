import { Component, inject, signal } from '@angular/core';
import { CommonModule, DatePipe } from '@angular/common';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { VerificationService } from '../../core/services/verification.service';
import { ProblemDetailResponse } from '../../core/models/auth.models';
import { VerificationReportResponse } from '../../core/models/verification.models';

@Component({
  selector: 'app-verification-workbench',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, DatePipe],
  templateUrl: './verification-workbench.component.html'
})
export class VerificationWorkbenchComponent {
  private readonly fb = inject(FormBuilder);
  private readonly verificationService = inject(VerificationService);

  readonly report = signal<VerificationReportResponse | null>(null);
  readonly errorBanner = signal<string | null>(null);
  readonly successBanner = signal<string | null>(null);
  lookupAppNumber = '';
  overrideNotes: Record<string, string> = {};

  readonly triggerForm = this.fb.nonNullable.group({
    applicationNumber: ['', Validators.required],
    memberUuid: ['mem-uuid-primary', Validators.required],
    applicantName: ['', Validators.required],
    ssn: ['', [Validators.required, Validators.pattern(/^\d{3}-?\d{2}-?\d{4}$/)]],
    declaredMonthlyIncome: [0, [Validators.required, Validators.min(0)]],
    declaredCountableAssets: [0, [Validators.required, Validators.min(0)]],
    employerName: [''],
    simulateExternalFault: [false]
  });

  runVerifications(): void {
    this.errorBanner.set(null);
    this.successBanner.set(null);
    if (this.triggerForm.invalid) {
      this.triggerForm.markAllAsTouched();
      return;
    }

    this.verificationService.triggerVerifications(this.triggerForm.getRawValue()).subscribe({
      next: res => {
        this.report.set(res);
        this.successBanner.set(`Verification run completed: ${res.overallStatus}`);
      },
      error: (err: HttpErrorResponse) => {
        const problem = err.error as ProblemDetailResponse | undefined;
        this.errorBanner.set(problem?.detail || 'Failed to execute external verifications.');
      }
    });
  }

  loadReport(): void {
    const appNum = this.lookupAppNumber.trim();
    if (!appNum) return;
    this.errorBanner.set(null);
    this.verificationService.getVerificationReport(appNum).subscribe({
      next: res => this.report.set(res),
      error: (err: HttpErrorResponse) => {
        const problem = err.error as ProblemDetailResponse | undefined;
        this.errorBanner.set(problem?.detail || `No verification records found for ${appNum}.`);
      }
    });
  }

  overrideCheck(requestUuid: string): void {
    const justification = (this.overrideNotes[requestUuid] ?? '').trim();
    if (justification.length < 10) {
      this.errorBanner.set('Override justification must be at least 10 characters.');
      return;
    }
    this.errorBanner.set(null);
    this.verificationService.overrideVerification(requestUuid, justification).subscribe({
      next: () => {
        this.successBanner.set('Discrepancy overridden and recorded.');
        const current = this.report();
        if (current) {
          this.verificationService.getVerificationReport(current.applicationNumber).subscribe({
            next: refreshed => this.report.set(refreshed)
          });
        }
      },
      error: (err: HttpErrorResponse) => {
        const problem = err.error as ProblemDetailResponse | undefined;
        this.errorBanner.set(problem?.detail || 'Override failed.');
      }
    });
  }
}
