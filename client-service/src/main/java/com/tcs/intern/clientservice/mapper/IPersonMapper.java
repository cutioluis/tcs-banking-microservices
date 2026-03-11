package com.tcs.intern.clientservice.mapper;

import com.tcs.intern.clientservice.dto.CreatePersonDTO;
import com.tcs.intern.clientservice.dto.PersonDTO;
import com.tcs.intern.clientservice.dto.UpdatePersonDTO;
import com.tcs.intern.clientservice.entity.Person;
import org.mapstruct.*;

import java.util.List;

/**
 * Mapper MapStruct para conversión entre {@link Person} y sus DTOs.
 * El componente es gestionado por Spring (componentModel = "spring").
 *
 * @author TCS Intern
 * @version 1.0
 */
@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface IPersonMapper {

    /**
     * Convierte una entidad Person a PersonDTO.
     *
     * @param person entidad a convertir
     * @return DTO con los datos de la persona
     */
    PersonDTO toDTO(Person person);

    /**
     * Convierte una lista de entidades Person a lista de PersonDTO.
     *
     * @param persons lista de entidades
     * @return lista de DTOs
     */
    List<PersonDTO> toDTOList(List<Person> persons);

    /**
     * Convierte un CreatePersonDTO a entidad Person.
     * Los campos de auditoría (createdAt, updatedAt) y el ID son ignorados.
     *
     * @param dto DTO de creación
     * @return entidad Person sin persistir
     */
    @Mapping(target = "personId",  ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "client",    ignore = true)
    Person toEntity(CreatePersonDTO dto);

    /**
     * Aplica los campos no-nulos de un UpdatePersonDTO sobre una entidad Person existente.
     * Útil para actualizaciones parciales (PATCH-style).
     *
     * @param dto    DTO con los nuevos valores
     * @param person entidad existente a actualizar
     */
    @Mapping(target = "personId",  ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "client",    ignore = true)
    void updateEntityFromDTO(UpdatePersonDTO dto, @MappingTarget Person person);
}
