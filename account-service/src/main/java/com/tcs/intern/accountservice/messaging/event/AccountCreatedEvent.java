package com.tcs.intern.accountservice.messaging.event;

import com.tcs.intern.accountservice.enums.AccountStatus;
import com.tcs.intern.accountservice.enums.AccountType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Evento publicado cuando se crea una cuenta nueva.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountCreatedEvent {

    private UUID accountId;
    private String accountNumber;
    private UUID clientId;
    private AccountType accountType;
    private BigDecimal initialBalance;
    private AccountStatus status;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
