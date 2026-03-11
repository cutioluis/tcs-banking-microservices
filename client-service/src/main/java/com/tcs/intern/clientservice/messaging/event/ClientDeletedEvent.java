package com.tcs.intern.clientservice.messaging.event;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Evento publicado a RabbitMQ cuando se elimina (desactiva) un cliente.
 * Routing key: {@code client.deleted}
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientDeletedEvent {

    private UUID clientId;
    private UUID personId;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
