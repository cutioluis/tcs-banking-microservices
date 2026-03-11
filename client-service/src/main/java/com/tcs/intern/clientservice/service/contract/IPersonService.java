package com.tcs.intern.clientservice.service.contract;

import com.tcs.intern.clientservice.dto.CreatePersonDTO;
import com.tcs.intern.clientservice.dto.PersonDTO;
import com.tcs.intern.clientservice.dto.UpdatePersonDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

/**
 * Contrato de servicio para la gestión de Personas.
 *
 * @author TCS Intern
 * @version 1.0
 */
public interface IPersonService {

    /**
     * Crea una nueva persona en el sistema.
     *
     * @param dto datos de la persona a crear
     * @return PersonDTO con ID generado
     */
    PersonDTO createPerson(CreatePersonDTO dto);

    /**
     * Obtiene una persona por su ID.
     *
     * @param personId UUID de la persona
     * @return PersonDTO si existe
     */
    PersonDTO getPerson(UUID personId);

    /**
     * Lista todas las personas con paginación.
     *
     * @param pageable configuración de paginación y ordenamiento
     * @return página de PersonDTO
     */
    Page<PersonDTO> getAllPersons(Pageable pageable);

    /**
     * Actualiza los datos de una persona existente.
     *
     * @param personId UUID de la persona a actualizar
     * @param dto      datos a actualizar (campos no-nulos)
     * @return PersonDTO actualizado
     */
    PersonDTO updatePerson(UUID personId, UpdatePersonDTO dto);

    /**
     * Elimina físicamente una persona del sistema.
     *
     * @param personId UUID de la persona a eliminar
     */
    void deletePerson(UUID personId);
}
