package com.tcs.intern.clientservice.repository;

import com.tcs.intern.clientservice.entity.Client;
import com.tcs.intern.clientservice.entity.ClientStatus;
import com.tcs.intern.clientservice.entity.Gender;
import com.tcs.intern.clientservice.entity.Person;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("ClientRepository — Integration Tests")
class ClientRepositoryTest {

    @Autowired private TestEntityManager entityManager;
    @Autowired private ClientRepository  clientRepository;

    private Person person;
    private Client client;

    @BeforeEach
    void setUp() {
        person = entityManager.persistAndFlush(Person.builder()
                .firstName("Jane")
                .lastName("Doe")
                .gender(Gender.FEMALE)
                .age(28)
                .identification("XYZ12345")
                .address("Second Avenue 456")
                .phone("+1 555-0200")
                .build());

        client = Client.builder()
                .person(person)
                .clientNumber("CLI-00000001")
                .password("$2a$10$encodedHash")
                .status(ClientStatus.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("save — should persist client with generated UUID")
    void save_generatesId() {
        Client saved = clientRepository.saveAndFlush(client);
        entityManager.refresh(saved);

        assertThat(saved.getClientId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(ClientStatus.ACTIVE);
    }

    @Test
    @DisplayName("findByStatus — should return only ACTIVE clients")
    void findByStatus_active() {
        entityManager.persistAndFlush(client);

        Client inactiveClient = Client.builder()
                .person(entityManager.persistAndFlush(Person.builder()
                        .firstName("Bob").lastName("Smith").gender(Gender.MALE)
                        .age(35).identification("BOB54321").address("Third St 789").phone("+1 555-0300")
                        .build()))
                .clientNumber("CLI-00000002")
                .password("$2a$10$hash2")
                .status(ClientStatus.INACTIVE)
                .build();
        entityManager.persistAndFlush(inactiveClient);

        Page<Client> result = clientRepository.findByStatus(ClientStatus.ACTIVE, PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getClientNumber()).isEqualTo("CLI-00000001");
    }

    @Test
    @DisplayName("existsByPersonPersonId — should return true when person has a client")
    void existsByPersonPersonId_true() {
        entityManager.persistAndFlush(client);

        assertThat(clientRepository.existsByPersonPersonId(person.getPersonId())).isTrue();
    }

    @Test
    @DisplayName("existsByPersonPersonId — should return false when no client for person")
    void existsByPersonPersonId_false() {
        assertThat(clientRepository.existsByPersonPersonId(person.getPersonId())).isFalse();
    }

    @Test
    @DisplayName("existsByClientNumber — should return true when number is taken")
    void existsByClientNumber_true() {
        entityManager.persistAndFlush(client);

        assertThat(clientRepository.existsByClientNumber("CLI-00000001")).isTrue();
    }

    @Test
    @DisplayName("existsByClientNumber — should return false when number is free")
    void existsByClientNumber_false() {
        assertThat(clientRepository.existsByClientNumber("CLI-99999999")).isFalse();
    }

    @Test
    @DisplayName("findByPersonPersonId — should return client for given person")
    void findByPersonPersonId_found() {
        entityManager.persistAndFlush(client);

        Optional<Client> result = clientRepository.findByPersonPersonId(person.getPersonId());

        assertThat(result).isPresent();
        assertThat(result.get().getClientNumber()).isEqualTo("CLI-00000001");
    }
}
