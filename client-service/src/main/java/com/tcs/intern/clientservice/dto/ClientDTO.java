package com.tcs.intern.clientservice.dto;

import com.tcs.intern.clientservice.entity.ClientStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO de respuesta para Cliente.
 * No expone el campo password por seguridad.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientDTO {

    private UUID clientId;
    private UUID personId;
    private String clientNumber;
    private ClientStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** Datos de la persona asociada, incluidos en la respuesta. */
    private PersonDTO person;
}
