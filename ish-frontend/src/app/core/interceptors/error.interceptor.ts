import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';

/**
 * Intercepts HTTP errors, processes RFC 7807 problem details, and logs/dispatches notifications.
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401) {
        console.warn('Authentication expired or unauthorized. Redirecting to login.');
      } else if (error.status === 403) {
        console.error('Access denied. Insufficient RBAC privileges.');
      } else if (error.error && error.error.title) {
        console.error(`API Error [${error.status}]: ${error.error.title} - ${error.error.detail}`);
      }
      return throwError(() => error);
    })
  );
};
