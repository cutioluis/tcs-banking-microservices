package com.tcs.intern.accountservice.entity;

import com.tcs.intern.accountservice.enums.AccountStatus;
import com.tcs.intern.accountservice.enums.AccountType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Entidad que representa una cuenta bancaria.
 *
 * <p><b>equals/hashCode</b> basados exclusivamente en {@code accountId} para garantizar
 * comportamiento correcto del ciclo de vida JPA (TRANSIENT → PERSISTENT → DETACHED).
 * Ver: https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
 *
 * <p><b>Cascade</b>: solo PERSIST y MERGE. Las transacciones son registros contables
 * inmutables y NO deben eliminarse en cascada.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Entity
@Table(name = "accounts", indexes = {
        @Index(name = "idx_accounts_client_id", columnList = "client_id"),
        @Index(name = "idx_accounts_account_number", columnList = "account_number"),
        @Index(name = "idx_accounts_status", columnList = "status")
})
@Getter
@Setter
@ToString(exclude = "transactions")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "account_id", columnDefinition = "BINARY(16)")
    private UUID accountId;

    @Column(name = "account_number", unique = true, nullable = false, length = 20)
    private String accountNumber;

    @Column(name = "client_id", nullable = false, columnDefinition = "BINARY(16)")
    private UUID clientId;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false, length = 20)
    private AccountType accountType;

    @Column(name = "initial_balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal initialBalance;

    @Column(name = "current_balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal currentBalance;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AccountStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // C-03: PERSIST+MERGE únicamente — las transacciones bancarias son immutables
    @OneToMany(mappedBy = "account", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @Builder.Default
    private List<Transaction> transactions = new ArrayList<>();

    // C-02: equals/hashCode basados en el ID para correcta gestión del ciclo de vida JPA

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Account other)) return false;
        return accountId != null && accountId.equals(other.accountId);
    }

    @Override
    public int hashCode() {
        // Constante hasta que se asigne el ID, garantiza estabilidad en Sets/Maps
        return Objects.hashCode(accountId);
    }
}
