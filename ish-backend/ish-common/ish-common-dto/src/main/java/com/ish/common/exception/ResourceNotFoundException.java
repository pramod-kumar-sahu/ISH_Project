package com.ish.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an entity (Application, Case, Citizen, etc.) cannot be located.
 */
public class ResourceNotFoundException extends BaseApiException {

    public ResourceNotFoundException(String resourceName, String fieldName, Object fieldValue) {
        super(
            String.format("%s not found with %s: '%s'", resourceName, fieldName, fieldValue),
            HttpStatus.NOT_FOUND,
            "https://api.ish-benefits.gov/errors/resource-not-found"
        );
    }

    public ResourceNotFoundException(String message) {
        super(
            message,
            HttpStatus.NOT_FOUND,
            "https://api.ish-benefits.gov/errors/resource-not-found"
        );
    }
}
