package com.tcs.intern.accountservice.dto;

import com.tcs.intern.accountservice.enums.AccountStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

/**
 * DTO de entrada para actualizar una cuenta existente.
 * Solo se permite actualizar el estado de la cuenta.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateAccountDTO {

    @NotNull(message = "Status is required")
    private AccountStatus status;
}
