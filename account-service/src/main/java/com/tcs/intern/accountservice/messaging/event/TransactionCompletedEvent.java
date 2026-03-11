package com.tcs.intern.accountservice.messaging.event;

import com.tcs.intern.accountservice.enums.TransactionType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Evento publicado cuando una transacción se completa exitosamente.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionCompletedEvent {

    private UUID transactionId;
    private UUID accountId;
    private TransactionType transactionType;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private LocalDateTime transactionDate;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
