package com.tcs.intern.accountservice.service.impl;

import com.tcs.intern.accountservice.constant.MessageConstants;
import com.tcs.intern.accountservice.dto.CreateTransactionDTO;
import com.tcs.intern.accountservice.dto.TransactionDTO;
import com.tcs.intern.accountservice.dto.UpdateTransactionDTO;
import com.tcs.intern.accountservice.entity.Account;
import com.tcs.intern.accountservice.entity.Transaction;
import com.tcs.intern.accountservice.enums.AccountStatus;
import com.tcs.intern.accountservice.enums.TransactionStatus;
import com.tcs.intern.accountservice.enums.TransactionType;
import com.tcs.intern.accountservice.exception.AccountNotActiveException;
import com.tcs.intern.accountservice.exception.AccountNotFoundException;
import com.tcs.intern.accountservice.exception.InsufficientBalanceException;
import com.tcs.intern.accountservice.exception.InvalidTransactionException;
import com.tcs.intern.accountservice.exception.TransactionNotFoundException;
import com.tcs.intern.accountservice.mapper.ITransactionMapper;
import com.tcs.intern.accountservice.messaging.publisher.TransactionEventPublisher;
import com.tcs.intern.accountservice.repository.AccountRepository;
import com.tcs.intern.accountservice.repository.TransactionRepository;
import com.tcs.intern.accountservice.service.contract.ITransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Implementación del servicio de transacciones bancarias.
 *
 * <p><b>Concurrencia:</b> las operaciones que modifican saldo usan
 * {@code PESSIMISTIC_WRITE} lock (SELECT ... FOR UPDATE) sobre la cuenta,
 * garantizando atomicidad fila a fila sin serializar toda la base de datos.
 * El {@code @Version} en {@link Transaction} provee una segunda capa de
 * protección mediante optimistic locking.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class TransactionServiceImpl implements ITransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final ITransactionMapper transactionMapper;
    private final TransactionEventPublisher transactionEventPublisher;

    /**
     * Crea una transacción y actualiza el saldo de la cuenta.
     * OPERACIÓN ATÓMICA: si falla cualquier paso, se revierte todo.
     *
     * @param dto datos de la transacción
     * @return TransactionDTO guardado
     * @throws AccountNotFoundException     si la cuenta no existe
     * @throws AccountNotActiveException    si la cuenta no está ACTIVE
     * @throws InsufficientBalanceException si no hay saldo para retiro
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TransactionDTO createTransaction(CreateTransactionDTO dto) {
        log.info("Creating {} transaction for account: {}", dto.getTransactionType(), dto.getAccountId());

        // PESSIMISTIC_WRITE: bloquea la fila de la cuenta hasta fin de transacción
        Account account = findAccountWithLockOrThrow(dto.getAccountId());
        validateAccountIsActive(account);

        BigDecimal newBalance = processBalance(account, dto.getTransactionType(), dto.getAmount());
        accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .account(account)
                .transactionDate(LocalDateTime.now())
                .transactionType(dto.getTransactionType())
                .amount(dto.getAmount())
                .balanceAfter(newBalance)
                .description(dto.getDescription())
                .status(TransactionStatus.COMPLETED)
                .build();

        Transaction saved = transactionRepository.save(transaction);

        transactionEventPublisher.publishTransactionCompleted(saved);

        log.info(MessageConstants.TRANSACTION_CREATED, saved.getTransactionId());
        return transactionMapper.toDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionDTO getTransactionById(UUID transactionId) {
        return transactionMapper.toDTO(findTransactionOrThrow(transactionId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransactionDTO> getAllTransactions(UUID accountId, TransactionType type, Pageable pageable) {
        Page<Transaction> page;

        if (accountId != null && type != null) {
            page = transactionRepository.findByAccount_AccountIdAndTransactionType(accountId, type, pageable);
        } else if (accountId != null) {
            page = transactionRepository.findByAccount_AccountId(accountId, pageable);
        } else {
            page = transactionRepository.findAll(pageable);
        }

        return page.map(transactionMapper::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionDTO> getAccountTransactions(UUID accountId, LocalDate startDate, LocalDate endDate) {
        findAccountOrThrow(accountId);

        LocalDateTime start = (startDate != null) ? startDate.atStartOfDay() : LocalDate.of(2000, 1, 1).atStartOfDay();
        LocalDateTime end = (endDate != null) ? endDate.atTime(23, 59, 59) : LocalDateTime.now();

        List<Transaction> transactions = transactionRepository
                .findByAccountIdAndDateRange(accountId, start, end);

        return transactionMapper.toDTOList(transactions);
    }

    /**
     * Actualiza una transacción solo si está en estado PENDING.
     * Adquiere lock sobre la cuenta si se modifica el monto.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TransactionDTO updateTransaction(UUID transactionId, UpdateTransactionDTO dto) {
        Transaction transaction = findTransactionOrThrow(transactionId);

        if (!TransactionStatus.PENDING.equals(transaction.getStatus())) {
            throw new InvalidTransactionException(
                    String.format(MessageConstants.TRANSACTION_NOT_PENDING, transaction.getStatus()));
        }

        if (dto.getAmount() != null && !dto.getAmount().equals(transaction.getAmount())) {
            // Lock sobre la cuenta solo cuando hay modificación de saldo
            Account account = findAccountWithLockOrThrow(transaction.getAccount().getAccountId());
            revertBalance(account, transaction.getTransactionType(), transaction.getAmount());

            try {
                BigDecimal newBalance = processBalance(account, transaction.getTransactionType(), dto.getAmount());
                transaction.setAmount(dto.getAmount());
                transaction.setBalanceAfter(newBalance);
                accountRepository.save(account);
            } catch (InsufficientBalanceException ex) {
                transaction.setStatus(TransactionStatus.FAILED);
                transactionRepository.save(transaction);
                throw ex;
            }
        }

        if (dto.getDescription() != null) {
            transaction.setDescription(dto.getDescription());
        }
        if (dto.getStatus() != null) {
            transaction.setStatus(dto.getStatus());
        }

        return transactionMapper.toDTO(transactionRepository.save(transaction));
    }

    /**
     * Cancela una transacción PENDING o hace reversión de una COMPLETED.
     * Evita self-invocation delegando a {@code doReversal()} directamente.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTransaction(UUID transactionId) {
        Transaction transaction = findTransactionOrThrow(transactionId);

        if (TransactionStatus.PENDING.equals(transaction.getStatus())) {
            transaction.setStatus(TransactionStatus.FAILED);
            transactionRepository.save(transaction);
            return;
        }

        if (TransactionStatus.COMPLETED.equals(transaction.getStatus())) {
            doReversal(transaction);
            return;
        }

        throw new InvalidTransactionException(
                String.format(MessageConstants.TRANSACTION_NOT_PENDING, transaction.getStatus()));
    }

    /**
     * Hace la reversión de una transacción COMPLETED creando una transacción inversa.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TransactionDTO reverseTransaction(UUID transactionId) {
        Transaction original = findTransactionOrThrow(transactionId);

        if (!TransactionStatus.COMPLETED.equals(original.getStatus())) {
            throw new InvalidTransactionException(
                    String.format(MessageConstants.TRANSACTION_NOT_PENDING, original.getStatus()));
        }

        return transactionMapper.toDTO(doReversal(original));
    }

    /**
     * Lógica core de reversión — compartida por {@code deleteTransaction} y {@code reverseTransaction}.
     * Adquiere lock pesimista sobre la cuenta antes de modificar el saldo.
     * Debe ejecutarse dentro de una transacción activa.
     *
     * @param original la transacción COMPLETED a revertir
     * @return la nueva transacción de reversión guardada
     */
    private Transaction doReversal(Transaction original) {
        // Lock pesimista sobre la cuenta para proteger la modificación de saldo
        Account account = findAccountWithLockOrThrow(original.getAccount().getAccountId());

        TransactionType reverseType = TransactionType.DEPOSIT.equals(original.getTransactionType())
                ? TransactionType.WITHDRAWAL
                : TransactionType.DEPOSIT;

        BigDecimal newBalance = processBalance(account, reverseType, original.getAmount());
        accountRepository.save(account);

        original.setStatus(TransactionStatus.FAILED);
        transactionRepository.save(original);

        Transaction reversal = Transaction.builder()
                .account(account)
                .transactionDate(LocalDateTime.now())
                .transactionType(reverseType)
                .amount(original.getAmount())
                .balanceAfter(newBalance)
                .description("Reversal of transaction: " + original.getTransactionId())
                .status(TransactionStatus.COMPLETED)
                .build();

        Transaction saved = transactionRepository.save(reversal);

        transactionEventPublisher.publishTransactionReversed(saved, original.getTransactionId());

        log.info(MessageConstants.TRANSACTION_REVERSED, saved.getTransactionId());
        return saved;
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    /**
     * Obtiene una cuenta con lock pesimista de escritura (SELECT ... FOR UPDATE).
     * Usar en toda operación que modifique el saldo.
     */
    private Account findAccountWithLockOrThrow(UUID accountId) {
        return accountRepository.findByIdWithLock(accountId)
                .orElseThrow(() -> new AccountNotFoundException(
                        String.format(MessageConstants.ACCOUNT_NOT_FOUND, accountId)));
    }

    /** Obtiene una cuenta sin lock. Usar solo en operaciones de lectura. */
    private Account findAccountOrThrow(UUID accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(
                        String.format(MessageConstants.ACCOUNT_NOT_FOUND, accountId)));
    }

    private Transaction findTransactionOrThrow(UUID transactionId) {
        return transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(
                        String.format(MessageConstants.TRANSACTION_NOT_FOUND, transactionId)));
    }

    private void validateAccountIsActive(Account account) {
        if (!AccountStatus.ACTIVE.equals(account.getStatus())) {
            throw new AccountNotActiveException(
                    String.format(MessageConstants.ACCOUNT_NOT_ACTIVE, account.getStatus()));
        }
    }

    /**
     * Procesa la modificación de saldo según el tipo de transacción.
     * Para WITHDRAWAL valida que haya saldo suficiente.
     *
     * @return el nuevo balance después de la operación
     */
    private BigDecimal processBalance(Account account, TransactionType type, BigDecimal amount) {
        BigDecimal current = account.getCurrentBalance();

        if (TransactionType.WITHDRAWAL.equals(type)) {
            if (current.compareTo(amount) < 0) {
                log.warn("Insufficient balance for account: {}. Available: {}, Requested: {}",
                        account.getAccountId(), current, amount);
                throw new InsufficientBalanceException(
                        String.format(MessageConstants.INSUFFICIENT_BALANCE, current, amount));
            }
            BigDecimal newBalance = current.subtract(amount);
            account.setCurrentBalance(newBalance);
            return newBalance;
        } else {
            BigDecimal newBalance = current.add(amount);
            account.setCurrentBalance(newBalance);
            return newBalance;
        }
    }

    /** Revierte el efecto de una transacción previa sobre el saldo. */
    private void revertBalance(Account account, TransactionType originalType, BigDecimal amount) {
        if (TransactionType.WITHDRAWAL.equals(originalType)) {
            account.setCurrentBalance(account.getCurrentBalance().add(amount));
        } else {
            account.setCurrentBalance(account.getCurrentBalance().subtract(amount));
        }
    }
}


import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Implementación del servicio de transacciones bancarias.
 *
 * <p>CRÍTICO: Todas las operaciones que modifican saldo son atómicas mediante
 * {@code @Transactional} con nivel de aislamiento SERIALIZABLE para prevenir
 * dirty reads y phantom reads en operaciones concurrentes.</p>
 *
 * @author TCS Intern
 * @version 1.0
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class TransactionServiceImpl implements ITransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final ITransactionMapper transactionMapper;
    private final TransactionEventPublisher transactionEventPublisher;

    /**
     * Crea una transacción y actualiza el saldo de la cuenta.
     * OPERACIÓN ATÓMICA: si falla cualquier paso, se revierte todo.
     *
     * @param dto datos de la transacción
     * @return TransactionDTO guardado
     * @throws AccountNotFoundException      si la cuenta no existe
     * @throws AccountNotActiveException     si la cuenta no está ACTIVE
     * @throws InsufficientBalanceException  si no hay saldo para retiro
     */
    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.SERIALIZABLE)
    public TransactionDTO createTransaction(CreateTransactionDTO dto) {
        log.info("Creating {} transaction for account: {}", dto.getTransactionType(), dto.getAccountId());

        Account account = findAccountOrThrow(dto.getAccountId());
        validateAccountIsActive(account);

        BigDecimal newBalance = processBalance(account, dto.getTransactionType(), dto.getAmount());

        // Guardar cuenta actualizada dentro de la misma transacción
        accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .account(account)
                .transactionDate(LocalDateTime.now())
                .transactionType(dto.getTransactionType())
                .amount(dto.getAmount())
                .balanceAfter(newBalance)
                .description(dto.getDescription())
                .status(TransactionStatus.COMPLETED)
                .build();

        Transaction saved = transactionRepository.save(transaction);

        transactionEventPublisher.publishTransactionCompleted(saved);

        log.info(MessageConstants.TRANSACTION_CREATED, saved.getTransactionId());
        return transactionMapper.toDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionDTO getTransactionById(UUID transactionId) {
        return transactionMapper.toDTO(findTransactionOrThrow(transactionId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransactionDTO> getAllTransactions(UUID accountId, TransactionType type, Pageable pageable) {
        Page<Transaction> page;

        if (accountId != null && type != null) {
            page = transactionRepository.findByAccount_AccountIdAndTransactionType(accountId, type, pageable);
        } else if (accountId != null) {
            page = transactionRepository.findByAccount_AccountId(accountId, pageable);
        } else {
            page = transactionRepository.findAll(pageable);
        }

        return page.map(transactionMapper::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionDTO> getAccountTransactions(UUID accountId, LocalDate startDate, LocalDate endDate) {
        findAccountOrThrow(accountId);

        LocalDateTime start = (startDate != null) ? startDate.atStartOfDay() : LocalDateTime.MIN;
        LocalDateTime end = (endDate != null) ? endDate.atTime(23, 59, 59) : LocalDateTime.MAX;

        List<Transaction> transactions = transactionRepository
                .findByAccountIdAndDateRange(accountId, start, end);

        return transactionMapper.toDTOList(transactions);
    }

    /**
     * Actualiza una transacción solo si está en estado PENDING.
     * Revalida el saldo si es un WITHDRAWAL.
     */
    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.SERIALIZABLE)
    public TransactionDTO updateTransaction(UUID transactionId, UpdateTransactionDTO dto) {
        Transaction transaction = findTransactionOrThrow(transactionId);

        if (!TransactionStatus.PENDING.equals(transaction.getStatus())) {
            throw new InvalidTransactionException(
                    String.format(MessageConstants.TRANSACTION_NOT_PENDING, transaction.getStatus()));
        }

        Account account = transaction.getAccount();

        if (dto.getAmount() != null && !dto.getAmount().equals(transaction.getAmount())) {
            // Revertir monto anterior para recalcular
            revertBalance(account, transaction.getTransactionType(), transaction.getAmount());

            try {
                BigDecimal newBalance = processBalance(account, transaction.getTransactionType(), dto.getAmount());
                transaction.setAmount(dto.getAmount());
                transaction.setBalanceAfter(newBalance);
                accountRepository.save(account);
            } catch (InsufficientBalanceException ex) {
                transaction.setStatus(TransactionStatus.FAILED);
                transactionRepository.save(transaction);
                throw ex;
            }
        }

        if (dto.getDescription() != null) {
            transaction.setDescription(dto.getDescription());
        }
        if (dto.getStatus() != null) {
            transaction.setStatus(dto.getStatus());
        }

        return transactionMapper.toDTO(transactionRepository.save(transaction));
    }

    /**
     * Cancela una transacción PENDING o hace reversión de una COMPLETED.
     * Evita self-invocation delegando a {@code doReversal()} directamente.
     */
    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.SERIALIZABLE)
    public void deleteTransaction(UUID transactionId) {
        Transaction transaction = findTransactionOrThrow(transactionId);

        if (TransactionStatus.PENDING.equals(transaction.getStatus())) {
            transaction.setStatus(TransactionStatus.FAILED);
            transactionRepository.save(transaction);
            return;
        }

        if (TransactionStatus.COMPLETED.equals(transaction.getStatus())) {
            // Llamar a doReversal directamente (mismo proxy context) en lugar de reverseTransaction()
            doReversal(transaction);
            return;
        }

        throw new InvalidTransactionException(
                String.format(MessageConstants.TRANSACTION_NOT_PENDING, transaction.getStatus()));
    }

    /**
     * Hace la reversión de una transacción COMPLETED creando una transacción inversa.
     */
    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.SERIALIZABLE)
    public TransactionDTO reverseTransaction(UUID transactionId) {
        Transaction original = findTransactionOrThrow(transactionId);

        if (!TransactionStatus.COMPLETED.equals(original.getStatus())) {
            throw new InvalidTransactionException(
                    String.format(MessageConstants.TRANSACTION_NOT_PENDING, original.getStatus()));
        }

        return transactionMapper.toDTO(doReversal(original));
    }

    /**
     * Lógica core de reversión — compartida por {@code deleteTransaction} y {@code reverseTransaction}.
     * Debe ejecutarse dentro de una transacción activa.
     *
     * @param original la transacción COMPLETED a revertir
     * @return la nueva transacción de reversión guardada
     */
    private Transaction doReversal(Transaction original) {
        Account account = original.getAccount();

        TransactionType reverseType = TransactionType.DEPOSIT.equals(original.getTransactionType())
                ? TransactionType.WITHDRAWAL
                : TransactionType.DEPOSIT;

        BigDecimal newBalance = processBalance(account, reverseType, original.getAmount());
        accountRepository.save(account);

        original.setStatus(TransactionStatus.FAILED);
        transactionRepository.save(original);

        Transaction reversal = Transaction.builder()
                .account(account)
                .transactionDate(LocalDateTime.now())
                .transactionType(reverseType)
                .amount(original.getAmount())
                .balanceAfter(newBalance)
                .description("Reversal of transaction: " + original.getTransactionId())
                .status(TransactionStatus.COMPLETED)
                .build();

        Transaction saved = transactionRepository.save(reversal);

        transactionEventPublisher.publishTransactionReversed(saved, original.getTransactionId());

        log.info(MessageConstants.TRANSACTION_REVERSED, saved.getTransactionId());
        return saved;
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private Account findAccountOrThrow(UUID accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(
                        String.format(MessageConstants.ACCOUNT_NOT_FOUND, accountId)));
    }

    private Transaction findTransactionOrThrow(UUID transactionId) {
        return transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(
                        String.format(MessageConstants.TRANSACTION_NOT_FOUND, transactionId)));
    }

    private void validateAccountIsActive(Account account) {
        if (!AccountStatus.ACTIVE.equals(account.getStatus())) {
            throw new AccountNotActiveException(
                    String.format(MessageConstants.ACCOUNT_NOT_ACTIVE, account.getStatus()));
        }
    }

    /**
     * Procesa la modificación de saldo según el tipo de transacción.
     * Para WITHDRAWAL valida que haya saldo suficiente.
     *
     * @return el nuevo balance después de la operación
     */
    private BigDecimal processBalance(Account account, TransactionType type, BigDecimal amount) {
        BigDecimal current = account.getCurrentBalance();

        if (TransactionType.WITHDRAWAL.equals(type)) {
            if (current.compareTo(amount) < 0) {
                log.warn("Insufficient balance for account: {}. Available: {}, Requested: {}",
                        account.getAccountId(), current, amount);
                throw new InsufficientBalanceException(
                        String.format(MessageConstants.INSUFFICIENT_BALANCE, current, amount));
            }
            BigDecimal newBalance = current.subtract(amount);
            account.setCurrentBalance(newBalance);
            return newBalance;
        } else {
            BigDecimal newBalance = current.add(amount);
            account.setCurrentBalance(newBalance);
            return newBalance;
        }
    }

    /** Revierte el efecto de una transacción previa sobre el saldo. */
    private void revertBalance(Account account, TransactionType originalType, BigDecimal amount) {
        if (TransactionType.WITHDRAWAL.equals(originalType)) {
            account.setCurrentBalance(account.getCurrentBalance().add(amount));
        } else {
            account.setCurrentBalance(account.getCurrentBalance().subtract(amount));
        }
    }
}
