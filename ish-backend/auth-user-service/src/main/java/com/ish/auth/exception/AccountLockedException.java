package com.ish.auth.exception;

import com.ish.common.exception.BaseApiException;
import org.springframework.http.HttpStatus;

/**
 * Thrown when an account is temporarily locked after repeated failed login attempts.
 */
public class AccountLockedException extends BaseApiException {

    public AccountLockedException(String message) {
        super(message, HttpStatus.LOCKED, "https://api.ish-benefits.gov/errors/account-locked");
    }
}
