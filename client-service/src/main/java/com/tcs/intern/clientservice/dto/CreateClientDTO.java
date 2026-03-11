package com.tcs.intern.clientservice.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.UUID;

/**
 * DTO de creación de Cliente con validaciones Bean Validation.
 * La persona debe existir previamente en el sistema.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateClientDTO {

    @NotNull(message = "Person ID is required")
    private UUID personId;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 50, message = "Password must be between 8 and 50 characters")
    @Pattern(
            regexp = "^(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*]).*$",
            message = "Password must contain at least one uppercase letter, one digit and one special character (!@#$%^&*)"
    )
    private String password;
}