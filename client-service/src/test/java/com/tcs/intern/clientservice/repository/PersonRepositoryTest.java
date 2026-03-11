package com.tcs.intern.clientservice.repository;

import com.tcs.intern.clientservice.entity.Gender;
import com.tcs.intern.clientservice.entity.Person;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("PersonRepository — Integration Tests")
class PersonRepositoryTest {

    @Autowired private TestEntityManager entityManager;
    @Autowired private PersonRepository  personRepository;

    private Person person;

    @BeforeEach
    void setUp() {
        person = Person.builder()
                .firstName("John")
                .lastName("Doe")
                .gender(Gender.MALE)
                .age(30)
                .identification("ABC12345")
                .address("Main Street 123")
                .phone("+1 555-0100")
                .build();
    }

    @Test
    @DisplayName("findByIdentification — should return person when identification exists")
    void findByIdentification_found() {
        entityManager.persistAndFlush(person);

        Optional<Person> result = personRepository.findByIdentification("ABC12345");

        assertThat(result).isPresent();
        assertThat(result.get().getFirstName()).isEqualTo("John");
    }

    @Test
    @DisplayName("findByIdentification — should return empty when identification not found")
    void findByIdentification_notFound() {
        Optional<Person> result = personRepository.findByIdentification("NOTEXIST");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("existsByIdentification — should return true when identification exists")
    void existsByIdentification_true() {
        entityManager.persistAndFlush(person);

        assertThat(personRepository.existsByIdentification("ABC12345")).isTrue();
    }

    @Test
    @DisplayName("existsByIdentification — should return false when identification not found")
    void existsByIdentification_false() {
        assertThat(personRepository.existsByIdentification("NOTEXIST")).isFalse();
    }

    @Test
    @DisplayName("save — should persist person and generate UUID")
    void save_generatesId() {
        Person saved = personRepository.saveAndFlush(person);
        entityManager.refresh(saved);

        assertThat(saved.getPersonId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("delete — should remove person from database")
    void delete_removesRecord() {
        Person saved = entityManager.persistAndFlush(person);

        personRepository.deleteById(saved.getPersonId());
        entityManager.flush();

        assertThat(personRepository.findById(saved.getPersonId())).isEmpty();
    }
}
