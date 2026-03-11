package com.tcs.intern.clientservice.dto;

import com.tcs.intern.clientservice.entity.Gender;
import jakarta.validation.constraints.*;
import lombok.*;

/**
 * DTO de actualización de Persona. Todos los campos son opcionales;
 * solo los campos no-nulos serán aplicados.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdatePersonDTO {

    @Size(min = 2, max = 100, message = "First name must be between 2 and 100 characters")
    private String firstName;

    @Size(min = 2, max = 100, message = "Last name must be between 2 and 100 characters")
    private String lastName;

    private Gender gender;

    @Min(value = 18, message = "Age must be at least 18")
    @Max(value = 120, message = "Age must not exceed 120")
    private Integer age;

    @Pattern(
        regexp = "^[A-Z0-9]{5,20}$",
        message = "Identification must contain only uppercase letters and digits (5-20 characters)"
    )
    private String identification;

    @Size(min = 5, max = 255, message = "Address must be between 5 and 255 characters")
    private String address;

    @Pattern(
        regexp = "^[0-9+\\-\\s]{7,15}$",
        message = "Phone must contain only digits, +, - or spaces (7-15 characters)"
    )
    private String phone;
}
