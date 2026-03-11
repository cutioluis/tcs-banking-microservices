package com.tcs.intern.accountservice.service;

import com.tcs.intern.accountservice.dto.CreateTransactionDTO;
import com.tcs.intern.accountservice.dto.TransactionDTO;
import com.tcs.intern.accountservice.entity.Account;
import com.tcs.intern.accountservice.entity.Transaction;
import com.tcs.intern.accountservice.enums.AccountStatus;
import com.tcs.intern.accountservice.enums.TransactionStatus;
import com.tcs.intern.accountservice.enums.TransactionType;
import com.tcs.intern.accountservice.exception.AccountNotActiveException;
import com.tcs.intern.accountservice.exception.AccountNotFoundException;
import com.tcs.intern.accountservice.exception.InsufficientBalanceException;
import com.tcs.intern.accountservice.mapper.ITransactionMapper;
import com.tcs.intern.accountservice.messaging.publisher.TransactionEventPublisher;
import com.tcs.intern.accountservice.repository.AccountRepository;
import com.tcs.intern.accountservice.repository.TransactionRepository;
import com.tcs.intern.accountservice.service.impl.TransactionServiceImpl;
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
 * Tests unitarios para la lógica crítica de transacciones.
 *
 * @author TCS Intern
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionServiceImpl Unit Tests")
class TransactionServiceImplTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private ITransactionMapper transactionMapper;
    @Mock private TransactionEventPublisher transactionEventPublisher;

    @InjectMocks
    private TransactionServiceImpl transactionService;

    private UUID accountId;
    private Account activeAccount;

    @BeforeEach
    void setUp() {
        accountId = UUID.randomUUID();
        activeAccount = Account.builder()
                .accountId(accountId)
                .accountNumber("ACC123456789")
                .clientId(UUID.randomUUID())
                .currentBalance(new BigDecimal("1000.00"))
                .status(AccountStatus.ACTIVE)
                .build();
    }

    // ─── DEPOSIT ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("DEPOSIT: debe incrementar el saldo y guardar la transacción")
    void createTransaction_deposit_shouldIncreaseBalance() {
        CreateTransactionDTO dto = CreateTransactionDTO.builder()
                .accountId(accountId)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("500.00"))
                .description("Test deposit")
                .build();

        Transaction savedTx = Transaction.builder()
                .transactionId(UUID.randomUUID())
                .account(activeAccount)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("500.00"))
                .balanceAfter(new BigDecimal("1500.00"))
                .status(TransactionStatus.COMPLETED)
                .build();

        when(accountRepository.findById(accountId)).thenReturn(Optional.of(activeAccount));
        when(accountRepository.save(any())).thenReturn(activeAccount);
        when(transactionRepository.save(any())).thenReturn(savedTx);
        when(transactionMapper.toDTO(savedTx)).thenReturn(TransactionDTO.builder()
                .transactionId(savedTx.getTransactionId())
                .balanceAfter(new BigDecimal("1500.00"))
                .build());

        TransactionDTO result = transactionService.createTransaction(dto);

        assertThat(result.getBalanceAfter()).isEqualByComparingTo("1500.00");
        assertThat(activeAccount.getCurrentBalance()).isEqualByComparingTo("1500.00");
        verify(transactionRepository).save(any(Transaction.class));
        verify(transactionEventPublisher).publishTransactionCompleted(any());
    }

    // ─── WITHDRAWAL exitoso ───────────────────────────────────────────────────

    @Test
    @DisplayName("WITHDRAWAL: con saldo suficiente debe decrementar el saldo")
    void createTransaction_withdrawal_sufficientBalance_shouldDecreaseBalance() {
        CreateTransactionDTO dto = CreateTransactionDTO.builder()
                .accountId(accountId)
                .transactionType(TransactionType.WITHDRAWAL)
                .amount(new BigDecimal("300.00"))
                .build();

        Transaction savedTx = Transaction.builder()
                .transactionId(UUID.randomUUID())
                .account(activeAccount)
                .transactionType(TransactionType.WITHDRAWAL)
                .amount(new BigDecimal("300.00"))
                .balanceAfter(new BigDecimal("700.00"))
                .status(TransactionStatus.COMPLETED)
                .build();

        when(accountRepository.findById(accountId)).thenReturn(Optional.of(activeAccount));
        when(accountRepository.save(any())).thenReturn(activeAccount);
        when(transactionRepository.save(any())).thenReturn(savedTx);
        when(transactionMapper.toDTO(savedTx)).thenReturn(TransactionDTO.builder()
                .balanceAfter(new BigDecimal("700.00")).build());

        TransactionDTO result = transactionService.createTransaction(dto);

        assertThat(result.getBalanceAfter()).isEqualByComparingTo("700.00");
        assertThat(activeAccount.getCurrentBalance()).isEqualByComparingTo("700.00");
    }

    // ─── WITHDRAWAL con saldo insuficiente ───────────────────────────────────

    @Test
    @DisplayName("WITHDRAWAL: con saldo insuficiente debe lanzar InsufficientBalanceException")
    void createTransaction_withdrawal_insufficientBalance_shouldThrow() {
        CreateTransactionDTO dto = CreateTransactionDTO.builder()
                .accountId(accountId)
                .transactionType(TransactionType.WITHDRAWAL)
                .amount(new BigDecimal("2000.00"))
                .build();

        when(accountRepository.findById(accountId)).thenReturn(Optional.of(activeAccount));

        assertThatThrownBy(() -> transactionService.createTransaction(dto))
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessageContaining("Insufficient balance");

        verify(transactionRepository, never()).save(any());
        verify(transactionEventPublisher, never()).publishTransactionCompleted(any());
    }

    // ─── Cuenta FROZEN ────────────────────────────────────────────────────────

    @Test
    @DisplayName("Cuenta FROZEN: debe lanzar AccountNotActiveException")
    void createTransaction_frozenAccount_shouldThrow() {
        activeAccount.setStatus(AccountStatus.FROZEN);

        CreateTransactionDTO dto = CreateTransactionDTO.builder()
                .accountId(accountId)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("100.00"))
                .build();

        when(accountRepository.findById(accountId)).thenReturn(Optional.of(activeAccount));

        assertThatThrownBy(() -> transactionService.createTransaction(dto))
                .isInstanceOf(AccountNotActiveException.class)
                .hasMessageContaining("not active");
    }

    // ─── Cuenta INACTIVE ──────────────────────────────────────────────────────

    @Test
    @DisplayName("Cuenta INACTIVE: debe lanzar AccountNotActiveException")
    void createTransaction_inactiveAccount_shouldThrow() {
        activeAccount.setStatus(AccountStatus.INACTIVE);

        CreateTransactionDTO dto = CreateTransactionDTO.builder()
                .accountId(accountId)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("100.00"))
                .build();

        when(accountRepository.findById(accountId)).thenReturn(Optional.of(activeAccount));

        assertThatThrownBy(() -> transactionService.createTransaction(dto))
                .isInstanceOf(AccountNotActiveException.class);
    }

    // ─── Cuenta no encontrada ─────────────────────────────────────────────────

    @Test
    @DisplayName("Cuenta no encontrada: debe lanzar AccountNotFoundException")
    void createTransaction_accountNotFound_shouldThrow() {
        UUID unknownId = UUID.randomUUID();

        CreateTransactionDTO dto = CreateTransactionDTO.builder()
                .accountId(unknownId)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("100.00"))
                .build();

        when(accountRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionService.createTransaction(dto))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining(unknownId.toString());
    }

    // ─── WITHDRAWAL con saldo exacto ─────────────────────────────────────────

    @Test
    @DisplayName("WITHDRAWAL: con saldo exacto debe completarse")
    void createTransaction_withdrawal_exactBalance_shouldSucceed() {
        CreateTransactionDTO dto = CreateTransactionDTO.builder()
                .accountId(accountId)
                .transactionType(TransactionType.WITHDRAWAL)
                .amount(new BigDecimal("1000.00"))
                .build();

        Transaction savedTx = Transaction.builder()
                .transactionId(UUID.randomUUID())
                .account(activeAccount)
                .transactionType(TransactionType.WITHDRAWAL)
                .amount(new BigDecimal("1000.00"))
                .balanceAfter(BigDecimal.ZERO)
                .status(TransactionStatus.COMPLETED)
                .build();

        when(accountRepository.findById(accountId)).thenReturn(Optional.of(activeAccount));
        when(accountRepository.save(any())).thenReturn(activeAccount);
        when(transactionRepository.save(any())).thenReturn(savedTx);
        when(transactionMapper.toDTO(savedTx)).thenReturn(
                TransactionDTO.builder().balanceAfter(BigDecimal.ZERO).build());

        TransactionDTO result = transactionService.createTransaction(dto);

        assertThat(result.getBalanceAfter()).isEqualByComparingTo("0.00");
        assertThat(activeAccount.getCurrentBalance()).isEqualByComparingTo("0.00");
    }
}
