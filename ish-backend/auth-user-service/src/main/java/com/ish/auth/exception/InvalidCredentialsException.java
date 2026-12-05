package com.ish.auth.exception;

import com.ish.common.exception.BaseApiException;
import org.springframework.http.HttpStatus;

/**
 * Thrown when user credentials are invalid or account is disabled.
 */
public class InvalidCredentialsException extends BaseApiException {

    public InvalidCredentialsException(String message) {
        super(message, HttpStatus.UNAUTHORIZED, "https://api.ish-benefits.gov/errors/invalid-credentials");
    }
}
