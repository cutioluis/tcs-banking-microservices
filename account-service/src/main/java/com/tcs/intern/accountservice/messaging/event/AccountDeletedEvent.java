package com.tcs.intern.accountservice.messaging.event;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Evento publicado cuando se desactiva una cuenta.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountDeletedEvent {

    private UUID accountId;
    private UUID clientId;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
