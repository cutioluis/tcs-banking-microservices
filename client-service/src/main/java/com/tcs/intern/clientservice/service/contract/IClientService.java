package com.tcs.intern.clientservice.service.contract;

import com.tcs.intern.clientservice.dto.ClientDTO;
import com.tcs.intern.clientservice.dto.CreateClientDTO;
import com.tcs.intern.clientservice.dto.UpdateClientDTO;
import com.tcs.intern.clientservice.entity.ClientStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

/**
 * Contrato de servicio para la gestión de Clientes.
 *
 * @author TCS Intern
 * @version 1.0
 */
public interface IClientService {

    /**
     * Crea un nuevo cliente vinculado a una persona existente.
     * Encripta el password con BCrypt y publica {@code ClientCreatedEvent}.
     *
     * @param dto datos del cliente a crear
     * @return ClientDTO sin password
     */
    ClientDTO createClient(CreateClientDTO dto);

    /**
     * Obtiene un cliente por su ID.
     *
     * @param clientId UUID del cliente
     * @return ClientDTO sin password
     */
    ClientDTO getClient(UUID clientId);

    /**
     * Lista clientes con paginación, opcionalmente filtrados por estado.
     *
     * @param status   estado a filtrar (null = todos)
     * @param pageable configuración de paginación
     * @return página de ClientDTO sin passwords
     */
    Page<ClientDTO> getAllClients(ClientStatus status, Pageable pageable);

    /**
     * Actualiza los datos de un cliente existente.
     * Si se provee password, es re-encriptado. Publica {@code ClientUpdatedEvent}.
     *
     * @param clientId UUID del cliente a actualizar
     * @param dto      datos a actualizar
     * @return ClientDTO actualizado sin password
     */
    ClientDTO updateClient(UUID clientId, UpdateClientDTO dto);

    /**
     * Realiza un soft delete del cliente (cambia estado a INACTIVE).
     * Publica {@code ClientDeletedEvent}.
     *
     * @param clientId UUID del cliente a desactivar
     */
    void deleteClient(UUID clientId);
}
