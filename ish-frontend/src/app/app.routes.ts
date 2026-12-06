import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { roleGuard } from './core/guards/role.guard';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'portal',
    pathMatch: 'full'
  },
  {
    path: 'portal',
    loadComponent: () =>
      import('./features/portal/portal-home.component').then(m => m.PortalHomeComponent)
  },
  {
    path: 'auth/login',
    loadComponent: () =>
      import('./features/auth/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'auth/register',
    loadComponent: () =>
      import('./features/auth/register.component').then(m => m.RegisterComponent)
  },
  {
    path: 'applications',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/intake/my-applications.component').then(m => m.MyApplicationsComponent)
  },
  {
    path: 'intake/new',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/intake/intake-wizard.component').then(m => m.IntakeWizardComponent)
  },
  {
    path: 'verifications',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['ROLE_CASEWORKER', 'ROLE_SUPERVISOR', 'ROLE_QA_AUDITOR', 'ROLE_SYS_ADMIN'] },
    loadComponent: () =>
      import('./features/verification/verification-workbench.component').then(m => m.VerificationWorkbenchComponent)
  },
  {
    path: 'eligibility',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['ROLE_CASEWORKER', 'ROLE_SUPERVISOR', 'ROLE_POLICY_ADMIN', 'ROLE_SYS_ADMIN'] },
    loadComponent: () =>
      import('./features/eligibility/eligibility-workbench.component').then(m => m.EligibilityWorkbenchComponent)
  },
  {
    path: 'cases',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['ROLE_CASEWORKER', 'ROLE_SUPERVISOR', 'ROLE_QA_AUDITOR', 'ROLE_SYS_ADMIN'] },
    loadComponent: () =>
      import('./features/cases/case-workbench.component').then(m => m.CaseWorkbenchComponent)
  },
  {
    path: 'payments',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/payments/payment-workbench.component').then(m => m.PaymentWorkbenchComponent)
  },
  {
    path: 'documents',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/documents/document-workbench.component').then(m => m.DocumentWorkbenchComponent)
  },
  {
    path: 'lifecycle',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/lifecycle/lifecycle-workbench.component').then(m => m.LifecycleWorkbenchComponent)
  },
  {
    path: 'governance',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/governance/governance-workbench.component').then(m => m.GovernanceWorkbenchComponent)
  },
  {
    path: 'analytics',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['ROLE_SUPERVISOR', 'ROLE_POLICY_ADMIN', 'ROLE_FINANCE_OFFICER', 'ROLE_QA_AUDITOR', 'ROLE_SYS_ADMIN'] },
    loadComponent: () =>
      import('./features/analytics/analytics-dashboard.component').then(m => m.AnalyticsDashboardComponent)
  },
  {
    path: 'admin',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['ROLE_SYS_ADMIN', 'ROLE_SUPERVISOR'] },
    loadComponent: () =>
      import('./features/admin/admin-dashboard.component').then(m => m.AdminDashboardComponent)
  },
  {
    path: 'unauthorized',
    loadComponent: () =>
      import('./shared/components/unauthorized.component').then(m => m.UnauthorizedComponent)
  },
  {
    path: '**',
    redirectTo: 'portal'
  }
];
