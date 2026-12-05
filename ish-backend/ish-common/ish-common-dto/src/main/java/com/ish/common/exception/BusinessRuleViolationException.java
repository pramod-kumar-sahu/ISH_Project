package com.ish.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a business rule invariant is violated (e.g. separation of duties, invalid status transition).
 */
public class BusinessRuleViolationException extends BaseApiException {

    public BusinessRuleViolationException(String message) {
        super(
            message,
            HttpStatus.UNPROCESSABLE_ENTITY,
            "https://api.ish-benefits.gov/errors/business-rule-violation"
        );
    }
}
