package com.tcs.intern.clientservice.repository;

import com.tcs.intern.clientservice.entity.Client;
import com.tcs.intern.clientservice.entity.ClientStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repositorio JPA para la entidad {@link Client}.
 * Proporciona operaciones CRUD estándar y consultas personalizadas.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Repository
public interface ClientRepository extends JpaRepository<Client, UUID> {

    /**
     * Lista clientes filtrados por estado con soporte de paginación.
     *
     * @param status   estado del cliente a filtrar
     * @param pageable configuración de paginación y ordenamiento
     * @return página de clientes con el estado indicado
     */
    Page<Client> findByStatus(ClientStatus status, Pageable pageable);

    /**
     * Busca un cliente por el ID de su persona asociada.
     *
     * @param personId UUID de la persona
     * @return Optional con el cliente si existe
     */
    Optional<Client> findByPersonPersonId(UUID personId);

    /**
     * Verifica si ya existe un cliente vinculado a la persona indicada.
     *
     * @param personId UUID de la persona
     * @return true si ya existe un cliente para esa persona
     */
    boolean existsByPersonPersonId(UUID personId);

    /**
     * Verifica si el número de cliente ya está en uso.
     *
     * @param clientNumber número de cliente a verificar
     * @return true si ya está registrado
     */
    boolean existsByClientNumber(String clientNumber);
}
