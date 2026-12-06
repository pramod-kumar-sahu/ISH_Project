import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { BenefitAppeal, QaAudit, SupportTicket } from '../../core/models/governance.models';
import { AuthService } from '../../core/services/auth.service';
import { GovernanceService } from '../../core/services/governance.service';

@Component({
  selector: 'app-governance-workbench',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './governance-workbench.component.html'
})
export class GovernanceWorkbenchComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly govService = inject(GovernanceService);
  readonly authService = inject(AuthService);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly appeals = signal<BenefitAppeal[]>([]);
  readonly qaAudits = signal<QaAudit[]>([]);
  readonly tickets = signal<SupportTicket[]>([]);

  readonly appealForm = this.fb.nonNullable.group({
    caseNumber: ['CASE-2026-90001', Validators.required],
    disputedDecision: ['Benefit calculation disputed', Validators.required],
    appealReason: ['Updated shelter expense was omitted from initial review.', Validators.required]
  });

  readonly ticketForm = this.fb.nonNullable.group({
    caseNumber: ['CASE-2026-90001'],
    category: ['EBT_CARD_ISSUE', Validators.required],
    subject: ['Request assistance with portal EBT card PIN', Validators.required],
    description: ['Unable to verify PIN confirmation prompt.', Validators.required]
  });

  readonly qaForm = this.fb.nonNullable.group({
    caseNumber: ['CASE-2026-90001', Validators.required],
    accuracyScore: [95, [Validators.required, Validators.min(0), Validators.max(100)]],
    defectCategory: ['NONE'],
    findings: ['Income and shelter deductions match verified documentation.', Validators.required]
  });

  readonly isDocketStaff = () =>
    this.authService.hasAnyRole(['ROLE_APPEALS_OFFICER', 'ROLE_QA_AUDITOR', 'ROLE_SUPERVISOR', 'ROLE_SYS_ADMIN']);

  readonly isSupportStaff = () =>
    this.authService.hasAnyRole(['ROLE_SUPPORT_AGENT', 'ROLE_CASEWORKER', 'ROLE_SUPERVISOR', 'ROLE_SYS_ADMIN']);

  ngOnInit(): void {
    this.refreshAll();
  }

  refreshAll(): void {
    const appeals$ = this.isDocketStaff() ? this.govService.listAllAppeals() : this.govService.getMyAppeals();
    appeals$.subscribe({ next: (rows) => this.appeals.set(rows), error: () => {} });

    const tickets$ = this.isSupportStaff() ? this.govService.listAllTickets() : this.govService.getMyTickets();
    tickets$.subscribe({ next: (rows) => this.tickets.set(rows), error: () => {} });

    if (this.authService.hasAnyRole(['ROLE_QA_AUDITOR', 'ROLE_SUPERVISOR', 'ROLE_CASEWORKER', 'ROLE_SYS_ADMIN'])) {
      this.govService.listQaAudits().subscribe({ next: (rows) => this.qaAudits.set(rows), error: () => {} });
    }
  }

  submitAppeal(): void {
    if (this.appealForm.invalid) return;
    const { caseNumber, disputedDecision, appealReason } = this.appealForm.getRawValue();
    this.loading.set(true);
    this.errorMessage.set(null);
    this.govService.fileAppeal(caseNumber, disputedDecision, appealReason).subscribe({
      next: (a) => {
        this.loading.set(false);
        this.successMessage.set(`Fair Hearing appeal ${a.appealUuid.slice(0, 8)} filed for ${a.caseNumber}.`);
        this.refreshAll();
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err?.error?.detail ?? 'Failed to file appeal.');
      }
    });
  }

  ruleAppeal(appealUuid: string, overturn: boolean): void {
    this.govService
      .decideAppeal(appealUuid, overturn, overturn ? 'Overturned in favor of appellant.' : 'Agency determination upheld.')
      .subscribe({
        next: () => this.refreshAll(),
        error: (err) => this.errorMessage.set(err?.error?.detail ?? 'Unable to record appeal ruling.')
      });
  }

  submitTicket(): void {
    if (this.ticketForm.invalid) return;
    const v = this.ticketForm.getRawValue();
    this.loading.set(true);
    this.errorMessage.set(null);
    this.govService.createSupportTicket(v.caseNumber, v.category, v.subject, v.description).subscribe({
      next: (t) => {
        this.loading.set(false);
        this.successMessage.set(`Support ticket ${t.ticketUuid.slice(0, 8)} opened.`);
        this.refreshAll();
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err?.error?.detail ?? 'Failed to open ticket.');
      }
    });
  }

  resolveSupportTicket(ticketUuid: string): void {
    this.govService.resolveTicket(ticketUuid, 'Assisted citizen via portal support team.').subscribe({
      next: () => this.refreshAll(),
      error: () => {}
    });
  }

  submitQaAudit(): void {
    if (this.qaForm.invalid) return;
    const v = this.qaForm.getRawValue();
    this.govService.recordQaAudit(v.caseNumber, v.accuracyScore, v.defectCategory, v.findings).subscribe({
      next: (a) => {
        this.successMessage.set(`Recorded QA Audit (${a.accuracyScore}% — ${a.auditStatus}).`);
        this.refreshAll();
      },
      error: (err) => this.errorMessage.set(err?.error?.detail ?? 'Failed to save QA audit.')
    });
  }
}
