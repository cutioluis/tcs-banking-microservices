package com.tcs.intern.accountservice.service.contract;

import com.tcs.intern.accountservice.dto.CreateTransactionDTO;
import com.tcs.intern.accountservice.dto.TransactionDTO;
import com.tcs.intern.accountservice.dto.UpdateTransactionDTO;
import com.tcs.intern.accountservice.enums.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Contrato de negocio para la gestión de transacciones bancarias.
 *
 * @author TCS Intern
 * @version 1.0
 */
public interface ITransactionService {

    TransactionDTO createTransaction(CreateTransactionDTO dto);

    TransactionDTO getTransactionById(UUID transactionId);

    Page<TransactionDTO> getAllTransactions(UUID accountId, TransactionType type, Pageable pageable);

    List<TransactionDTO> getAccountTransactions(UUID accountId, LocalDate startDate, LocalDate endDate);

    TransactionDTO updateTransaction(UUID transactionId, UpdateTransactionDTO dto);

    void deleteTransaction(UUID transactionId);

    TransactionDTO reverseTransaction(UUID transactionId);
}
