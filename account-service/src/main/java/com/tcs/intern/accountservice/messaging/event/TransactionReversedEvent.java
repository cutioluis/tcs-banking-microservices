package com.tcs.intern.accountservice.messaging.event;

import com.tcs.intern.accountservice.enums.TransactionType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Evento publicado cuando una transacción es revertida.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionReversedEvent {

    private UUID reversalTransactionId;
    private UUID originalTransactionId;
    private UUID accountId;
    private TransactionType reversalType;
    private BigDecimal amount;
    private BigDecimal balanceAfter;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
