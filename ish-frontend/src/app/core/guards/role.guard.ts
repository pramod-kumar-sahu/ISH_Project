import { inject } from '@angular/core';
import { Router, CanActivateFn } from '@angular/router';

export const roleGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);
  const expectedRoles: string[] = route.data?.['roles'] || [];
  const userRolesJson = localStorage.getItem('ish_user_roles');
  const userRoles: string[] = userRolesJson ? JSON.parse(userRolesJson) : [];

  const hasRequiredRole = expectedRoles.some(role => userRoles.includes(role));
  if (hasRequiredRole) {
    return true;
  }

  router.navigate(['/unauthorized']);
  return false;
};
