package com.ish.auth.exception;

import com.ish.common.exception.BaseApiException;
import org.springframework.http.HttpStatus;

/**
 * Thrown when a JWT access or refresh token is invalid, expired, or revoked.
 */
public class TokenValidationException extends BaseApiException {

    public TokenValidationException(String message) {
        super(message, HttpStatus.UNAUTHORIZED, "https://api.ish-benefits.gov/errors/invalid-token");
    }
}
