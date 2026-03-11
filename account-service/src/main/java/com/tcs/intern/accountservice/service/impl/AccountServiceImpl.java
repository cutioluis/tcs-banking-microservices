package com.tcs.intern.accountservice.service.impl;

import com.tcs.intern.accountservice.client.IClientServiceClient;
import com.tcs.intern.accountservice.constant.MessageConstants;
import com.tcs.intern.accountservice.dto.AccountDTO;
import com.tcs.intern.accountservice.dto.CreateAccountDTO;
import com.tcs.intern.accountservice.dto.UpdateAccountDTO;
import com.tcs.intern.accountservice.entity.Account;
import com.tcs.intern.accountservice.enums.AccountStatus;
import com.tcs.intern.accountservice.exception.AccountNotFoundException;
import com.tcs.intern.accountservice.exception.DuplicateAccountException;
import com.tcs.intern.accountservice.mapper.IAccountMapper;
import com.tcs.intern.accountservice.messaging.publisher.AccountEventPublisher;
import com.tcs.intern.accountservice.repository.AccountRepository;
import com.tcs.intern.accountservice.service.contract.IAccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Implementación del servicio de cuentas bancarias.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Service
@Transactional
@Slf4j
@RequiredArgsConstructor
public class AccountServiceImpl implements IAccountService {

    private final AccountRepository accountRepository;
    private final IAccountMapper accountMapper;
    private final IClientServiceClient clientServiceClient;
    private final AccountEventPublisher accountEventPublisher;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AccountDTO createAccount(CreateAccountDTO dto) {
        log.info("Creating account for clientId: {}, type: {}", dto.getClientId(), dto.getAccountType());

        // Validar que el cliente existe (via OpenFeign → client-service)
        clientServiceClient.getClient(dto.getClientId());

        // Validar que no existe cuenta duplicada (mismo cliente + mismo tipo)
        if (accountRepository.existsByClientIdAndAccountType(dto.getClientId(), dto.getAccountType())) {
            throw new DuplicateAccountException(
                    String.format(MessageConstants.DUPLICATE_ACCOUNT, dto.getAccountType()));
        }

        Account account = accountMapper.toEntity(dto);
        account.setAccountNumber(generateAccountNumber());
        account.setCurrentBalance(dto.getInitialBalance());
        // Default status ACTIVE si no se especificó
        if (account.getStatus() == null) {
            account.setStatus(AccountStatus.ACTIVE);
        }

        Account saved = accountRepository.save(account);

        accountEventPublisher.publishAccountCreated(saved);

        log.info(MessageConstants.ACCOUNT_CREATED, saved.getAccountId());
        return accountMapper.toDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountDTO getAccountById(UUID accountId) {
        Account account = findOrThrow(accountId);
        return accountMapper.toDTO(account);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AccountDTO> getAllAccounts(UUID clientId, AccountStatus status, Pageable pageable) {
        Page<Account> page;

        if (clientId != null && status != null) {
            page = accountRepository.findByClientIdAndStatus(clientId, status, pageable);
        } else if (clientId != null) {
            page = accountRepository.findByClientId(clientId, pageable);
        } else if (status != null) {
            page = accountRepository.findByStatus(status, pageable);
        } else {
            page = accountRepository.findAll(pageable);
        }

        return page.map(accountMapper::toDTO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AccountDTO updateAccount(UUID accountId, UpdateAccountDTO dto) {
        log.info("Updating account: {} to status: {}", accountId, dto.getStatus());

        Account account = findOrThrow(accountId);
        account.setStatus(dto.getStatus());

        Account saved = accountRepository.save(account);
        accountEventPublisher.publishAccountUpdated(saved);

        log.info(MessageConstants.ACCOUNT_UPDATED, accountId);
        return accountMapper.toDTO(saved);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAccount(UUID accountId) {
        log.info("Deactivating account: {}", accountId);

        Account account = findOrThrow(accountId);
        account.setStatus(AccountStatus.INACTIVE);

        Account saved = accountRepository.save(account);
        accountEventPublisher.publishAccountDeleted(saved);

        log.info(MessageConstants.ACCOUNT_DELETED, accountId);
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private Account findOrThrow(UUID accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(
                        String.format(MessageConstants.ACCOUNT_NOT_FOUND, accountId)));
    }

    /** Genera un número de cuenta único basado en timestamp. */
    private String generateAccountNumber() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmssSSS"));
        String candidate = timestamp.substring(0, Math.min(timestamp.length(), 18));
        while (accountRepository.findByAccountNumber(candidate).isPresent()) {
            candidate = String.valueOf(System.nanoTime()).substring(0, 18);
        }
        return candidate;
    }
}
