package com.tcs.intern.accountservice.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO del cliente obtenido via OpenFeign desde client-service.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientDTO {

    private UUID clientId;
    private UUID personId;
    private String clientNumber;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private PersonDTO person;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PersonDTO {
        private UUID personId;
        private String firstName;
        private String lastName;
        private String identification;
        private String phone;
        private String address;
    }
}
