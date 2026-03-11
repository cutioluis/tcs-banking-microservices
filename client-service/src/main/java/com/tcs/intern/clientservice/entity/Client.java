package com.tcs.intern.clientservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidad que representa un Cliente en el sistema.
 * Un Cliente extiende a una Persona mediante una relación OneToOne.
 * El password siempre se almacena encriptado con BCrypt.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Entity
@Table(
    name = "clients",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_client_person_id",   columnNames = "person_id"),
        @UniqueConstraint(name = "uq_client_number",      columnNames = "client_number")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"password", "person"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "client_id", updatable = false, nullable = false)
    @EqualsAndHashCode.Include
    private UUID clientId;

    /** FK hacia persons — dueño de la relación. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "person_id",
        nullable = false,
        unique = true,
        foreignKey = @ForeignKey(name = "fk_client_person")
    )
    private Person person;

    @Column(name = "client_number", nullable = false, unique = true, length = 20)
    private String clientNumber;

    /** Siempre almacenado como hash BCrypt — nunca texto plano. */
    @Column(name = "password", nullable = false, length = 255)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    @Builder.Default
    private ClientStatus status = ClientStatus.ACTIVE;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
