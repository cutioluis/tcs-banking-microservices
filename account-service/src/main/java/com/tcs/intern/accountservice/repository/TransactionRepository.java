package com.tcs.intern.accountservice.repository;

import com.tcs.intern.accountservice.entity.Transaction;
import com.tcs.intern.accountservice.enums.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Repositorio JPA para la entidad {@link Transaction}.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    Page<Transaction> findByAccount_AccountId(UUID accountId, Pageable pageable);

    Page<Transaction> findByAccount_AccountIdAndTransactionType(UUID accountId, TransactionType type, Pageable pageable);

    @Query("""
            SELECT t FROM Transaction t
            WHERE t.account.accountId = :accountId
            AND t.transactionDate BETWEEN :startDate AND :endDate
            ORDER BY t.transactionDate DESC
            """)
    List<Transaction> findByAccountIdAndDateRange(
            @Param("accountId") UUID accountId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    @Query("""
            SELECT t FROM Transaction t
            WHERE t.account.accountId IN :accountIds
            AND t.transactionDate BETWEEN :startDate AND :endDate
            ORDER BY t.transactionDate DESC
            """)
    List<Transaction> findByAccountIdsAndDateRange(
            @Param("accountIds") List<UUID> accountIds,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);
}
