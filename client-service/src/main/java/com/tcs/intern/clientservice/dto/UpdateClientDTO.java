package com.tcs.intern.clientservice.dto;

import com.tcs.intern.clientservice.entity.ClientStatus;
import jakarta.validation.constraints.*;
import lombok.*;

/**
 * DTO de actualización de Cliente.
 * Solo los campos no-nulos serán aplicados.
 * Si se envía password, será re-encriptado con BCrypt.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateClientDTO {

    @Size(min = 8, max = 50, message = "Password must be between 8 and 50 characters")
    @Pattern(
            regexp = "^(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*]).*$",
            message = "Password must contain at least one uppercase letter, one digit and one special character (!@#$%^&*)"
    )
    private String password;

    private ClientStatus status;
}