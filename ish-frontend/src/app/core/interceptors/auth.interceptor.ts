import { HttpInterceptorFn } from '@angular/common/http';

/**
 * Attaches JWT Bearer token from localStorage/sessionStorage to authenticated requests.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = localStorage.getItem('ish_access_token');
  if (token && !req.url.includes('/auth/login') && !req.url.includes('/auth/refresh')) {
    const authReq = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`
      }
    });
    return next(authReq);
  }
  return next(req);
};
