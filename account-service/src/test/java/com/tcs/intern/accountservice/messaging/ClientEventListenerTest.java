package com.tcs.intern.accountservice.messaging;

import com.tcs.intern.accountservice.entity.Account;
import com.tcs.intern.accountservice.enums.AccountStatus;
import com.tcs.intern.accountservice.messaging.event.ClientDeletedEvent;
import com.tcs.intern.accountservice.messaging.listener.ClientEventListener;
import com.tcs.intern.accountservice.repository.AccountRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitarios para el listener de eventos de cliente.
 *
 * @author TCS Intern
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ClientEventListener Unit Tests")
class ClientEventListenerTest {

    @Mock private AccountRepository accountRepository;
    @InjectMocks private ClientEventListener listener;

    @Test
    @DisplayName("ClientDeletedEvent: debe marcar todas las cuentas del cliente como INACTIVE")
    void handleClientDeleted_shouldMarkAccountsInactive() {
        UUID clientId = UUID.randomUUID();

        Account account1 = Account.builder()
                .accountId(UUID.randomUUID())
                .clientId(clientId)
                .status(AccountStatus.ACTIVE)
                .build();

        Account account2 = Account.builder()
                .accountId(UUID.randomUUID())
                .clientId(clientId)
                .status(AccountStatus.ACTIVE)
                .build();

        when(accountRepository.findAllByClientId(clientId)).thenReturn(List.of(account1, account2));
        when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        listener.handleClientDeleted(ClientDeletedEvent.builder().clientId(clientId).build());

        assertThat(account1.getStatus()).isEqualTo(AccountStatus.INACTIVE);
        assertThat(account2.getStatus()).isEqualTo(AccountStatus.INACTIVE);
        verify(accountRepository, times(2)).save(any(Account.class));
    }

    @Test
    @DisplayName("ClientDeletedEvent: cliente sin cuentas no debe hacer saves")
    void handleClientDeleted_noAccounts_shouldNotSave() {
        UUID clientId = UUID.randomUUID();

        when(accountRepository.findAllByClientId(clientId)).thenReturn(List.of());

        listener.handleClientDeleted(ClientDeletedEvent.builder().clientId(clientId).build());

        verify(accountRepository, never()).save(any());
    }
}
