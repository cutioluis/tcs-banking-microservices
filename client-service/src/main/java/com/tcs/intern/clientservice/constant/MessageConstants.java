package com.tcs.intern.clientservice.constant;

/**
 * Constantes de mensajes de error y notificación para el microservicio.
 *
 * @author TCS Intern
 * @version 1.0
 */
public final class MessageConstants {

    private MessageConstants() { }

    // Personas
    public static final String PERSON_NOT_FOUND          = "Person not found with id: %s";
    public static final String PERSON_ID_ALREADY_EXISTS  = "Identification already registered: %s";
    public static final String PERSON_CREATION_SUCCESS   = "Person created successfully";
    public static final String PERSON_UPDATE_SUCCESS     = "Person updated successfully";
    public static final String PERSON_DELETE_SUCCESS     = "Person deleted successfully";

    // Clientes
    public static final String CLIENT_NOT_FOUND           = "Client not found with id: %s";
    public static final String CLIENT_ALREADY_EXISTS      = "A client already exists for person: %s";
    public static final String CLIENT_NUMBER_EXISTS       = "Client number already in use: %s";
    public static final String CLIENT_CREATION_SUCCESS    = "Client created successfully";
    public static final String CLIENT_UPDATE_SUCCESS      = "Client updated successfully";
    public static final String CLIENT_DELETE_SUCCESS      = "Client deactivated successfully";

    // alidaciones generales
    public static final String VALIDATION_ERROR          = "Validation failed";
    public static final String UNEXPECTED_ERROR          = "An unexpected error occurred";
}
