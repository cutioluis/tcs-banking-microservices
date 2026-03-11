package com.tcs.intern.accountservice.messaging.event;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Evento recibido desde client-service cuando un cliente es eliminado.
 * Se usa para marcar las cuentas del cliente como INACTIVE.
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
