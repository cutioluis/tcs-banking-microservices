package com.tcs.intern.clientservice.service.impl;

import com.tcs.intern.clientservice.constant.MessageConstants;
import com.tcs.intern.clientservice.dto.ClientDTO;
import com.tcs.intern.clientservice.dto.CreateClientDTO;
import com.tcs.intern.clientservice.dto.UpdateClientDTO;
import com.tcs.intern.clientservice.entity.Client;
import com.tcs.intern.clientservice.entity.ClientStatus;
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
import com.tcs.intern.clientservice.service.contract.IClientService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.UUID;

/**
 * Implementación de {@link IClientService} con lógica de negocio para Clientes.
 * Gestiona encriptación de passwords, generación de clientNumber,
 * soft delete y publicación de eventos a RabbitMQ.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class ClientServiceImpl implements IClientService {

    private final ClientRepository      clientRepository;
    private final PersonRepository      personRepository;
    private final IClientMapper         clientMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final ClientEventPublisher  eventPublisher;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /**
     * {@inheritDoc}
     *
     * @throws EntityNotFoundException si la persona no existe
     * @throws ConflictException       si ya existe un cliente para esa persona
     */
    @Override
    public ClientDTO createClient(CreateClientDTO dto) {
        log.info("Creating client for personId: {}", dto.getPersonId());

        Person person = personRepository.findById(dto.getPersonId())
                .orElseThrow(() -> new EntityNotFoundException(
                    String.format(MessageConstants.PERSON_NOT_FOUND, dto.getPersonId())
                ));

        if (clientRepository.existsByPersonPersonId(dto.getPersonId())) {
            throw new ConflictException(
                String.format(MessageConstants.CLIENT_ALREADY_EXISTS, dto.getPersonId())
            );
        }

        Client client = Client.builder()
                .person(person)
                .clientNumber(generateClientNumber())
                .password(passwordEncoder.encode(dto.getPassword()))
                .status(ClientStatus.ACTIVE)
                .build();

        Client saved = clientRepository.save(client);
        log.debug("Client created with id: {}", saved.getClientId());

        eventPublisher.publishClientCreated(ClientCreatedEvent.builder()
                .clientId(saved.getClientId())
                .personId(person.getPersonId())
                .firstName(person.getFirstName())
                .lastName(person.getLastName())
                .status(saved.getStatus().name())
                .build());

        return clientMapper.toDTO(saved);
    }

    /**
     * {@inheritDoc}
     *
     * @throws EntityNotFoundException si el cliente no existe
     */
    @Override
    @Transactional(readOnly = true)
    public ClientDTO getClient(UUID clientId) {
        log.debug("Fetching client with id: {}", clientId);

        return clientRepository.findById(clientId)
                .map(clientMapper::toDTO)
                .orElseThrow(() -> new EntityNotFoundException(
                    String.format(MessageConstants.CLIENT_NOT_FOUND, clientId)
                ));
    }

    /**
     * {@inheritDoc}
     * Si {@code status} es null se retornan todos los clientes sin filtrar.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<ClientDTO> getAllClients(ClientStatus status, Pageable pageable) {
        log.debug("Fetching all clients — status: {}, page: {}", status, pageable.getPageNumber());

        if (status != null) {
            return clientRepository.findByStatus(status, pageable).map(clientMapper::toDTO);
        }
        return clientRepository.findAll(pageable).map(clientMapper::toDTO);
    }

    /**
     * {@inheritDoc}
     *
     * @throws EntityNotFoundException si el cliente no existe
     */
    @Override
    public ClientDTO updateClient(UUID clientId, UpdateClientDTO dto) {
        log.info("Updating client with id: {}", clientId);

        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new EntityNotFoundException(
                    String.format(MessageConstants.CLIENT_NOT_FOUND, clientId)
                ));

        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            client.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        if (dto.getStatus() != null) {
            client.setStatus(dto.getStatus());
        }

        Client updated = clientRepository.save(client);
        log.debug("Client updated with id: {}", updated.getClientId());

        Person person = updated.getPerson();
        eventPublisher.publishClientUpdated(ClientUpdatedEvent.builder()
                .clientId(updated.getClientId())
                .personId(person.getPersonId())
                .firstName(person.getFirstName())
                .lastName(person.getLastName())
                .status(updated.getStatus().name())
                .build());

        return clientMapper.toDTO(updated);
    }

    /**
     * {@inheritDoc}
     * Realiza soft delete: cambia el estado a {@link ClientStatus#INACTIVE}.
     *
     * @throws EntityNotFoundException si el cliente no existe
     */
    @Override
    public void deleteClient(UUID clientId) {
        log.info("Deactivating (soft delete) client with id: {}", clientId);

        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new EntityNotFoundException(
                    String.format(MessageConstants.CLIENT_NOT_FOUND, clientId)
                ));

        client.setStatus(ClientStatus.INACTIVE);
        clientRepository.save(client);
        log.debug("Client set to INACTIVE with id: {}", clientId);

        eventPublisher.publishClientDeleted(ClientDeletedEvent.builder()
                .clientId(client.getClientId())
                .personId(client.getPerson().getPersonId())
                .build());
    }

    // Helpers

    /**
     * Genera un número de cliente único con formato {@code CLI-<8 dígitos aleatorios>}.
     * Reintenta si el número generado ya existe en la base de datos.
     *
     * @return número de cliente único garantizado
     */
    private String generateClientNumber() {
        String number;
        do {
            number = "CLI-" + String.format("%08d", SECURE_RANDOM.nextInt(100_000_000));
        } while (clientRepository.existsByClientNumber(number));
        return number;
    }
}
