-- ============================================================
-- V1__Initial_Schema.sql
-- Esquema inicial para client-service
-- ============================================================

-- Tabla de Personas
CREATE TABLE IF NOT EXISTS persons (
    person_id BINARY(16)                            NOT NULL,
    first_name  VARCHAR(100)                        NOT NULL,
    last_name   VARCHAR(100)                        NOT NULL,
    gender      ENUM('MALE', 'FEMALE', 'OTHER')     NOT NULL,
    age         INT                                 NOT NULL,
    identification VARCHAR(20)                      NOT NULL,
    address     VARCHAR(255)                        NOT NULL,
    phone       VARCHAR(15)                         NOT NULL,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL,

    CONSTRAINT pk_persons         PRIMARY KEY (person_id),
    CONSTRAINT uq_identification  UNIQUE      (identification),
    CONSTRAINT chk_age            CHECK       (age >= 18 AND age <= 120),
    INDEX idx_persons_identification (identification)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Tabla de Clientes
CREATE TABLE IF NOT EXISTS clients (
    client_id     BINARY(16)                                    NOT NULL,
    person_id     BINARY(16)                                   NOT NULL,
    client_number VARCHAR(20)                                   NOT NULL,
    password      VARCHAR(255)                                  NOT NULL,
    status        ENUM('ACTIVE', 'INACTIVE', 'BLOCKED')        NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP           NOT NULL,
    updated_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL,

    CONSTRAINT pk_clients         PRIMARY KEY (client_id),
    CONSTRAINT uq_person_id       UNIQUE      (person_id),
    CONSTRAINT uq_client_number   UNIQUE      (client_number),
    CONSTRAINT fk_client_person   FOREIGN KEY (person_id)
        REFERENCES persons (person_id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    INDEX idx_clients_status        (status),
    INDEX idx_clients_client_number (client_number)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
