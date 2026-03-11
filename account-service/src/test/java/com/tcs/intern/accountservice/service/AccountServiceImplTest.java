package com.tcs.intern.accountservice.service;

import com.tcs.intern.accountservice.client.IClientServiceClient;
import com.tcs.intern.accountservice.dto.AccountDTO;
import com.tcs.intern.accountservice.dto.ClientDTO;
import com.tcs.intern.accountservice.dto.CreateAccountDTO;
import com.tcs.intern.accountservice.entity.Account;
import com.tcs.intern.accountservice.enums.AccountStatus;
import com.tcs.intern.accountservice.enums.AccountType;
import com.tcs.intern.accountservice.exception.ClientNotFoundException;
import com.tcs.intern.accountservice.exception.DuplicateAccountException;
import com.tcs.intern.accountservice.mapper.IAccountMapper;
import com.tcs.intern.accountservice.messaging.publisher.AccountEventPublisher;
import com.tcs.intern.accountservice.repository.AccountRepository;
import com.tcs.intern.accountservice.service.impl.AccountServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitarios para la gestión de cuentas.
 *
 * @author TCS Intern
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AccountServiceImpl Unit Tests")
class AccountServiceImplTest {

    @Mock private AccountRepository accountRepository;
    @Mock private IAccountMapper accountMapper;
    @Mock private IClientServiceClient clientServiceClient;
    @Mock private AccountEventPublisher accountEventPublisher;

    @InjectMocks
    private AccountServiceImpl accountService;

    private UUID clientId;
    private CreateAccountDTO createDTO;
    private ClientDTO clientDTO;

    @BeforeEach
    void setUp() {
        clientId = UUID.randomUUID();

        createDTO = CreateAccountDTO.builder()
                .clientId(clientId)
                .accountType(AccountType.SAVINGS)
                .initialBalance(new BigDecimal("2000.00"))
                .status(AccountStatus.ACTIVE)
                .build();

        clientDTO = ClientDTO.builder()
                .clientId(clientId)
                .clientNumber("CLI001")
                .status("ACTIVE")
                .build();
    }

    @Test
    @DisplayName("Crear cuenta: cliente válido y tipo no duplicado debe crear la cuenta")
    void createAccount_validClient_shouldCreateAccount() {
        Account entity = Account.builder()
                .accountId(UUID.randomUUID())
                .clientId(clientId)
                .accountType(AccountType.SAVINGS)
                .initialBalance(new BigDecimal("2000.00"))
                .currentBalance(new BigDecimal("2000.00"))
                .status(AccountStatus.ACTIVE)
                .build();

        when(clientServiceClient.getClient(clientId)).thenReturn(clientDTO);
        when(accountRepository.existsByClientIdAndAccountType(clientId, AccountType.SAVINGS)).thenReturn(false);
        when(accountMapper.toEntity(createDTO)).thenReturn(entity);
        when(accountRepository.findByAccountNumber(any())).thenReturn(Optional.empty());
        when(accountRepository.save(any())).thenReturn(entity);
        when(accountMapper.toDTO(entity)).thenReturn(AccountDTO.builder()
                .accountId(entity.getAccountId())
                .currentBalance(new BigDecimal("2000.00"))
                .build());

        AccountDTO result = accountService.createAccount(createDTO);

        assertThat(result.getCurrentBalance()).isEqualByComparingTo("2000.00");
        verify(accountRepository).save(any());
        verify(accountEventPublisher).publishAccountCreated(any());
    }

    @Test
    @DisplayName("Crear cuenta: cliente no existe debe lanzar ClientNotFoundException")
    void createAccount_clientNotFound_shouldThrow() {
        when(clientServiceClient.getClient(clientId))
                .thenThrow(new ClientNotFoundException("Client not found: " + clientId));

        assertThatThrownBy(() -> accountService.createAccount(createDTO))
                .isInstanceOf(ClientNotFoundException.class);

        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("Crear cuenta: cuenta duplicada debe lanzar DuplicateAccountException")
    void createAccount_duplicateType_shouldThrow() {
        when(clientServiceClient.getClient(clientId)).thenReturn(clientDTO);
        when(accountRepository.existsByClientIdAndAccountType(clientId, AccountType.SAVINGS)).thenReturn(true);

        assertThatThrownBy(() -> accountService.createAccount(createDTO))
                .isInstanceOf(DuplicateAccountException.class)
                .hasMessageContaining("SAVINGS");

        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("getAccountById: cuenta no existente debe lanzar AccountNotFoundException")
    void getAccountById_notFound_shouldThrow() {
        UUID unknownId = UUID.randomUUID();
        when(accountRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getAccountById(unknownId))
                .isInstanceOf(com.tcs.intern.accountservice.exception.AccountNotFoundException.class);
    }
}
