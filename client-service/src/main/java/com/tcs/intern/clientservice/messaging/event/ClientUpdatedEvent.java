package com.tcs.intern.clientservice.messaging.event;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Evento publicado a RabbitMQ cuando se actualiza un cliente.
 * Routing key: {@code client.updated}
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientUpdatedEvent {

    private UUID clientId;
    private UUID personId;
    private String firstName;
    private String lastName;
    private String status;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
