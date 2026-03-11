package com.tcs.intern.accountservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Lanzada cuando no se encuentra una cuenta bancaria.
 * HTTP 404 NOT_FOUND.
 */
public class AccountNotFoundException extends BusinessException {

    public AccountNotFoundException(String message) {
        super(message, "ACCOUNT_NOT_FOUND", HttpStatus.NOT_FOUND);
    }
}
