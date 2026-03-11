package com.tcs.intern.accountservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Lanzada cuando no hay saldo suficiente para un retiro.
 * HTTP 422 UNPROCESSABLE_ENTITY.
 */
public class InsufficientBalanceException extends BusinessException {

    public InsufficientBalanceException(String message) {
        super(message, "INSUFFICIENT_BALANCE", HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
