package com.tcs.intern.clientservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidad que representa una Persona en el sistema.
 * Almacena datos personales e información de contacto.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Entity
@Table(
    name = "persons",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_identification", columnNames = "identification")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "client")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Person {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "person_id", updatable = false, nullable = false)
    @EqualsAndHashCode.Include
    private UUID personId;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", nullable = false, length = 10)
    private Gender gender;

    @Column(name = "age", nullable = false)
    private Integer age;

    @Column(name = "identification", nullable = false, unique = true, length = 20)
    private String identification;

    @Column(name = "address", nullable = false, length = 255)
    private String address;

    @Column(name = "phone", nullable = false, length = 15)
    private String phone;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** Relación bidireccional con Client (mappedBy indica que Client es dueño).
     *  Solo PERSIST: eliminar una persona NO elimina automáticamente su cliente. */
    @OneToOne(mappedBy = "person", cascade = CascadeType.PERSIST, fetch = FetchType.LAZY)
    private Client client;
}
