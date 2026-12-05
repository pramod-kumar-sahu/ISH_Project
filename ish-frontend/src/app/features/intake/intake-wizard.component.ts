import { Component, inject, signal } from '@angular/core';
import { CommonModule, CurrencyPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { IntakeService } from '../../core/services/intake.service';
import { ProblemDetailResponse } from '../../core/models/auth.models';
import { ApplicationResponse, IncomeFrequency } from '../../core/models/intake.models';

@Component({
  selector: 'app-intake-wizard',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, CurrencyPipe],
  templateUrl: './intake-wizard.component.html'
})
export class IntakeWizardComponent {
  private readonly fb = inject(FormBuilder);
  private readonly intakeService = inject(IntakeService);

  readonly step = signal<1 | 2 | 3 | 4 | 5>(1);
  readonly errorMessage = signal<string | null>(null);
  readonly application = signal<ApplicationResponse | null>(null);
  readonly availablePrograms = ['SNAP', 'MEDICAID', 'TANF', 'CHILDCARE', 'GENERAL_WELFARE'];
  readonly selectedPrograms = signal<string[]>(['SNAP', 'MEDICAID']);

  readonly applicantForm = this.fb.nonNullable.group({
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    ssn: ['', [Validators.required, Validators.pattern(/^\d{3}-?\d{2}-?\d{4}$/)]],
    dateOfBirth: ['', Validators.required],
    gender: ['FEMALE', Validators.required],
    residentialAddressLine1: ['', Validators.required],
    residentialAddressLine2: [''],
    city: ['', Validators.required],
    state: ['IL', [Validators.required, Validators.pattern(/^[A-Z]{2}$/)]],
    zipCode: ['', [Validators.required, Validators.pattern(/^\d{5}(-\d{4})?$/)]],
    county: ['', Validators.required],
    phoneNumber: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    usCitizen: [true],
    pregnant: [false],
    disabled: [false]
  });

  readonly memberForm = this.fb.nonNullable.group({
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    relationshipToHead: ['SPOUSE', Validators.required],
    dateOfBirth: ['', Validators.required],
    gender: ['MALE', Validators.required],
    ssn: ['', [Validators.required, Validators.pattern(/^\d{3}-?\d{2}-?\d{4}$/)]],
    usCitizen: [true],
    pregnant: [false],
    disabled: [false],
    applyingForBenefits: [true]
  });

  readonly incomeForm = this.fb.nonNullable.group({
    memberUuid: ['', Validators.required],
    incomeType: ['WAGES', Validators.required],
    employerName: [''],
    frequency: ['MONTHLY' as IncomeFrequency, Validators.required],
    grossAmount: [0, [Validators.required, Validators.min(0)]]
  });

  readonly assetForm = this.fb.nonNullable.group({
    memberUuid: ['', Validators.required],
    assetType: ['CHECKING', Validators.required],
    institutionName: [''],
    countableValue: [0, [Validators.required, Validators.min(0)]],
    exempt: [false]
  });

  readonly expenseForm = this.fb.nonNullable.group({
    expenseType: ['RENT', Validators.required],
    monthlyAmount: [0, [Validators.required, Validators.min(0)]]
  });

  readonly submitForm = this.fb.nonNullable.group({
    attestationAccepted: [false, Validators.requiredTrue],
    electronicSignature: ['', Validators.required]
  });

  toggleProgram(program: string): void {
    const current = this.selectedPrograms();
    if (current.includes(program)) {
      this.selectedPrograms.set(current.filter(p => p !== program));
    } else {
      this.selectedPrograms.set([...current, program]);
    }
  }

  createDraftApplication(): void {
    this.errorMessage.set(null);
    if (this.applicantForm.invalid || this.selectedPrograms().length === 0) {
      this.applicantForm.markAllAsTouched();
      this.errorMessage.set('Please complete all required applicant details and choose at least one program.');
      return;
    }

    const raw = this.applicantForm.getRawValue();
    this.intakeService
      .createApplication({
        ...raw,
        state: raw.state.toUpperCase(),
        programsRequested: this.selectedPrograms()
      })
      .subscribe({
        next: created => {
          this.application.set(created);
          const firstMemberUuid = created.householdMembers[0]?.memberUuid ?? '';
          this.incomeForm.patchValue({ memberUuid: firstMemberUuid });
          this.assetForm.patchValue({ memberUuid: firstMemberUuid });
          this.step.set(2);
        },
        error: err => this.handleError(err)
      });
  }

  addHouseholdMember(): void {
    const app = this.application();
    if (!app || this.memberForm.invalid) {
      this.memberForm.markAllAsTouched();
      return;
    }
    this.errorMessage.set(null);
    this.intakeService.addHouseholdMember(app.applicationNumber, this.memberForm.getRawValue()).subscribe({
      next: () => {
        this.memberForm.reset({
          relationshipToHead: 'CHILD',
          gender: 'FEMALE',
          usCitizen: true,
          pregnant: false,
          disabled: false,
          applyingForBenefits: true
        });
        this.refreshApplication(app.applicationNumber);
      },
      error: err => this.handleError(err)
    });
  }

  addIncome(): void {
    const app = this.application();
    if (!app || this.incomeForm.invalid) {
      this.incomeForm.markAllAsTouched();
      return;
    }
    this.errorMessage.set(null);
    this.intakeService.addIncome(app.applicationNumber, this.incomeForm.getRawValue()).subscribe({
      next: () => {
        this.incomeForm.patchValue({ employerName: '', grossAmount: 0 });
        this.refreshApplication(app.applicationNumber);
      },
      error: err => this.handleError(err)
    });
  }

  addAsset(): void {
    const app = this.application();
    if (!app || this.assetForm.invalid) {
      this.assetForm.markAllAsTouched();
      return;
    }
    this.errorMessage.set(null);
    this.intakeService.addAsset(app.applicationNumber, this.assetForm.getRawValue()).subscribe({
      next: () => {
        this.assetForm.patchValue({ institutionName: '', countableValue: 0, exempt: false });
        this.refreshApplication(app.applicationNumber);
      },
      error: err => this.handleError(err)
    });
  }

  addExpense(): void {
    const app = this.application();
    if (!app || this.expenseForm.invalid) {
      this.expenseForm.markAllAsTouched();
      return;
    }
    this.errorMessage.set(null);
    this.intakeService.addExpense(app.applicationNumber, this.expenseForm.getRawValue()).subscribe({
      next: () => {
        this.expenseForm.patchValue({ monthlyAmount: 0 });
        this.refreshApplication(app.applicationNumber);
      },
      error: err => this.handleError(err)
    });
  }

  submitFinalApplication(): void {
    const app = this.application();
    if (!app || this.submitForm.invalid) {
      this.submitForm.markAllAsTouched();
      this.errorMessage.set('Accept the attestation and provide your electronic signature.');
      return;
    }
    this.errorMessage.set(null);
    this.intakeService.submitApplication(app.applicationNumber, this.submitForm.getRawValue()).subscribe({
      next: submitted => this.application.set(submitted),
      error: err => this.handleError(err)
    });
  }

  private refreshApplication(appNumber: string): void {
    this.intakeService.getApplication(appNumber).subscribe({
      next: updated => this.application.set(updated),
      error: err => this.handleError(err)
    });
  }

  private handleError(err: HttpErrorResponse): void {
    const problem = err.error as ProblemDetailResponse | undefined;
    this.errorMessage.set(problem?.detail || 'Request failed. Please verify the entered values.');
  }
}
