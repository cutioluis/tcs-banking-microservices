package com.tcs.intern.accountservice.service.impl;

import com.tcs.intern.accountservice.client.IClientServiceClient;
import com.tcs.intern.accountservice.constant.MessageConstants;
import com.tcs.intern.accountservice.dto.AccountStatementDTO;
import com.tcs.intern.accountservice.dto.ClientDTO;
import com.tcs.intern.accountservice.entity.Account;
import com.tcs.intern.accountservice.entity.Transaction;
import com.tcs.intern.accountservice.enums.TransactionType;
import com.tcs.intern.accountservice.exception.ClientNotFoundException;
import com.tcs.intern.accountservice.repository.AccountRepository;
import com.tcs.intern.accountservice.repository.TransactionRepository;
import com.tcs.intern.accountservice.service.contract.IAccountStatementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Genera el reporte de estado de cuenta (RF-004).
 *
 * @author TCS Intern
 * @version 1.0
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AccountStatementServiceImpl implements IAccountStatementService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final IClientServiceClient clientServiceClient;

    @Override
    @Transactional(readOnly = true)
    public AccountStatementDTO generateStatement(UUID clientId, LocalDate startDate, LocalDate endDate) {
        log.info("Generating account statement for client: {} from {} to {}", clientId, startDate, endDate);

        // Obtener datos del cliente desde client-service
        ClientDTO client = clientServiceClient.getClient(clientId);
        if (client == null) {
            throw new ClientNotFoundException(String.format(MessageConstants.CLIENT_NOT_FOUND, clientId));
        }

        List<Account> accounts = accountRepository.findAllByClientId(clientId);

        List<UUID> accountIds = accounts.stream()
                .map(Account::getAccountId)
                .collect(Collectors.toList());

        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);

        List<Transaction> allTransactions = accountIds.isEmpty()
                ? List.of()
                : transactionRepository.findByAccountIdsAndDateRange(accountIds, start, end);

        // Calcular totales globales
        BigDecimal totalBalance = accounts.stream()
                .map(Account::getCurrentBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalDeposits = allTransactions.stream()
                .filter(t -> TransactionType.DEPOSIT.equals(t.getTransactionType()))
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalWithdrawals = allTransactions.stream()
                .filter(t -> TransactionType.WITHDRAWAL.equals(t.getTransactionType()))
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Construir detalles por cuenta
        List<AccountStatementDTO.AccountDetail> accountDetails = accounts.stream()
                .map(account -> buildAccountDetail(account, allTransactions))
                .collect(Collectors.toList());

        String clientName = buildClientName(client);

        return AccountStatementDTO.builder()
                .reportId(UUID.randomUUID())
                .generatedDate(LocalDateTime.now())
                .clientId(clientId)
                .clientName(clientName)
                .period(AccountStatementDTO.Period.builder()
                        .startDate(startDate)
                        .endDate(endDate)
                        .build())
                .accounts(accountDetails)
                .totalBalance(totalBalance)
                .totalDeposits(totalDeposits)
                .totalWithdrawals(totalWithdrawals)
                .build();
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private AccountStatementDTO.AccountDetail buildAccountDetail(
            Account account, List<Transaction> allTransactions) {

        List<AccountStatementDTO.TransactionDetail> txDetails = allTransactions.stream()
                .filter(t -> t.getAccount().getAccountId().equals(account.getAccountId()))
                .map(t -> AccountStatementDTO.TransactionDetail.builder()
                        .transactionDate(t.getTransactionDate())
                        .transactionType(t.getTransactionType())
                        .amount(t.getAmount())
                        .balanceAfter(t.getBalanceAfter())
                        .description(t.getDescription())
                        .build())
                .collect(Collectors.toList());

        return AccountStatementDTO.AccountDetail.builder()
                .accountId(account.getAccountId())
                .accountNumber(account.getAccountNumber())
                .accountType(account.getAccountType())
                .status(account.getStatus())
                .initialBalance(account.getInitialBalance())
                .currentBalance(account.getCurrentBalance())
                .transactions(txDetails)
                .build();
    }

    private String buildClientName(ClientDTO client) {
        if (client.getPerson() != null) {
            return client.getPerson().getFirstName() + " " + client.getPerson().getLastName();
        }
        return client.getClientNumber();
    }
}
