import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

export const roleGuard: CanActivateFn = (route, state) => {
  const router = inject(Router);
  const authService = inject(AuthService);

  if (!authService.isAuthenticated()) {
    router.navigate(['/auth/login'], { queryParams: { returnUrl: state.url } });
    return false;
  }

  const expectedRoles: string[] = route.data?.['roles'] || [];
  if (authService.hasAnyRole(expectedRoles)) {
    return true;
  }

  router.navigate(['/unauthorized']);
  return false;
};
