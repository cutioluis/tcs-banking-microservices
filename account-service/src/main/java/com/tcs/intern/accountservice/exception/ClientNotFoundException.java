package com.tcs.intern.accountservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Lanzada cuando no se encuentra un cliente en el client-service.
 * HTTP 404 NOT_FOUND.
 */
public class ClientNotFoundException extends BusinessException {

    public ClientNotFoundException(String message) {
        super(message, "CLIENT_NOT_FOUND", HttpStatus.NOT_FOUND);
    }
}
