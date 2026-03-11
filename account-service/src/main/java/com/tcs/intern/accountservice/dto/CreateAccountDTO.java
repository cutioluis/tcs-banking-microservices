package com.tcs.intern.accountservice.dto;

import com.tcs.intern.accountservice.enums.AccountStatus;
import com.tcs.intern.accountservice.enums.AccountType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO de entrada para crear una nueva cuenta.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateAccountDTO {

    @NotNull(message = "Client ID is required")
    private UUID clientId;

    @NotNull(message = "Account type is required")
    private AccountType accountType;

    @NotNull(message = "Initial balance is required")
    @DecimalMin(value = "0.00", message = "Initial balance cannot be negative")
    @DecimalMax(value = "999999999.99", message = "Initial balance is too large")
    private BigDecimal initialBalance;

    /** Status de la cuenta. Si no se especifica, se asume ACTIVE. */
    @Builder.Default
    private AccountStatus status = AccountStatus.ACTIVE;
}
