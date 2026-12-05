import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'portal',
    pathMatch: 'full'
  },
  {
    path: 'portal',
    loadComponent: () => import('./features/portal/portal-home.component').then(m => m.PortalHomeComponent)
  },
  {
    path: '**',
    redirectTo: ''
  }
];
