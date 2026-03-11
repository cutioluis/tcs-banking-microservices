package com.tcs.intern.accountservice.messaging.event;

import com.tcs.intern.accountservice.enums.AccountStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Evento publicado cuando se actualiza el estado de una cuenta.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountUpdatedEvent {

    private UUID accountId;
    private UUID clientId;
    private AccountStatus status;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
