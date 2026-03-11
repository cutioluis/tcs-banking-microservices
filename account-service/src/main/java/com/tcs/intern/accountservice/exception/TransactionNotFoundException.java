package com.tcs.intern.accountservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Lanzada cuando no se encuentra una transacción.
 * HTTP 404 NOT_FOUND.
 */
public class TransactionNotFoundException extends BusinessException {

    public TransactionNotFoundException(String message) {
        super(message, "TRANSACTION_NOT_FOUND", HttpStatus.NOT_FOUND);
    }
}
