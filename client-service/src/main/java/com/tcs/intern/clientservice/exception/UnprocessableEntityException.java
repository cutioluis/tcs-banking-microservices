package com.tcs.intern.clientservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Excepción lanzada cuando los datos de la entidad son semánticamente inválidos.
 * Produce HTTP 422 UNPROCESSABLE ENTITY.
 */
public class UnprocessableEntityException extends BusinessException {

    public UnprocessableEntityException(String message) {
        super(message, "UNPROCESSABLE_ENTITY", HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
