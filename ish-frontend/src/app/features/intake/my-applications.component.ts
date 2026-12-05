import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule, CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { IntakeService } from '../../core/services/intake.service';
import { ProblemDetailResponse } from '../../core/models/auth.models';
import { ApplicationResponse, ApplicationStatusResponse } from '../../core/models/intake.models';

@Component({
  selector: 'app-my-applications',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, DatePipe, CurrencyPipe],
  templateUrl: './my-applications.component.html'
})
export class MyApplicationsComponent implements OnInit {
  private readonly intakeService = inject(IntakeService);

  readonly applications = signal<ApplicationResponse[]>([]);
  readonly selectedStatus = signal<ApplicationStatusResponse | null>(null);
  readonly errorBanner = signal<string | null>(null);
  lookupNumber = '';

  ngOnInit(): void {
    this.loadMyApplications();
  }

  loadMyApplications(): void {
    this.intakeService.listMyApplications(0, 20).subscribe({
      next: res => this.applications.set(res.content),
      error: (err: HttpErrorResponse) => {
        const problem = err.error as ProblemDetailResponse | undefined;
        this.errorBanner.set(problem?.detail || 'Unable to load applications.');
      }
    });
  }

  trackApplication(appNumber?: string): void {
    const target = (appNumber ?? this.lookupNumber).trim();
    if (!target) {
      return;
    }
    this.errorBanner.set(null);
    this.intakeService.getApplicationStatus(target).subscribe({
      next: status => this.selectedStatus.set(status),
      error: (err: HttpErrorResponse) => {
        this.selectedStatus.set(null);
        const problem = err.error as ProblemDetailResponse | undefined;
        this.errorBanner.set(problem?.detail || `Application ${target} could not be loaded.`);
      }
    });
  }
}
