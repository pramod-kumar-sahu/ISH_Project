package com.ish.verification.exception;

/**
 * Transient external clearinghouse exception handled by Resilience4j Retry & CircuitBreaker.
 */
public class ExternalProviderUnavailableException extends RuntimeException {

    public ExternalProviderUnavailableException(String message) {
        super(message);
    }
}
