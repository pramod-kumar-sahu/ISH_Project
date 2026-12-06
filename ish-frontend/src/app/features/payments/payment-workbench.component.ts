import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  BenefitAccountResponse,
  CitizenLedgerSummaryResponse,
  LedgerEntryType,
  PaymentChannel,
  PayoutBatchResponse,
  ProgramType
} from '../../core/models/payment.models';
import { AuthService } from '../../core/services/auth.service';
import { PaymentService } from '../../core/services/payment.service';

@Component({
  selector: 'app-payment-workbench',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './payment-workbench.component.html'
})
export class PaymentWorkbenchComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly paymentService = inject(PaymentService);
  readonly authService = inject(AuthService);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly myLedger = signal<CitizenLedgerSummaryResponse | null>(null);
  readonly accounts = signal<BenefitAccountResponse[]>([]);
  readonly batches = signal<PayoutBatchResponse[]>([]);

  readonly accountForm = this.fb.nonNullable.group({
    caseNumber: ['CASE-2026-60001', Validators.required],
    citizenUsername: ['citizen.one', Validators.required],
    programType: ['SNAP' as ProgramType, Validators.required],
    paymentChannel: ['EBT_CARD' as PaymentChannel, Validators.required],
    monthlyAuthorized: [536, [Validators.required, Validators.min(0)]]
  });

  readonly issueForm = this.fb.nonNullable.group({
    caseNumber: ['CASE-2026-60001', Validators.required],
    idempotencyKey: ['IDEM-2026-12-' + Math.floor(1000 + Math.random() * 9000), Validators.required],
    entryType: ['CREDIT_ISSUED' as LedgerEntryType, Validators.required],
    amount: [536, [Validators.required, Validators.min(0.01)]],
    billingPeriod: ['2026-12', Validators.required]
  });

  readonly batchForm = this.fb.nonNullable.group({
    programType: ['SNAP' as ProgramType, Validators.required],
    billingPeriod: ['2026-12', Validators.required]
  });

  readonly isFinanceStaff = () =>
    this.authService.hasAnyRole(['ROLE_FINANCE_OFFICER', 'ROLE_CASEWORKER', 'ROLE_SUPERVISOR', 'ROLE_SYS_ADMIN']);

  ngOnInit(): void {
    this.refreshData();
  }

  refreshData(): void {
    this.paymentService.getMyLedger().subscribe({
      next: (summary) => this.myLedger.set(summary),
      error: () => {}
    });

    if (this.isFinanceStaff()) {
      this.paymentService.listAllAccounts().subscribe({
        next: (rows) => this.accounts.set(rows),
        error: () => {}
      });
      this.paymentService.getBatches().subscribe({
        next: (rows) => this.batches.set(rows),
        error: () => {}
      });
    }
  }

  createAccount(): void {
    if (this.accountForm.invalid) return;
    this.loading.set(true);
    this.errorMessage.set(null);
    this.paymentService.provisionAccount(this.accountForm.getRawValue()).subscribe({
      next: (acc) => {
        this.loading.set(false);
        this.successMessage.set(`Provisioned EBT ****${acc.ebtCardLast4} for ${acc.caseNumber}.`);
        this.refreshData();
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err?.error?.detail ?? 'Failed to provision benefit account.');
      }
    });
  }

  submitTransaction(): void {
    if (this.issueForm.invalid) return;
    this.loading.set(true);
    this.errorMessage.set(null);
    this.paymentService.postTransaction(this.issueForm.getRawValue()).subscribe({
      next: (txn) => {
        this.loading.set(false);
        this.successMessage.set(
          `${txn.entryType} $${txn.amount} processed (New Balance: $${txn.balanceAfter}${txn.idempotentReplay ? ', IDEMPOTENT REPLAY' : ''}).`
        );
        this.refreshData();
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err?.error?.detail ?? 'Failed to post ledger transaction.');
      }
    });
  }

  triggerBatch(): void {
    if (this.batchForm.invalid) return;
    const { programType, billingPeriod } = this.batchForm.getRawValue();
    this.loading.set(true);
    this.errorMessage.set(null);
    this.paymentService.runBatch(programType, billingPeriod).subscribe({
      next: (b) => {
        this.loading.set(false);
        this.successMessage.set(
          `Batch ${b.batchNumber}: ${b.totalCasesProcessed} case(s), $${b.totalAmountDisbursed} disbursed.`
        );
        this.refreshData();
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err?.error?.detail ?? 'Failed to run monthly batch.');
      }
    });
  }
}
