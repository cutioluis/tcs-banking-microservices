package com.tcs.intern.clientservice.mapper;

import com.tcs.intern.clientservice.dto.ClientDTO;
import com.tcs.intern.clientservice.entity.Client;
import org.mapstruct.*;

import java.util.List;

/**
 * Mapper MapStruct para conversión entre {@link Client} y sus DTOs.
 * El campo {@code password} es ignorado en todas las conversiones a DTO
 * para garantizar que nunca se exponga en respuestas HTTP.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Mapper(
    componentModel = "spring",
    uses = {IPersonMapper.class},
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface IClientMapper {

    /**
     * Convierte una entidad Client a ClientDTO.
     * Mapea el UUID de la persona desde la relación y los datos completos de Person.
     * El campo password es excluido explícitamente.
     *
     * @param client entidad a convertir
     * @return DTO sin password
     */
    @Mapping(target = "personId", source = "person.personId")
    @Mapping(target = "person",   source = "person")
    ClientDTO toDTO(Client client);

    /**
     * Convierte una lista de entidades Client a lista de ClientDTO.
     *
     * @param clients lista de entidades
     * @return lista de DTOs sin passwords
     */
    List<ClientDTO> toDTOList(List<Client> clients);
}
