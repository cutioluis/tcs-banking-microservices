package com.tcs.intern.accountservice.messaging.event;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Evento recibido desde client-service cuando un cliente es actualizado.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientUpdatedEvent {

    private UUID clientId;
    private UUID personId;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
