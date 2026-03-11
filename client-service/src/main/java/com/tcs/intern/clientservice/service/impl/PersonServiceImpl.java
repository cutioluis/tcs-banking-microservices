package com.tcs.intern.clientservice.service.impl;

import com.tcs.intern.clientservice.constant.MessageConstants;
import com.tcs.intern.clientservice.dto.CreatePersonDTO;
import com.tcs.intern.clientservice.dto.PersonDTO;
import com.tcs.intern.clientservice.dto.UpdatePersonDTO;
import com.tcs.intern.clientservice.entity.Person;
import com.tcs.intern.clientservice.exception.ConflictException;
import com.tcs.intern.clientservice.exception.EntityNotFoundException;
import com.tcs.intern.clientservice.mapper.IPersonMapper;
import com.tcs.intern.clientservice.repository.PersonRepository;
import com.tcs.intern.clientservice.service.contract.IPersonService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Implementación de {@link IPersonService} con lógica de negocio para Personas.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class PersonServiceImpl implements IPersonService {

    private final PersonRepository personRepository;
    private final IPersonMapper personMapper;

    /**
     * {@inheritDoc}
     *
     * @throws ConflictException si la identificación ya está registrada
     */
    @Override
    public PersonDTO createPerson(CreatePersonDTO dto) {
        log.info("Creating person with identification: {}", dto.getIdentification());

        if (personRepository.existsByIdentification(dto.getIdentification())) {
            throw new ConflictException(
                String.format(MessageConstants.PERSON_ID_ALREADY_EXISTS, dto.getIdentification())
            );
        }

        Person person = personMapper.toEntity(dto);
        Person saved  = personRepository.save(person);

        log.debug("Person created with id: {}", saved.getPersonId());
        return personMapper.toDTO(saved);
    }

    /**
     * {@inheritDoc}
     *
     * @throws EntityNotFoundException si la persona no existe
     */
    @Override
    @Transactional(readOnly = true)
    public PersonDTO getPerson(UUID personId) {
        log.debug("Fetching person with id: {}", personId);

        return personRepository.findById(personId)
                .map(personMapper::toDTO)
                .orElseThrow(() -> new EntityNotFoundException(
                    String.format(MessageConstants.PERSON_NOT_FOUND, personId)
                ));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public Page<PersonDTO> getAllPersons(Pageable pageable) {
        log.debug("Fetching all persons — page: {}, size: {}", pageable.getPageNumber(), pageable.getPageSize());
        return personRepository.findAll(pageable).map(personMapper::toDTO);
    }

    /**
     * {@inheritDoc}
     *
     * @throws EntityNotFoundException si la persona no existe
     * @throws ConflictException       si la nueva identificación ya está en uso por otra persona
     */
    @Override
    public PersonDTO updatePerson(UUID personId, UpdatePersonDTO dto) {
        log.info("Updating person with id: {}", personId);

        Person person = personRepository.findById(personId)
                .orElseThrow(() -> new EntityNotFoundException(
                    String.format(MessageConstants.PERSON_NOT_FOUND, personId)
                ));

        // Validar unicidad de identification solo si se está cambiando
        if (dto.getIdentification() != null
                && !dto.getIdentification().equals(person.getIdentification())
                && personRepository.existsByIdentification(dto.getIdentification())) {
            throw new ConflictException(
                String.format(MessageConstants.PERSON_ID_ALREADY_EXISTS, dto.getIdentification())
            );
        }

        personMapper.updateEntityFromDTO(dto, person);
        Person updated = personRepository.save(person);

        log.debug("Person updated with id: {}", updated.getPersonId());
        return personMapper.toDTO(updated);
    }

    /**
     * {@inheritDoc}
     *
     * @throws EntityNotFoundException si la persona no existe
     */
    @Override
    public void deletePerson(UUID personId) {
        log.info("Deleting person with id: {}", personId);

        if (!personRepository.existsById(personId)) {
            throw new EntityNotFoundException(
                String.format(MessageConstants.PERSON_NOT_FOUND, personId)
            );
        }

        personRepository.deleteById(personId);
        log.debug("Person deleted with id: {}", personId);
    }
}
