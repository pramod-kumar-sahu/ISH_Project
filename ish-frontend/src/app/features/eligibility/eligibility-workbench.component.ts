import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  EligibilityEvaluationResponse,
  FplGuidelineResponse,
  ProgramDeterminationResponse,
  ProgramType,
  RuleConfigurationResponse
} from '../../core/models/eligibility.models';
import { EligibilityService } from '../../core/services/eligibility.service';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-eligibility-workbench',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './eligibility-workbench.component.html'
})
export class EligibilityWorkbenchComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly eligibilityService = inject(EligibilityService);
  readonly authService = inject(AuthService);

  readonly activeTab = signal<'evaluate' | 'fpl' | 'rules'>('evaluate');
  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly evaluationReport = signal<EligibilityEvaluationResponse | null>(null);
  readonly historyDeterminations = signal<ProgramDeterminationResponse[]>([]);
  readonly fplGuidelines = signal<FplGuidelineResponse[]>([]);
  readonly activeRules = signal<RuleConfigurationResponse[]>([]);
  readonly selectedRuleKey = signal<string | null>(null);

  readonly evalForm = this.fb.nonNullable.group({
    applicationNumber: ['ISH-2026-40001', [Validators.required, Validators.maxLength(32)]],
    medicaid: [true],
    snap: [true],
    tanf: [true],
    householdSize: [3, [Validators.required, Validators.min(1), Validators.max(20)]],
    dependentChildrenCount: [1, [Validators.required, Validators.min(0)]],
    grossEarnedMonthlyIncome: [1200, [Validators.required, Validators.min(0)]],
    unearnedMonthlyIncome: [0, [Validators.required, Validators.min(0)]],
    monthlyShelterExpense: [750, [Validators.required, Validators.min(0)]],
    countableAssets: [450, [Validators.required, Validators.min(0)]],
    elderlyOrDisabledPresent: [false],
    verificationPending: [false]
  });

  readonly ruleEditForm = this.fb.nonNullable.group({
    ruleExpressionJson: ['', Validators.required],
    description: ['', [Validators.required, Validators.maxLength(255)]]
  });

  ngOnInit(): void {
    this.loadFplGuidelines();
    this.loadActiveRules();
  }

  setTab(tab: 'evaluate' | 'fpl' | 'rules'): void {
    this.activeTab.set(tab);
    this.errorMessage.set(null);
  }

  runEvaluation(simulation: boolean): void {
    if (this.evalForm.invalid) {
      this.evalForm.markAllAsTouched();
      return;
    }

    const v = this.evalForm.getRawValue();
    const programs: ProgramType[] = [];
    if (v.medicaid) programs.push('MEDICAID');
    if (v.snap) programs.push('SNAP');
    if (v.tanf) programs.push('TANF');

    if (programs.length === 0) {
      this.errorMessage.set('Select at least one benefit program (MEDICAID, SNAP, or TANF).');
      return;
    }

    const payload = {
      applicationNumber: v.applicationNumber.trim(),
      programs,
      householdSize: v.householdSize,
      dependentChildrenCount: v.dependentChildrenCount,
      grossEarnedMonthlyIncome: v.grossEarnedMonthlyIncome,
      unearnedMonthlyIncome: v.unearnedMonthlyIncome,
      monthlyShelterExpense: v.monthlyShelterExpense,
      countableAssets: v.countableAssets,
      elderlyOrDisabledPresent: v.elderlyOrDisabledPresent,
      verificationPending: v.verificationPending,
      fplYear: 2026
    };

    this.loading.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    const request$ = simulation
      ? this.eligibilityService.simulateWhatIf(payload)
      : this.eligibilityService.evaluateOfficial(payload);

    request$.subscribe({
      next: (res) => {
        this.evaluationReport.set(res);
        this.loading.set(false);
        this.successMessage.set(
          simulation
            ? 'What-If simulation completed (non-persisted).'
            : `Official determination persisted for ${res.applicationNumber}.`
        );
        if (!simulation) {
          this.loadHistoryForApplication();
        }
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err?.error?.detail ?? 'Failed to execute eligibility rules.');
      }
    });
  }

  loadHistoryForApplication(): void {
    const appNo = this.evalForm.controls.applicationNumber.value.trim();
    if (!appNo) return;
    this.eligibilityService.getDeterminationsByApplication(appNo).subscribe({
      next: (rows) => this.historyDeterminations.set(rows),
      error: () => this.historyDeterminations.set([])
    });
  }

  loadFplGuidelines(): void {
    this.eligibilityService.getFplGuidelines(2026).subscribe({
      next: (rows) => this.fplGuidelines.set(rows),
      error: () => {}
    });
  }

  loadActiveRules(): void {
    this.eligibilityService.getActiveRules().subscribe({
      next: (rows) => this.activeRules.set(rows),
      error: () => {}
    });
  }

  startEditRule(rule: RuleConfigurationResponse): void {
    this.selectedRuleKey.set(rule.ruleKey);
    this.ruleEditForm.setValue({
      ruleExpressionJson: JSON.stringify(rule.ruleExpression, null, 2),
      description: rule.description
    });
  }

  saveRuleVersion(): void {
    const key = this.selectedRuleKey();
    if (!key || this.ruleEditForm.invalid) return;

    let parsed: Record<string, unknown>;
    try {
      parsed = JSON.parse(this.ruleEditForm.controls.ruleExpressionJson.value);
    } catch {
      this.errorMessage.set('Rule Expression must be valid JSON.');
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);
    this.eligibilityService
      .updateRuleConfiguration(key, {
        ruleExpression: parsed,
        description: this.ruleEditForm.controls.description.value
      })
      .subscribe({
        next: (updated) => {
          this.loading.set(false);
          this.selectedRuleKey.set(null);
          this.successMessage.set(`Published ${updated.ruleKey} v${updated.versionNumber}.`);
          this.loadActiveRules();
        },
        error: (err) => {
          this.loading.set(false);
          this.errorMessage.set(err?.error?.detail ?? 'Failed to update rule configuration.');
        }
      });
  }

  resultBadgeClass(result: string): string {
    switch (result) {
      case 'ELIGIBLE':
        return 'bg-emerald-100 text-emerald-800 border-emerald-200';
      case 'PENDING_VERIFICATION':
        return 'bg-amber-100 text-amber-800 border-amber-200';
      default:
        return 'bg-rose-100 text-rose-800 border-rose-200';
    }
  }
}
