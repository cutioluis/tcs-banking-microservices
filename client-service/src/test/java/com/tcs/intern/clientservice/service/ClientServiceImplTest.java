package com.tcs.intern.clientservice.service;

import com.tcs.intern.clientservice.dto.ClientDTO;
import com.tcs.intern.clientservice.dto.CreateClientDTO;
import com.tcs.intern.clientservice.dto.UpdateClientDTO;
import com.tcs.intern.clientservice.entity.Client;
import com.tcs.intern.clientservice.entity.ClientStatus;
import com.tcs.intern.clientservice.entity.Gender;
import com.tcs.intern.clientservice.entity.Person;
import com.tcs.intern.clientservice.exception.ConflictException;
import com.tcs.intern.clientservice.exception.EntityNotFoundException;
import com.tcs.intern.clientservice.mapper.IClientMapper;
import com.tcs.intern.clientservice.messaging.event.ClientCreatedEvent;
import com.tcs.intern.clientservice.messaging.event.ClientDeletedEvent;
import com.tcs.intern.clientservice.messaging.event.ClientUpdatedEvent;
import com.tcs.intern.clientservice.messaging.publisher.ClientEventPublisher;
import com.tcs.intern.clientservice.repository.ClientRepository;
import com.tcs.intern.clientservice.repository.PersonRepository;
import com.tcs.intern.clientservice.service.impl.ClientServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ClientServiceImpl — Unit Tests")
class ClientServiceImplTest {

    @Mock private ClientRepository      clientRepository;
    @Mock private PersonRepository      personRepository;
    @Mock private IClientMapper         clientMapper;
    @Mock private BCryptPasswordEncoder passwordEncoder;
    @Mock private ClientEventPublisher  eventPublisher;

    @InjectMocks
    private ClientServiceImpl clientService;

    private UUID             clientId;
    private UUID             personId;
    private Person           person;
    private Client           client;
    private ClientDTO        clientDTO;
    private CreateClientDTO  createDTO;

    @BeforeEach
    void setUp() {
        clientId = UUID.randomUUID();
        personId = UUID.randomUUID();

        person = Person.builder()
                .personId(personId)
                .firstName("Jane")
                .lastName("Doe")
                .gender(Gender.FEMALE)
                .age(28)
                .identification("XYZ12345")
                .address("Second Avenue 456")
                .phone("+1 555-0200")
                .build();

        client = Client.builder()
                .clientId(clientId)
                .person(person)
                .clientNumber("CLI-00000001")
                .password("$2a$10$encodedHash")
                .status(ClientStatus.ACTIVE)
                .build();

        clientDTO = ClientDTO.builder()
                .clientId(clientId)
                .personId(personId)
                .clientNumber("CLI-00000001")
                .status(ClientStatus.ACTIVE)
                .build();

        createDTO = CreateClientDTO.builder()
                .personId(personId)
                .password("Passw0rd!")
                .build();
    }

    // ─── createClient ────────────────────────────────────────────────────────

    @Test
    @DisplayName("createClient — should create client, encode password and publish event")
    void createClient_success() {
        when(personRepository.findById(personId)).thenReturn(Optional.of(person));
        when(clientRepository.existsByPersonPersonId(personId)).thenReturn(false);
        when(clientRepository.existsByClientNumber(anyString())).thenReturn(false);
        when(passwordEncoder.encode("Passw0rd!")).thenReturn("$2a$10$encodedHash");
        when(clientRepository.save(any(Client.class))).thenReturn(client);
        when(clientMapper.toDTO(client)).thenReturn(clientDTO);

        ClientDTO result = clientService.createClient(createDTO);

        assertThat(result).isNotNull();
        assertThat(result.getClientId()).isEqualTo(clientId);
        verify(passwordEncoder).encode("Passw0rd!");
        verify(eventPublisher).publishClientCreated(any(ClientCreatedEvent.class));
    }

    @Test
    @DisplayName("createClient — should throw EntityNotFoundException when person not found")
    void createClient_personNotFound() {
        when(personRepository.findById(personId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clientService.createClient(createDTO))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(personId.toString());

        verify(clientRepository, never()).save(any());
        verify(eventPublisher, never()).publishClientCreated(any());
    }

    @Test
    @DisplayName("createClient — should throw ConflictException when person already has a client")
    void createClient_personAlreadyHasClient() {
        when(personRepository.findById(personId)).thenReturn(Optional.of(person));
        when(clientRepository.existsByPersonPersonId(personId)).thenReturn(true);

        assertThatThrownBy(() -> clientService.createClient(createDTO))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining(personId.toString());

        verify(clientRepository, never()).save(any());
    }

    @Test
    @DisplayName("createClient — clientNumber should be unique (retry logic)")
    void createClient_clientNumberRetry() {
        when(personRepository.findById(personId)).thenReturn(Optional.of(person));
        when(clientRepository.existsByPersonPersonId(personId)).thenReturn(false);
        // Primer intento colisiona, segundo es libre
        when(clientRepository.existsByClientNumber(anyString()))
                .thenReturn(true)
                .thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$hash");
        when(clientRepository.save(any(Client.class))).thenReturn(client);
        when(clientMapper.toDTO(client)).thenReturn(clientDTO);

        ClientDTO result = clientService.createClient(createDTO);

        assertThat(result).isNotNull();
        // existsByClientNumber fue llamado al menos 2 veces por el retry
        verify(clientRepository, atLeast(2)).existsByClientNumber(anyString());
    }

    // ─── getClient ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("getClient — should return ClientDTO when found")
    void getClient_found() {
        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(clientMapper.toDTO(client)).thenReturn(clientDTO);

        ClientDTO result = clientService.getClient(clientId);

        assertThat(result).isNotNull();
        assertThat(result.getClientId()).isEqualTo(clientId);
    }

    @Test
    @DisplayName("getClient — should throw EntityNotFoundException when not found")
    void getClient_notFound() {
        when(clientRepository.findById(clientId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clientService.getClient(clientId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(clientId.toString());
    }

    // ─── getAllClients ────────────────────────────────────────────────────────

    @Test
    @DisplayName("getAllClients — should return all clients when status is null")
    void getAllClients_noFilter() {
        var pageable = PageRequest.of(0, 10);
        Page<Client> page = new PageImpl<>(List.of(client), pageable, 1);

        when(clientRepository.findAll(pageable)).thenReturn(page);
        when(clientMapper.toDTO(client)).thenReturn(clientDTO);

        Page<ClientDTO> result = clientService.getAllClients(null, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(clientRepository, never()).findByStatus(any(), any());
    }

    @Test
    @DisplayName("getAllClients — should filter by status when provided")
    void getAllClients_withStatusFilter() {
        var pageable = PageRequest.of(0, 10);
        Page<Client> page = new PageImpl<>(List.of(client), pageable, 1);

        when(clientRepository.findByStatus(ClientStatus.ACTIVE, pageable)).thenReturn(page);
        when(clientMapper.toDTO(client)).thenReturn(clientDTO);

        Page<ClientDTO> result = clientService.getAllClients(ClientStatus.ACTIVE, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(clientRepository).findByStatus(ClientStatus.ACTIVE, pageable);
        verify(clientRepository, never()).findAll(pageable);
    }

    // ─── updateClient ────────────────────────────────────────────────────────

    @Test
    @DisplayName("updateClient — should update status and publish event")
    void updateClient_statusUpdate() {
        UpdateClientDTO updateDTO = UpdateClientDTO.builder().status(ClientStatus.BLOCKED).build();

        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(clientRepository.save(client)).thenReturn(client);
        when(clientMapper.toDTO(client)).thenReturn(clientDTO);

        clientService.updateClient(clientId, updateDTO);

        assertThat(client.getStatus()).isEqualTo(ClientStatus.BLOCKED);
        verify(eventPublisher).publishClientUpdated(any(ClientUpdatedEvent.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    @DisplayName("updateClient — should re-encode password when provided")
    void updateClient_passwordChange() {
        UpdateClientDTO updateDTO = UpdateClientDTO.builder().password("NewPassw0rd!").build();

        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(passwordEncoder.encode("NewPassw0rd!")).thenReturn("$2a$10$newHash");
        when(clientRepository.save(client)).thenReturn(client);
        when(clientMapper.toDTO(client)).thenReturn(clientDTO);

        clientService.updateClient(clientId, updateDTO);

        verify(passwordEncoder).encode("NewPassw0rd!");
        assertThat(client.getPassword()).isEqualTo("$2a$10$newHash");
        verify(eventPublisher).publishClientUpdated(any(ClientUpdatedEvent.class));
    }

    @Test
    @DisplayName("updateClient — should throw EntityNotFoundException when not found")
    void updateClient_notFound() {
        when(clientRepository.findById(clientId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clientService.updateClient(clientId, new UpdateClientDTO()))
                .isInstanceOf(EntityNotFoundException.class);
    }

    // ─── deleteClient ────────────────────────────────────────────────────────

    @Test
    @DisplayName("deleteClient — should set status INACTIVE and publish event (soft delete)")
    void deleteClient_softDelete() {
        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(clientRepository.save(client)).thenReturn(client);

        clientService.deleteClient(clientId);

        assertThat(client.getStatus()).isEqualTo(ClientStatus.INACTIVE);

        ArgumentCaptor<ClientDeletedEvent> captor = ArgumentCaptor.forClass(ClientDeletedEvent.class);
        verify(eventPublisher).publishClientDeleted(captor.capture());
        assertThat(captor.getValue().getClientId()).isEqualTo(clientId);
        assertThat(captor.getValue().getPersonId()).isEqualTo(personId);
    }

    @Test
    @DisplayName("deleteClient — should throw EntityNotFoundException when not found")
    void deleteClient_notFound() {
        when(clientRepository.findById(clientId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clientService.deleteClient(clientId))
                .isInstanceOf(EntityNotFoundException.class);

        verify(clientRepository, never()).save(any());
        verify(eventPublisher, never()).publishClientDeleted(any());
    }
}
