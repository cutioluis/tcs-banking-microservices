package com.tcs.intern.clientservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Excepción lanzada cuando una entidad no es encontrada en la base de datos.
 * Produce HTTP 404 NOT FOUND.
 */
public class EntityNotFoundException extends BusinessException {

    public EntityNotFoundException(String message) {
        super(message, "ENTITY_NOT_FOUND", HttpStatus.NOT_FOUND);
    }
}
