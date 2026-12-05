package com.ish.common.exception;

import com.ish.common.dto.error.FieldErrorItem;
import com.ish.common.dto.error.ProblemDetailResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Centralized REST Exception Handler establishing the RFC 7807 error format foundation.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    @ExceptionHandler(BaseApiException.class)
    public ResponseEntity<ProblemDetailResponse> handleBaseApiException(BaseApiException ex, HttpServletRequest request) {
        String correlationId = resolveCorrelationId(request);
        log.warn("Domain exception handled [{}]: {}", ex.getClass().getSimpleName(), ex.getMessage());

        ProblemDetailResponse response = ProblemDetailResponse.builder()
                .type(ex.getErrorType())
                .title(ex.getStatus().getReasonPhrase())
                .status(ex.getStatus().value())
                .detail(ex.getMessage())
                .instance(request.getRequestURI())
                .timestamp(Instant.now())
                .correlationId(correlationId)
                .build();

        return new ResponseEntity<>(response, ex.getStatus());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetailResponse> handleValidationExceptions(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String correlationId = resolveCorrelationId(request);
        List<FieldErrorItem> fieldErrors = new ArrayList<>();

        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.add(FieldErrorItem.builder()
                    .field(fieldError.getField())
                    .rejectedValue(fieldError.getRejectedValue())
                    .message(fieldError.getDefaultMessage())
                    .build());
        }

        log.warn("Validation failed for URI: {} with {} errors", request.getRequestURI(), fieldErrors.size());

        ProblemDetailResponse response = ProblemDetailResponse.builder()
                .type("https://api.ish-benefits.gov/errors/validation-failed")
                .title("Validation Failed")
                .status(HttpStatus.BAD_REQUEST.value())
                .detail("Request payload contains " + fieldErrors.size() + " validation error(s).")
                .instance(request.getRequestURI())
                .timestamp(Instant.now())
                .correlationId(correlationId)
                .fieldErrors(fieldErrors)
                .build();

        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetailResponse> handleGenericException(Exception ex, HttpServletRequest request) {
        String correlationId = resolveCorrelationId(request);
        log.error("Unhandled internal server exception [Correlation ID: {}]: ", correlationId, ex);

        ProblemDetailResponse response = ProblemDetailResponse.builder()
                .type("https://api.ish-benefits.gov/errors/internal-server-error")
                .title("Internal Server Error")
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .detail("An unexpected error occurred. Please reference correlation ID: " + correlationId)
                .instance(request.getRequestURI())
                .timestamp(Instant.now())
                .correlationId(correlationId)
                .build();

        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private String resolveCorrelationId(HttpServletRequest request) {
        String correlationId = request.getHeader(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.trim().isEmpty()) {
            correlationId = MDC.get("correlationId");
        }
        if (correlationId == null || correlationId.trim().isEmpty()) {
            correlationId = UUID.randomUUID().toString();
        }
        return correlationId;
    }
}
