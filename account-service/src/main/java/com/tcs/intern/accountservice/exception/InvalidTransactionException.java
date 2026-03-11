package com.tcs.intern.accountservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Lanzada cuando una transacción es inválida (amount <= 0, estado incorrecto).
 * HTTP 400 BAD_REQUEST.
 */
public class InvalidTransactionException extends BusinessException {

    public InvalidTransactionException(String message) {
        super(message, "INVALID_TRANSACTION", HttpStatus.BAD_REQUEST);
    }
}
