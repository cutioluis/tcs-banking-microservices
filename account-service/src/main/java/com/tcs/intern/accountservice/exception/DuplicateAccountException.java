package com.tcs.intern.accountservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Lanzada cuando ya existe una cuenta del mismo tipo para el cliente.
 * HTTP 409 CONFLICT.
 */
public class DuplicateAccountException extends BusinessException {

    public DuplicateAccountException(String message) {
        super(message, "DUPLICATE_ACCOUNT", HttpStatus.CONFLICT);
    }
}
