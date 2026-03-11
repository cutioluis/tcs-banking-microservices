-- ============================================================
-- V1__Initial_Schema.sql
-- Esquema inicial para account-service
-- ============================================================

-- Tabla de Cuentas
CREATE TABLE IF NOT EXISTS accounts (
    account_id      BINARY(16)                                          NOT NULL,
    account_number  VARCHAR(20)                                         NOT NULL,
    client_id       BINARY(16)                                          NOT NULL,
    account_type    ENUM('SAVINGS', 'CHECKING', 'INVESTMENT')           NOT NULL,
    initial_balance DECIMAL(15, 2)                                      NOT NULL,
    current_balance DECIMAL(15, 2)                                      NOT NULL,
    status          ENUM('ACTIVE', 'INACTIVE', 'FROZEN')                NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP                 NOT NULL,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL,

    CONSTRAINT pk_accounts          PRIMARY KEY (account_id),
    CONSTRAINT uq_account_number    UNIQUE      (account_number),
    CONSTRAINT chk_initial_balance  CHECK       (initial_balance >= 0),
    CONSTRAINT chk_current_balance  CHECK       (current_balance >= 0),

    INDEX idx_accounts_client_id     (client_id),
    INDEX idx_accounts_account_number (account_number),
    INDEX idx_accounts_status        (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Tabla de Transacciones
CREATE TABLE IF NOT EXISTS transactions (
    transaction_id   BINARY(16)                                        NOT NULL,
    account_id       BINARY(16)                                        NOT NULL,
    transaction_date DATETIME                                          NOT NULL,
    transaction_type ENUM('DEPOSIT', 'WITHDRAWAL')                    NOT NULL,
    amount           DECIMAL(15, 2)                                    NOT NULL,
    balance_after    DECIMAL(15, 2)                                    NOT NULL,
    description      VARCHAR(255),
    status           ENUM('COMPLETED', 'PENDING', 'FAILED')           NOT NULL DEFAULT 'COMPLETED',
    created_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP              NOT NULL,
    updated_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL,
    version          BIGINT                                            NOT NULL DEFAULT 0,

    CONSTRAINT pk_transactions       PRIMARY KEY (transaction_id),
    CONSTRAINT chk_amount            CHECK       (amount > 0),
    CONSTRAINT fk_transaction_account FOREIGN KEY (account_id)
        REFERENCES accounts (account_id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,

    INDEX idx_transactions_account_id (account_id),
    INDEX idx_transactions_date       (transaction_date),
    INDEX idx_transactions_status     (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
