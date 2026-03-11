package com.tcs.intern.clientservice.repository;

import com.tcs.intern.clientservice.entity.Person;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repositorio JPA para la entidad {@link Person}.
 * Proporciona operaciones CRUD estándar y consultas personalizadas.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Repository
public interface PersonRepository extends JpaRepository<Person, UUID> {

    /**
     * Busca una persona por su número de identificación.
     *
     * @param identification número de identificación único
     * @return Optional con la persona si existe
     */
    Optional<Person> findByIdentification(String identification);

    /**
     * Verifica si ya existe una persona con el número de identificación dado.
     *
     * @param identification número de identificación a verificar
     * @return true si ya existe
     */
    boolean existsByIdentification(String identification);
}
