package com.tcs.intern.clientservice.controller;

import com.tcs.intern.clientservice.dto.CreatePersonDTO;
import com.tcs.intern.clientservice.dto.PersonDTO;
import com.tcs.intern.clientservice.dto.UpdatePersonDTO;
import com.tcs.intern.clientservice.service.contract.IPersonService;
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
 * Controlador REST para la gestión de Personas.
 * Expone los endpoints CRUD bajo {@code /api/v1/persons}.
 *
 * @author TCS Intern
 * @version 1.0
 */
@RestController
@RequestMapping("/api/v1/persons")
@RequiredArgsConstructor
@Slf4j
public class PersonController {

    private final IPersonService personService;

    /**
     * Crea una nueva persona.
     *
     * @param dto datos de la persona validados por Bean Validation
     * @return PersonDTO con ID generado — HTTP 201 CREATED
     */
    @PostMapping
    public ResponseEntity<PersonDTO> createPerson(@Valid @RequestBody CreatePersonDTO dto) {
        log.info("POST /api/v1/persons");
        PersonDTO created = personService.createPerson(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * Lista todas las personas con paginación.
     * Query params: {@code ?page=0&size=10&sort=firstName,asc}
     *
     * @param pageable configuración de paginación inyectada por Spring
     * @return página de PersonDTO — HTTP 200 OK
     */
    @GetMapping
    public ResponseEntity<Page<PersonDTO>> getAllPersons(
            @PageableDefault(size = 10, sort = "firstName") Pageable pageable) {
        log.info("GET /api/v1/persons — page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(personService.getAllPersons(pageable));
    }

    /**
     * Obtiene una persona por su ID.
     *
     * @param personId UUID de la persona
     * @return PersonDTO — HTTP 200 OK, o 404 si no existe
     */
    @GetMapping("/{personId}")
    public ResponseEntity<PersonDTO> getPerson(@PathVariable UUID personId) {
        log.info("GET /api/v1/persons/{}", personId);
        return ResponseEntity.ok(personService.getPerson(personId));
    }

    /**
     * Actualiza los datos de una persona existente.
     *
     * @param personId UUID de la persona a actualizar
     * @param dto      campos a actualizar (solo los no-nulos son aplicados)
     * @return PersonDTO actualizado — HTTP 200 OK, o 404 si no existe
     */
    @PutMapping("/{personId}")
    public ResponseEntity<PersonDTO> updatePerson(
            @PathVariable UUID personId,
            @Valid @RequestBody UpdatePersonDTO dto) {
        log.info("PUT /api/v1/persons/{}", personId);
        return ResponseEntity.ok(personService.updatePerson(personId, dto));
    }

    /**
     * Elimina físicamente una persona del sistema.
     *
     * @param personId UUID de la persona a eliminar
     * @return HTTP 204 NO CONTENT, o 404 si no existe
     */
    @DeleteMapping("/{personId}")
    public ResponseEntity<Void> deletePerson(@PathVariable UUID personId) {
        log.info("DELETE /api/v1/persons/{}", personId);
        personService.deletePerson(personId);
        return ResponseEntity.noContent().build();
    }
}
