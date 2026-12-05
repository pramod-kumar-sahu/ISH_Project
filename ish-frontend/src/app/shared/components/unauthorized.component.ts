import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-unauthorized',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div class="max-w-lg mx-auto bg-white rounded-xl shadow-sm border border-red-200 p-8 text-center">
      <div class="w-12 h-12 rounded-full bg-red-100 text-red-700 flex items-center justify-center mx-auto mb-4 font-bold text-lg">
        403
      </div>
      <h2 class="text-xl font-semibold text-slate-900">Access Denied</h2>
      <p class="mt-2 text-sm text-slate-600">
        Your current role does not have permission to view this section.
      </p>
      <div class="mt-6">
        <a routerLink="/portal"
           class="inline-flex items-center px-4 py-2 rounded-lg bg-gov-blue text-white text-sm font-medium hover:bg-brand-800 transition">
          Return to Portal
        </a>
      </div>
    </div>
  `
})
export class UnauthorizedComponent {}
