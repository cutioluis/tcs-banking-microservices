package com.tcs.intern.clientservice.dto;

import com.tcs.intern.clientservice.entity.Gender;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO de respuesta para Persona. No expone datos sensibles.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PersonDTO {

    private UUID personId;
    private String firstName;
    private String lastName;
    private Gender gender;
    private Integer age;
    private String identification;
    private String address;
    private String phone;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
