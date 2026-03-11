package com.tcs.intern.accountservice.repository;

import com.tcs.intern.accountservice.entity.Account;
import com.tcs.intern.accountservice.enums.AccountStatus;
import com.tcs.intern.accountservice.enums.AccountType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repositorio JPA para la entidad {@link Account}.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Repository
public interface AccountRepository extends JpaRepository<Account, UUID> {

    Optional<Account> findByAccountNumber(String accountNumber);

    boolean existsByClientIdAndAccountType(UUID clientId, AccountType accountType);

    Page<Account> findByClientId(UUID clientId, Pageable pageable);

    Page<Account> findByStatus(AccountStatus status, Pageable pageable);

    Page<Account> findByClientIdAndStatus(UUID clientId, AccountStatus status, Pageable pageable);

    List<Account> findAllByClientId(UUID clientId);

    List<Account> findByClientIdAndStatus(UUID clientId, AccountStatus status);

    /**
     * Obtiene una cuenta adquiriendo un lock pesimista de escritura (SELECT ... FOR UPDATE).
     * Usar en operaciones que modifican el saldo para evitar dirty writes concurrentes.
     * Reemplaza el uso de {@code Isolation.SERIALIZABLE} que serializa toda la base de datos.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.accountId = :id")
    Optional<Account> findByIdWithLock(@Param("id") UUID id);
}
