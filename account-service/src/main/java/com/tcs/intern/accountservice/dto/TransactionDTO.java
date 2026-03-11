package com.tcs.intern.accountservice.dto;

import com.tcs.intern.accountservice.enums.TransactionStatus;
import com.tcs.intern.accountservice.enums.TransactionType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO de respuesta para una Transacción.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionDTO {

    private UUID transactionId;
    private UUID accountId;
    private LocalDateTime transactionDate;
    private TransactionType transactionType;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private String description;
    private TransactionStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
