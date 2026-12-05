package com.ish.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Root domain exception class for ISH microservices.
 */
@Getter
public abstract class BaseApiException extends RuntimeException {

    private final HttpStatus status;
    private final String errorType;

    public BaseApiException(String message, HttpStatus status, String errorType) {
        super(message);
        this.status = status;
        this.errorType = errorType;
    }

    public BaseApiException(String message, Throwable cause, HttpStatus status, String errorType) {
        super(message, cause);
        this.status = status;
        this.errorType = errorType;
    }
}
