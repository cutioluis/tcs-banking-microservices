package com.tcs.intern.clientservice.service;

import com.tcs.intern.clientservice.dto.CreatePersonDTO;
import com.tcs.intern.clientservice.dto.PersonDTO;
import com.tcs.intern.clientservice.dto.UpdatePersonDTO;
import com.tcs.intern.clientservice.entity.Gender;
import com.tcs.intern.clientservice.entity.Person;
import com.tcs.intern.clientservice.exception.ConflictException;
import com.tcs.intern.clientservice.exception.EntityNotFoundException;
import com.tcs.intern.clientservice.mapper.IPersonMapper;
import com.tcs.intern.clientservice.repository.PersonRepository;
import com.tcs.intern.clientservice.service.impl.PersonServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PersonServiceImpl — Unit Tests")
class PersonServiceImplTest {

    @Mock private PersonRepository personRepository;
    @Mock private IPersonMapper    personMapper;

    @InjectMocks
    private PersonServiceImpl personService;

    private UUID           personId;
    private Person         person;
    private PersonDTO      personDTO;
    private CreatePersonDTO createDTO;

    @BeforeEach
    void setUp() {
        personId  = UUID.randomUUID();

        person = Person.builder()
                .personId(personId)
                .firstName("John")
                .lastName("Doe")
                .gender(Gender.MALE)
                .age(30)
                .identification("ABC12345")
                .address("Main Street 123")
                .phone("+1 555-0100")
                .build();

        personDTO = PersonDTO.builder()
                .personId(personId)
                .firstName("John")
                .lastName("Doe")
                .gender(Gender.MALE)
                .age(30)
                .identification("ABC12345")
                .address("Main Street 123")
                .phone("+1 555-0100")
                .build();

        createDTO = CreatePersonDTO.builder()
                .firstName("John")
                .lastName("Doe")
                .gender(Gender.MALE)
                .age(30)
                .identification("ABC12345")
                .address("Main Street 123")
                .phone("+1 555-0100")
                .build();
    }

    // ─── createPerson ────────────────────────────────────────────────────────

    @Test
    @DisplayName("createPerson — should create and return PersonDTO")
    void createPerson_success() {
        when(personRepository.existsByIdentification("ABC12345")).thenReturn(false);
        when(personMapper.toEntity(createDTO)).thenReturn(person);
        when(personRepository.save(person)).thenReturn(person);
        when(personMapper.toDTO(person)).thenReturn(personDTO);

        PersonDTO result = personService.createPerson(createDTO);

        assertThat(result).isNotNull();
        assertThat(result.getPersonId()).isEqualTo(personId);
        assertThat(result.getFirstName()).isEqualTo("John");
        verify(personRepository).save(person);
    }

    @Test
    @DisplayName("createPerson — should throw ConflictException when identification exists")
    void createPerson_duplicateIdentification_throwsConflict() {
        when(personRepository.existsByIdentification("ABC12345")).thenReturn(true);

        assertThatThrownBy(() -> personService.createPerson(createDTO))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("ABC12345");

        verify(personRepository, never()).save(any());
    }

    // ─── getPerson ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("getPerson — should return PersonDTO when found")
    void getPerson_found() {
        when(personRepository.findById(personId)).thenReturn(Optional.of(person));
        when(personMapper.toDTO(person)).thenReturn(personDTO);

        PersonDTO result = personService.getPerson(personId);

        assertThat(result).isNotNull();
        assertThat(result.getPersonId()).isEqualTo(personId);
    }

    @Test
    @DisplayName("getPerson — should throw EntityNotFoundException when not found")
    void getPerson_notFound_throwsException() {
        when(personRepository.findById(personId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> personService.getPerson(personId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(personId.toString());
    }

    // ─── getAllPersons ────────────────────────────────────────────────────────

    @Test
    @DisplayName("getAllPersons — should return page of PersonDTO")
    void getAllPersons_returnPage() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Person> page = new PageImpl<>(List.of(person), pageable, 1);

        when(personRepository.findAll(pageable)).thenReturn(page);
        when(personMapper.toDTO(person)).thenReturn(personDTO);

        Page<PersonDTO> result = personService.getAllPersons(pageable);

        assertThat(result).isNotNull();
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getFirstName()).isEqualTo("John");
    }

    // ─── updatePerson ────────────────────────────────────────────────────────

    @Test
    @DisplayName("updatePerson — should update and return PersonDTO")
    void updatePerson_success() {
        UpdatePersonDTO updateDTO = UpdatePersonDTO.builder().firstName("Jane").build();

        when(personRepository.findById(personId)).thenReturn(Optional.of(person));
        doNothing().when(personMapper).updateEntityFromDTO(updateDTO, person);
        when(personRepository.save(person)).thenReturn(person);
        when(personMapper.toDTO(person)).thenReturn(personDTO);

        PersonDTO result = personService.updatePerson(personId, updateDTO);

        assertThat(result).isNotNull();
        verify(personMapper).updateEntityFromDTO(updateDTO, person);
        verify(personRepository).save(person);
    }

    @Test
    @DisplayName("updatePerson — should throw EntityNotFoundException when not found")
    void updatePerson_notFound_throwsException() {
        when(personRepository.findById(personId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> personService.updatePerson(personId, new UpdatePersonDTO()))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    @DisplayName("updatePerson — should throw ConflictException on duplicate identification")
    void updatePerson_duplicateIdentification_throwsConflict() {
        UpdatePersonDTO updateDTO = UpdatePersonDTO.builder().identification("XYZ99999").build();

        when(personRepository.findById(personId)).thenReturn(Optional.of(person));
        when(personRepository.existsByIdentification("XYZ99999")).thenReturn(true);

        assertThatThrownBy(() -> personService.updatePerson(personId, updateDTO))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("XYZ99999");
    }

    // ─── deletePerson ────────────────────────────────────────────────────────

    @Test
    @DisplayName("deletePerson — should delete when person exists")
    void deletePerson_success() {
        when(personRepository.existsById(personId)).thenReturn(true);
        doNothing().when(personRepository).deleteById(personId);

        assertThatCode(() -> personService.deletePerson(personId)).doesNotThrowAnyException();

        verify(personRepository).deleteById(personId);
    }

    @Test
    @DisplayName("deletePerson — should throw EntityNotFoundException when not found")
    void deletePerson_notFound_throwsException() {
        when(personRepository.existsById(personId)).thenReturn(false);

        assertThatThrownBy(() -> personService.deletePerson(personId))
                .isInstanceOf(EntityNotFoundException.class);

        verify(personRepository, never()).deleteById(any());
    }
}
