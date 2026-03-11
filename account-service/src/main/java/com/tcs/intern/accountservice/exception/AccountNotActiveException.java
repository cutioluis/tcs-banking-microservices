package com.tcs.intern.accountservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Lanzada cuando se intenta operar sobre una cuenta FROZEN o INACTIVE.
 * HTTP 409 CONFLICT.
 */
public class AccountNotActiveException extends BusinessException {

    public AccountNotActiveException(String message) {
        super(message, "ACCOUNT_NOT_ACTIVE", HttpStatus.CONFLICT);
    }
}
