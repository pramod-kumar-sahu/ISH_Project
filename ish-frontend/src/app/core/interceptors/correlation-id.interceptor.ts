import { HttpInterceptorFn } from '@angular/common/http';

/**
 * Injects a unique X-Correlation-Id header into every outgoing HTTP request for end-to-end tracing.
 */
export const correlationIdInterceptor: HttpInterceptorFn = (req, next) => {
  const correlationId = crypto.randomUUID();
  const clonedRequest = req.clone({
    setHeaders: {
      'X-Correlation-Id': correlationId
    }
  });
  return next(clonedRequest);
};
