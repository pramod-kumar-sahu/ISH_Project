package com.ish.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an exact duplicate application, SSN, or active case is detected.
 */
public class DuplicateEntityException extends BaseApiException {

    public DuplicateEntityException(String message) {
        super(
            message,
            HttpStatus.CONFLICT,
            "https://api.ish-benefits.gov/errors/duplicate-entity"
        );
    }
}
