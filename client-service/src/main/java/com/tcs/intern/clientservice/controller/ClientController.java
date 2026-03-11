package com.tcs.intern.clientservice.controller;

import com.tcs.intern.clientservice.dto.ClientDTO;
import com.tcs.intern.clientservice.dto.CreateClientDTO;
import com.tcs.intern.clientservice.dto.UpdateClientDTO;
import com.tcs.intern.clientservice.entity.ClientStatus;
import com.tcs.intern.clientservice.service.contract.IClientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Controlador REST para la gestión de Clientes.
 * Expone los endpoints CRUD bajo {@code /api/v1/clients}.
 * Las respuestas nunca incluyen el campo password.
 *
 * @author TCS Intern
 * @version 1.0
 */
@RestController
@RequestMapping("/api/v1/clients")
@RequiredArgsConstructor
@Slf4j
public class ClientController {

    private final IClientService clientService;

    /**
     * Crea un nuevo cliente vinculado a una persona existente.
     *
     * @param dto datos del cliente (personId + password con política fuerte)
     * @return ClientDTO sin password — HTTP 201 CREATED
     */
    @PostMapping
    public ResponseEntity<ClientDTO> createClient(@Valid @RequestBody CreateClientDTO dto) {
        log.info("POST /api/v1/clients — personId={}", dto.getPersonId());
        ClientDTO created = clientService.createClient(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * Lista todos los clientes con paginación, opcionalmente filtrados por estado.
     * Query params: {@code ?page=0&size=10&status=ACTIVE}
     *
     * @param status   filtro de estado opcional (ACTIVE, INACTIVE, BLOCKED)
     * @param pageable configuración de paginación
     * @return página de ClientDTO sin passwords — HTTP 200 OK
     */
    @GetMapping
    public ResponseEntity<Page<ClientDTO>> getAllClients(
            @RequestParam(required = false) ClientStatus status,
            @PageableDefault(size = 10) Pageable pageable) {
        log.info("GET /api/v1/clients — status={}, page={}", status, pageable.getPageNumber());
        return ResponseEntity.ok(clientService.getAllClients(status, pageable));
    }

    /**
     * Obtiene un cliente por su ID.
     *
     * @param clientId UUID del cliente
     * @return ClientDTO sin password — HTTP 200 OK, o 404 si no existe
     */
    @GetMapping("/{clientId}")
    public ResponseEntity<ClientDTO> getClient(@PathVariable UUID clientId) {
        log.info("GET /api/v1/clients/{}", clientId);
        return ResponseEntity.ok(clientService.getClient(clientId));
    }

    /**
     * Actualiza los datos de un cliente existente.
     * Si se envía password, será re-encriptado con BCrypt.
     *
     * @param clientId UUID del cliente a actualizar
     * @param dto      campos a actualizar
     * @return ClientDTO actualizado sin password — HTTP 200 OK, o 404 si no existe
     */
    @PutMapping("/{clientId}")
    public ResponseEntity<ClientDTO> updateClient(
            @PathVariable UUID clientId,
            @Valid @RequestBody UpdateClientDTO dto) {
        log.info("PUT /api/v1/clients/{}", clientId);
        return ResponseEntity.ok(clientService.updateClient(clientId, dto));
    }

    /**
     * Realiza soft delete del cliente (estado → INACTIVE).
     * No elimina físicamente el registro.
     *
     * @param clientId UUID del cliente a desactivar
     * @return HTTP 204 NO CONTENT, o 404 si no existe
     */
    @DeleteMapping("/{clientId}")
    public ResponseEntity<Void> deleteClient(@PathVariable UUID clientId) {
        log.info("DELETE /api/v1/clients/{}", clientId);
        clientService.deleteClient(clientId);
        return ResponseEntity.noContent().build();
    }
}
