package com.tcs.intern.clientservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Clase base para todas las excepciones de negocio del microservicio.
 * Encapsula el código de error y el status HTTP correspondiente.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Getter
public abstract class BusinessException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus httpStatus;

    /**
     * @param message    mensaje descriptivo del error
     * @param errorCode  código identificador del error (ej. "ENTITY_NOT_FOUND")
     * @param httpStatus código HTTP a retornar al cliente
     */
    protected BusinessException(String message, String errorCode, HttpStatus httpStatus) {
        super(message);
        this.errorCode  = errorCode;
        this.httpStatus = httpStatus;
    }
}
