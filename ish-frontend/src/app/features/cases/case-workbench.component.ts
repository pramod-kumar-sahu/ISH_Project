import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  AppointmentResponse,
  BenefitCaseResponse,
  CaseNoteResponse,
  CaseTaskResponse,
  ProgramType
} from '../../core/models/case.models';
import { AuthService } from '../../core/services/auth.service';
import { CaseService } from '../../core/services/case.service';

@Component({
  selector: 'app-case-workbench',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './case-workbench.component.html'
})
export class CaseWorkbenchComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly caseService = inject(CaseService);
  readonly authService = inject(AuthService);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly cases = signal<BenefitCaseResponse[]>([]);
  readonly taskQueue = signal<CaseTaskResponse[]>([]);
  readonly selectedCase = signal<BenefitCaseResponse | null>(null);
  readonly selectedCaseNotes = signal<CaseNoteResponse[]>([]);
  readonly selectedCaseAppointments = signal<AppointmentResponse[]>([]);

  readonly openCaseForm = this.fb.nonNullable.group({
    applicationNumber: ['APP-2026-50001', Validators.required],
    citizenUsername: ['citizen.one', Validators.required],
    primaryApplicantName: ['Jane Citizen', Validators.required],
    programType: ['SNAP' as ProgramType, Validators.required],
    monthlyBenefitAmount: [536, [Validators.required, Validators.min(0)]],
    certificationMonths: [6, [Validators.required, Validators.min(1), Validators.max(24)]]
  });

  readonly supervisorForm = this.fb.nonNullable.group({
    notes: ['Independent review confirmed household calculation.', Validators.required]
  });

  readonly noteForm = this.fb.nonNullable.group({
    noteType: ['GENERAL', Validators.required],
    content: ['', Validators.required]
  });

  ngOnInit(): void {
    this.refreshDashboard();
  }

  refreshDashboard(): void {
    this.loading.set(true);
    this.caseService.searchCases(undefined, 0, 20).subscribe({
      next: (res) => {
        this.cases.set(res.content);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err?.error?.detail ?? 'Unable to load cases.');
      }
    });

    this.caseService.getMyTaskQueue().subscribe({
      next: (tasks) => this.taskQueue.set(tasks),
      error: () => {}
    });
  }

  createCase(): void {
    if (this.openCaseForm.invalid) return;
    this.loading.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.caseService.openCase(this.openCaseForm.getRawValue()).subscribe({
      next: (c) => {
        this.loading.set(false);
        this.successMessage.set(`Opened ${c.caseNumber} (${c.caseStatus}).`);
        this.selectCase(c);
        this.refreshDashboard();
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err?.error?.detail ?? 'Failed to open case.');
      }
    });
  }

  selectCase(c: BenefitCaseResponse): void {
    this.selectedCase.set(c);
    this.caseService.getNotes(c.caseNumber).subscribe({
      next: (notes) => this.selectedCaseNotes.set(notes),
      error: () => this.selectedCaseNotes.set([])
    });
    this.caseService.getAppointments(c.caseNumber).subscribe({
      next: (appts) => this.selectedCaseAppointments.set(appts),
      error: () => this.selectedCaseAppointments.set([])
    });
  }

  approveSelected(approved: boolean): void {
    const c = this.selectedCase();
    if (!c || this.supervisorForm.invalid) return;
    this.loading.set(true);
    this.errorMessage.set(null);
    this.caseService
      .supervisorApprove(c.caseNumber, approved, this.supervisorForm.controls.notes.value)
      .subscribe({
        next: (updated) => {
          this.loading.set(false);
          this.successMessage.set(`Supervisor decision recorded for ${updated.caseNumber}: ${updated.caseStatus}.`);
          this.selectCase(updated);
          this.refreshDashboard();
        },
        error: (err) => {
          this.loading.set(false);
          this.errorMessage.set(err?.error?.detail ?? 'Supervisor sign-off rejected.');
        }
      });
  }

  submitNote(): void {
    const c = this.selectedCase();
    if (!c || this.noteForm.invalid) return;
    const { noteType, content } = this.noteForm.getRawValue();
    this.caseService.addNote(c.caseNumber, noteType, content).subscribe({
      next: () => {
        this.noteForm.controls.content.reset('');
        this.selectCase(c);
      },
      error: (err) => this.errorMessage.set(err?.error?.detail ?? 'Failed to append note.')
    });
  }

  completeTask(taskUuid: string): void {
    this.caseService.updateTaskStatus(taskUuid, 'COMPLETED').subscribe({
      next: () => this.refreshDashboard(),
      error: (err) => this.errorMessage.set(err?.error?.detail ?? 'Failed to update task.')
    });
  }

  statusBadge(status: string): string {
    switch (status) {
      case 'ACTIVE':
        return 'bg-emerald-100 text-emerald-800 border-emerald-200';
      case 'PENDING_SUPERVISOR_APPROVAL':
        return 'bg-amber-100 text-amber-800 border-amber-200';
      case 'SUSPENDED':
      case 'CLOSED':
        return 'bg-rose-100 text-rose-800 border-rose-200';
      default:
        return 'bg-slate-100 text-slate-800 border-slate-200';
    }
  }
}
