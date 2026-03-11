package com.tcs.intern.accountservice.dto;

import com.tcs.intern.accountservice.enums.AccountStatus;
import com.tcs.intern.accountservice.enums.AccountType;
import com.tcs.intern.accountservice.enums.TransactionType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * DTO de respuesta para el reporte de estado de cuenta (RF-004).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountStatementDTO {

    private UUID reportId;
    private LocalDateTime generatedDate;
    private UUID clientId;
    private String clientName;
    private Period period;
    private List<AccountDetail> accounts;
    private BigDecimal totalBalance;
    private BigDecimal totalDeposits;
    private BigDecimal totalWithdrawals;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Period {
        private LocalDate startDate;
        private LocalDate endDate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AccountDetail {
        private UUID accountId;
        private String accountNumber;
        private AccountType accountType;
        private AccountStatus status;
        private BigDecimal initialBalance;
        private BigDecimal currentBalance;
        private List<TransactionDetail> transactions;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransactionDetail {
        private LocalDateTime transactionDate;
        private TransactionType transactionType;
        private BigDecimal amount;
        private BigDecimal balanceAfter;
        private String description;
    }
}
