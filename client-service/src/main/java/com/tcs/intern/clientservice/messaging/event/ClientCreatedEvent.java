package com.tcs.intern.clientservice.messaging.event;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Evento publicado a RabbitMQ cuando se crea un nuevo cliente.
 * Routing key: {@code client.created}
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientCreatedEvent {

    private UUID clientId;
    private UUID personId;
    private String firstName;
    private String lastName;
    private String status;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
