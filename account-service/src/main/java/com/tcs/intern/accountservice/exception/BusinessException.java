package com.tcs.intern.accountservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Excepción base para todas las excepciones de negocio del account-service.
 *
 * @author TCS Intern
 * @version 1.0
 */
public abstract class BusinessException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus httpStatus;

    protected BusinessException(String message, String errorCode, HttpStatus httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
