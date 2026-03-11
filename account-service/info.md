# DOCUMENTO DE REQUERIMIENTOS
## Microservicio: Account-Service
### Reto Técnico TATA Consultancy Services (TCS)

---

## 📋 TABLA DE CONTENIDOS

1. [Introducción](#introducción)
2. [Alcance](#alcance)
3. [Requisitos Funcionales](#requisitos-funcionales)
4. [Requisitos No Funcionales](#requisitos-no-funcionales)
5. [Arquitectura](#arquitectura)
6. [Tecnología Stack](#tecnología-stack)
7. [Patrones de Diseño](#patrones-de-diseño)
8. [Estándares de Código](#estándares-de-código)
9. [Gestión de Excepciones](#gestión-de-excepciones)
10. [Pruebas](#pruebas)
11. [Seguridad](#seguridad)
12. [Despliegue](#despliegue)
13. [Comunicación Asincrónica](#comunicación-asincrónica)
14. [Criterios de Aceptación](#criterios-de-aceptación)

---

## 1. INTRODUCCIÓN

### 1.1 Propósito
Definir los requerimientos para el microservicio **Account-Service** que forma parte de una **arquitectura de microservicios bancarios**. Este servicio es responsable de gestionar cuentas bancarias, transacciones y reportes de estado de cuenta.

### 1.2 Contexto
Este documento es parte del reto técnico de TATA Consultancy Services (TCS) para arquitectura de microservicios. El proyecto consiste en dos microservicios independientes:
- **client-service**: Gestión de Clientes y Personas (Independiente)
- **account-service**: Gestión de Cuentas y Movimientos (Depende de client-service)

### 1.3 Audiencia
- Desarrolladores Java Spring Boot
- Arquitectos de Software
- QA/Testers
- DevOps Engineers
- Evaluadores del Reto Técnico

### 1.4 Dependencias
Este microservicio **DEPENDE** de:
- ✅ client-service (via eventos RabbitMQ + OpenFeign REST)
- ✅ MySQL para persistencia
- ✅ RabbitMQ para comunicación asincrónica

---

## 2. ALCANCE

### 2.1 Responsabilidades del Microservicio

**El account-service es responsable de:**
- ✅ Crear, leer, actualizar y eliminar registros de Cuentas
- ✅ Registrar transacciones (movimientos) en cuentas
- ✅ Validar saldo disponible antes de permitir retiros
- ✅ Actualizar saldo después de cada transacción
- ✅ Consultar saldo disponible
- ✅ Generar reportes de estado de cuenta (F4)
- ✅ Escuchar eventos de cambios en clientes (RabbitMQ)
- ✅ Comunicarse con client-service para validar existencia de cliente
- ✅ Manejar excepciones de forma consistente
- ✅ Proveer endpoints REST documentados

**El account-service NO es responsable de:**
- ❌ Gestionar personas o clientes (responsabilidad de client-service)
- ❌ Validar datos de clientes
- ❌ Encriptación de passwords
- ❌ Autenticación/Autorización (out of scope para SemiSenior)

### 2.2 Límites
- **Nivel de aplicación:** SemiSenior (puede escalar a Senior)
- **Base de datos:** Una base de datos relacional independiente para account-service
- **Comunicación asincrónica:** RabbitMQ (eventos de clientes)
- **Comunicación sincrónica:** OpenFeign (validar cliente antes de crear cuenta)
- **Contenedores:** Docker + docker-compose para orquestación

### 2.3 Justificación de Comunicación Híbrida

```
┌──────────────────────────────────────────────────────────┐
│           COMUNICACIÓN ENTRE MICROSERVICIOS              │
├──────────────────────────────────────────────────────────┤
│                                                          │
│  SÍNCRONA (OpenFeign - REST):                           │
│  ├─ Validar que cliente existe antes de crear cuenta    │
│  └─ Obtener datos de cliente para reportes (optional)   │
│                                                          │
│  ASINCRÓNICA (RabbitMQ - Events):                       │
│  ├─ Escuchar ClientCreatedEvent                         │
│  ├─ Escuchar ClientUpdatedEvent                         │
│  └─ Escuchar ClientDeletedEvent                         │
│     (Para mantener caché o marcar cuentas como inactivas)
│                                                          │
└──────────────────────────────────────────────────────────┘
```

---

## 3. REQUISITOS FUNCIONALES

### 3.1 RF-001: Gestión de Cuentas (CRUD)

#### Descripción
El sistema debe permitir crear, leer, actualizar y eliminar registros de cuentas con los siguientes atributos:

#### Entidad: Account (Cuenta)
```
Atributos:
├── accountId (PK, UUID)
├── accountNumber (UNIQUE, NOT NULL, max 20)
├── clientId (FK → client-service, NOT NULL)
├── accountType (ENUM: SAVINGS, CHECKING, INVESTMENT)
├── initialBalance (Decimal(15,2), NOT NULL, >= 0)
├── currentBalance (Decimal(15,2), NOT NULL, >= 0)
├── status (ENUM: ACTIVE, INACTIVE, FROZEN)
├── createdAt (LocalDateTime, auto-generated)
├── updatedAt (LocalDateTime, auto-updated)
└── Transactions: (relación OneToMany)
    └── múltiples movimientos asociados
```

#### Endpoints:
```
POST /api/v1/accounts
- Description: Crear nueva cuenta
- Status Code: 201 CREATED
- Request Body: CreateAccountDTO
- Response: AccountDTO con ID generado
- Business Logic:
  * Validar que clientId existe (via OpenFeign)
  * Generar accountNumber único
  * Copiar initialBalance a currentBalance
  * Validar que initialBalance >= 0
  * Publicar evento AccountCreatedEvent

GET /api/v1/accounts
- Description: Listar todas las cuentas
- Status Code: 200 OK
- Query Parameters: ?page=0&size=10&clientId=XXX&status=ACTIVE
- Response: Page<AccountDTO>
- Business Logic:
  * Permitir filtrar por clientId
  * Permitir filtrar por status

GET /api/v1/accounts/{accountId}
- Description: Obtener cuenta por ID
- Status Code: 200 OK o 404 NOT FOUND
- Response: AccountDTO

PUT /api/v1/accounts/{accountId}
- Description: Actualizar cuenta
- Status Code: 200 OK o 404 NOT FOUND
- Request Body: UpdateAccountDTO
- Response: AccountDTO actualizado
- Business Logic:
  * Solo permitir actualizar status (no balance directo)
  * Publicar evento AccountUpdatedEvent

DELETE /api/v1/accounts/{accountId}
- Description: Eliminar/Desactivar cuenta
- Status Code: 204 NO CONTENT o 404 NOT FOUND
- Business Logic:
  * Marcar como INACTIVE en lugar de eliminar físicamente
  * Validar que no haya transacciones pendientes
  * Publicar evento AccountDeletedEvent
```

### 3.2 RF-002: Gestión de Transacciones (CRUD + Lógica Especial)

#### Descripción
El sistema debe permitir crear, leer, actualizar y eliminar registros de transacciones. Las transacciones pueden ser depósitos (positivos) o retiros (negativos).

#### Entidad: Transaction (Movimiento)
```
Atributos:
├── transactionId (PK, UUID)
├── accountId (FK → Account, NOT NULL)
├── transactionDate (LocalDateTime, NOT NULL, auto-generated)
├── transactionType (ENUM: DEPOSIT, WITHDRAWAL)
├── amount (Decimal(15,2), NOT NULL, > 0)
├── balanceAfter (Decimal(15,2), NOT NULL)
├── description (String, max 255)
├── status (ENUM: COMPLETED, PENDING, FAILED)
├── createdAt (LocalDateTime, auto-generated)
└── updatedAt (LocalDateTime, auto-updated)
```

#### Endpoints:
```
POST /api/v1/transactions
- Description: Registrar nueva transacción
- Status Code: 201 CREATED
- Request Body: CreateTransactionDTO
- Response: TransactionDTO
- Business Logic (CRÍTICO):
  * Validar que cuenta existe
  * Validar que cuenta está ACTIVE
  * Validar que amount > 0
  * Si WITHDRAWAL:
    ├─ Validar que currentBalance >= amount
    ├─ Si NO: lanzar InsufficientBalanceException
    └─ Restar amount de currentBalance
  * Si DEPOSIT:
    └─ Sumar amount a currentBalance
  * Guardar balanceAfter = nuevas currentBalance
  * Marcar transacción como COMPLETED
  * Publicar evento TransactionCompletedEvent
  * TODO dentro de una TRANSACCIÓN (@Transactional)

GET /api/v1/transactions
- Description: Listar todas las transacciones
- Status Code: 200 OK
- Query Parameters: ?page=0&size=10&accountId=XXX&type=DEPOSIT
- Response: Page<TransactionDTO>

GET /api/v1/transactions/{transactionId}
- Description: Obtener transacción por ID
- Status Code: 200 OK o 404 NOT FOUND
- Response: TransactionDTO

GET /api/v1/accounts/{accountId}/transactions
- Description: Listar transacciones de una cuenta
- Status Code: 200 OK
- Query Parameters: ?startDate=YYYY-MM-DD&endDate=YYYY-MM-DD
- Response: List<TransactionDTO>
- Business Logic:
  * Permitir filtrar por rango de fechas
  * Ordenar por transactionDate DESC

PUT /api/v1/transactions/{transactionId}
- Description: Actualizar transacción (solo PENDING)
- Status Code: 200 OK o 404 NOT FOUND
- Request Body: UpdateTransactionDTO
- Response: TransactionDTO
- Business Logic:
  * Solo permitir actualizar si status = PENDING
  * Revalidar saldo si es WITHDRAWAL
  * Si falla validación de saldo, marcar como FAILED

DELETE /api/v1/transactions/{transactionId}
- Description: Cancelar transacción
- Status Code: 204 NO CONTENT
- Business Logic:
  * Solo permitir cancelar si status = PENDING
  * Si fue COMPLETED, hacer REVERSAL (transacción inversa)
  * Restaurar balance anterior
  * Publicar evento TransactionReversedEvent
```

### 3.3 RF-003: Validaciones Críticas de Negocio

#### Validación a nivel de DTO:

**CreateAccountDTO:**
```
├── clientId: @NotNull, @ValidUUID
├── accountType: @NotNull, @Enum (SAVINGS, CHECKING, INVESTMENT)
├── initialBalance: @NotNull, @DecimalMin("0"), @DecimalMax("999999999.99")
└── status: @Enum (ACTIVE, INACTIVE, FROZEN)
```

**CreateTransactionDTO:**
```
├── accountId: @NotNull, @ValidUUID
├── transactionType: @NotNull, @Enum (DEPOSIT, WITHDRAWAL)
├── amount: @NotNull, @DecimalMin("0.01"), @DecimalMax("999999999.99")
├── description: @Size(max=255)
└── status: @Enum (COMPLETED, PENDING, FAILED)
```

#### Validación a nivel de Servicio:

**Para crear Cuenta:**
```
1. Validar que clientId existe (OpenFeign → client-service)
   └─ Si no existe: lanzar ClientNotFoundException
2. Validar que no existe otra cuenta del mismo cliente con mismo tipo
3. Validar initialBalance >= 0
4. Generar accountNumber único
5. Validar integridad referencial
```

**Para crear Transacción (MÁS CRÍTICO):**
```
1. Validar que accountId existe
2. Validar que cuenta está ACTIVE
   └─ Si está FROZEN o INACTIVE: lanzar AccountFrozenException
3. Validar que amount > 0
4. Si WITHDRAWAL:
   ├─ Leer currentBalance dentro de misma transacción
   ├─ Validar currentBalance >= amount
   │  └─ Si NO: lanzar InsufficientBalanceException
   ├─ Decrementar currentBalance
   └─ Guardar transacción
5. Si DEPOSIT:
   ├─ Incrementar currentBalance
   └─ Guardar transacción
6. Guardar balanceAfter
7. Marcar como COMPLETED
8. COMMIT transacción (toda operación debe ser atómica)
```

### 3.4 RF-004: Reportes de Estado de Cuenta (F4 - Advanced)

#### Descripción
Generar un reporte detallado del estado de cuenta especificando un rango de fechas y cliente.

#### Endpoints:
```
GET /api/v1/reports/account-statement
- Description: Generar reporte de estado de cuenta
- Status Code: 200 OK
- Query Parameters: 
  * clientId=XXX (required)
  * startDate=YYYY-MM-DD (required)
  * endDate=YYYY-MM-DD (required)
- Response: AccountStatementDTO
- Business Logic:
  * Validar que clientId existe
  * Obtener todas las cuentas del cliente
  * Para cada cuenta:
    ├─ Obtener transacciones en rango de fechas
    ├─ Calcular saldo inicial (balance en startDate)
    ├─ Listar movimientos ordenados por fecha
    └─ Incluir saldo actual
  * Formato JSON estructurado
```

#### Response Model:
```json
{
  "reportId": "uuid",
  "generatedDate": "2024-03-10T15:30:45",
  "clientId": "uuid",
  "clientName": "John Doe",
  "period": {
    "startDate": "2024-01-01",
    "endDate": "2024-03-10"
  },
  "accounts": [
    {
      "accountId": "uuid",
      "accountNumber": "478758",
      "accountType": "SAVINGS",
      "status": "ACTIVE",
      "initialBalance": 2000.00,
      "currentBalance": 1425.00,
      "transactions": [
        {
          "transactionDate": "2024-02-10",
          "transactionType": "WITHDRAWAL",
          "amount": 575.00,
          "balanceAfter": 1425.00,
          "description": "ATM Withdrawal"
        },
        {
          "transactionDate": "2024-02-15",
          "transactionType": "DEPOSIT",
          "amount": 200.00,
          "balanceAfter": 1625.00,
          "description": "Salary Deposit"
        }
      ]
    }
  ],
  "totalBalance": 5000.00,
  "totalDeposits": 3000.00,
  "totalWithdrawals": 1200.00
}
```

### 3.5 RF-005: Excepciones Críticas de Negocio

```
1. InsufficientBalanceException
   ├─ Código HTTP: 422 UNPROCESSABLE_ENTITY
   ├─ Mensaje: "Insufficient balance. Available: $XXX, Requested: $YYY"
   └─ Cuando: Se intenta retiro sin saldo suficiente

2. AccountFrozenException
   ├─ Código HTTP: 409 CONFLICT
   ├─ Mensaje: "Account is frozen and cannot accept transactions"
   └─ Cuando: Cuenta está FROZEN o INACTIVE

3. ClientNotFoundException
   ├─ Código HTTP: 404 NOT FOUND
   ├─ Mensaje: "Client not found: {clientId}"
   └─ Cuando: OpenFeign no encuentra cliente en client-service

4. AccountNotFoundException
   ├─ Código HTTP: 404 NOT FOUND
   ├─ Mensaje: "Account not found: {accountId}"
   └─ Cuando: Cuenta no existe

5. DuplicateAccountException
   ├─ Código HTTP: 409 CONFLICT
   ├─ Mensaje: "Client already has an account of this type"
   └─ Cuando: Intenta crear cuenta duplicada

6. InvalidTransactionException
   ├─ Código HTTP: 400 BAD_REQUEST
   ├─ Mensaje: "Transaction amount must be positive"
   └─ Cuando: Amount <= 0
```

---

## 4. REQUISITOS NO FUNCIONALES

### 4.1 Rendimiento (Performance)

| Métrica | Valor Esperado | Justificación |
|---------|----------------|---------------|
| Latencia P95 (GET account) | < 100ms | Lectura simple |
| Latencia P95 (POST transaction) | < 500ms | Incluye validación + DB write |
| Latencia P95 (GET statement) | < 2000ms | Incluye JOIN y agregaciones |
| Throughput (requests/segundo) | ≥ 500 RPS | Soporte a múltiples clientes |
| Disponibilidad (Uptime) | ≥ 99.5% | SLA bancario |
| Response time list con 100K transacciones | < 3000ms | Pagination necesaria |

### 4.2 Escalabilidad

- El servicio debe ser **stateless** (sin estado local)
- Permitir múltiples instancias ejecutándose en paralelo
- Usar connection pooling para BD (HikariCP)
- Soportar horizontal scaling con Docker Compose y/o Kubernetes
- Base de datos debe soportar al menos 1M de transacciones sin degradación

### 4.3 Consistencia de Datos (CRÍTICO)

```
Garantías ACID:
├── Atomicidad: Toda transacción se completa o se revierte
├── Consistencia: Balance siempre es correcto
├── Aislamiento: Evitar dirty reads, phantom reads
└── Durabilidad: Datos persisten después de commit

Implementación:
├── @Transactional en métodos críticos
├── SERIALIZABLE isolation level para transacciones
├── Uso de pessimistic locks si es necesario
└── Validación optimista con versionamiento
```

### 4.4 Confiabilidad

- **Manejo de excepciones:** Todas las excepciones capturadas y retornan HTTP apropiados
- **Retry logic:** Para operaciones de BD (usando Spring Retry o Resilience4j)
- **Transaccionalidad:** Usar @Transactional para operaciones que involucan múltiples cambios
- **Validación:** Validación de entrada en todos los endpoints
- **Consistencia eventual:** Si falla event publishing, reintentar

### 4.5 Seguridad

- **Validación de input:** Prevenir SQL Injection, XSS
- **CORS:** Configurar CORS appropriately
- **Rate limiting:** Limitar requests por cliente para evitar abuse
- **Sanitización de datos:** No exponer información sensible
- **Logs:** No registrar datos sensibles (números de cuenta, balances exactos)
- **Encriptación en tránsito:** HTTPS en producción
- **Validación de cliente:** Verificar que cliente existe antes de operación

### 4.6 Mantenibilidad

- **Clean Code:** Seguir estándares de código limpio
- **Documentación:** Javadocs en todas las clases públicas
- **Logs estructurados:** Usar logging con niveles apropiados
- **Tests:** Cobertura mínima del 80% en servicios

---

## 5. ARQUITECTURA

### 5.1 Diagrama de Arquitectura del Sistema Completo

```
┌──────────────────────────────────────────────────────────────┐
│                    CLIENT-SERVICE                            │
│  (Personas, Clientes)                                        │
│                                                              │
│  ┌─────────────┐  ┌──────────────┐  ┌──────────────┐       │
│  │ Controller  │→ │ Service      │→ │ Repository  │       │
│  └─────────────┘  └──────────────┘  └──────────────┘       │
│                          ↓                                   │
│                   RabbitMQ Publisher                         │
│                   (ClientCreatedEvent,                       │
│                    ClientUpdatedEvent,                       │
│                    ClientDeletedEvent)                       │
└──────────────┬───────────────────────────────────────────────┘
               │
      (RabbitMQ - Events)
      (OpenFeign - REST Calls)
               │
┌──────────────▼───────────────────────────────────────────────┐
│                   ACCOUNT-SERVICE                            │
│  (Cuentas, Movimientos, Reportes)                            │
│                                                              │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ HTTP Controllers Layer                              │   │
│  │ ├─ AccountController                                │   │
│  │ ├─ TransactionController                            │   │
│  │ └─ AccountStatementController                       │   │
│  └────────────┬────────────────────────────────────────┘   │
│               │                                             │
│  ┌────────────▼────────────────────────────────────────┐   │
│  │ Service Layer (Business Logic)                      │   │
│  │ ├─ IAccountService → AccountServiceImpl             │   │
│  │ ├─ ITransactionService → TransactionServiceImpl     │   │
│  │ └─ IAccountStatementService → StatementServiceImpl │   │
│  └────────────┬────────────────────────────────────────┘   │
│               │                                             │
│  ┌────────────┼────────────────────────────────────────┐   │
│  │            │                                        │   │
│  │  ┌─────────▼──────┐              ┌────────────┐   │   │
│  │  │ OpenFeign      │              │ RabbitMQ   │   │   │
│  │  │ ClientService  │              │ Listener   │   │   │
│  │  │ (sync REST)    │              │ (async)    │   │   │
│  │  └────────────────┘              └────────────┘   │   │
│  │                                                   │   │
│  │  ┌──────────────────────────────────────────┐    │   │
│  │  │ Repository Layer (Data Access)           │    │   │
│  │  │ ├─ AccountRepository                     │    │   │
│  │  │ ├─ TransactionRepository                 │    │   │
│  │  │ └─ Custom JPQL/SQL Queries               │    │   │
│  │  └──────────┬───────────────────────────────┘    │   │
│  │             │                                    │   │
│  │  ┌──────────▼───────────────────────────────┐    │   │
│  │  │ Persistence Layer (JPA/Hibernate)        │    │   │
│  │  │ ├─ Account Entity                        │    │   │
│  │  │ └─ Transaction Entity                    │    │   │
│  │  └──────────┬───────────────────────────────┘    │   │
│  │             │                                    │   │
│  │  ┌──────────▼───────────────────────────────┐    │   │
│  │  │ MySQL Database (account_db)              │    │   │
│  │  │ ├─ accounts table                        │    │   │
│  │  │ ├─ transactions table                    │    │   │
│  │  │ └─ Índices para performance              │    │   │
│  │  └──────────────────────────────────────────┘    │   │
│  │                                                   │   │
│  └───────────────────────────────────────────────────┘   │
│                                                          │
│  ┌──────────────────────────────────────────────────┐   │
│  │ Exception Handling (Global Exception Handler)    │   │
│  │ ├─ InsufficientBalanceException                  │   │
│  │ ├─ AccountFrozenException                        │   │
│  │ ├─ ClientNotFoundException                       │   │
│  │ └─ Mapeo a HTTP Response codes                   │   │
│  └──────────────────────────────────────────────────┘   │
│                                                          │
│  ┌──────────────────────────────────────────────────┐   │
│  │ Event Publishing (Publisher)                     │   │
│  │ ├─ AccountCreatedEvent                           │   │
│  │ ├─ TransactionCompletedEvent                     │   │
│  │ └─ RabbitMQ Exchange/Queue                       │   │
│  └──────────────────────────────────────────────────┘   │
└──────────────────────────────────────────────────────────┘
```

### 5.2 Flujo de Transacción (El más crítico)

```
Usuario solicita: POST /api/v1/transactions
                   {accountId, type: WITHDRAWAL, amount: 575}
                   │
                   ▼
         1. Validación DTO
            ├─ accountId NOT NULL
            ├─ type NOT NULL
            └─ amount > 0
                   │
                   ▼
         2. TransactionController
            └─ Llama TransactionService.create()
                   │
                   ▼
         3. TransactionService (@Transactional - CRITICAL)
            ├─ Validar que Account existe
            ├─ Validar que Account.status = ACTIVE
            │
            ├─ Si WITHDRAWAL:
            │  ├─ READ currentBalance (within transaction)
            │  ├─ Comparar: currentBalance >= amount?
            │  │  ├─ NO: THROW InsufficientBalanceException
            │  │  └─ YES: Continuar
            │  ├─ Calcular: newBalance = currentBalance - amount
            │  ├─ UPDATE Account.currentBalance = newBalance
            │  └─ Guardar Transaction (COMPLETED)
            │
            ├─ Si DEPOSIT:
            │  ├─ Calcular: newBalance = currentBalance + amount
            │  ├─ UPDATE Account.currentBalance = newBalance
            │  └─ Guardar Transaction (COMPLETED)
            │
            ├─ SET Transaction.balanceAfter = newBalance
            ├─ COMMIT (toda operación es atómica)
            │
            ▼
         4. Publicar evento
            └─ TransactionCompletedEvent → RabbitMQ
                   │
                   ▼
         5. Response HTTP 201 CREATED
            └─ ReturnTransactionDTO
```

### 5.3 Flujo de Comunicación Inter-servicios

```
account-service NECESITA CREAR CUENTA
              │
              ▼
    1. Validar que cliente existe
       ├─ OpenFeign ClientServiceClient.getClient(clientId)
       ├─ HTTP GET http://client-service:8081/api/v1/clients/{id}
       │
       ├─ Si 200 OK: Cliente existe ✅
       │
       └─ Si 404 NOT FOUND: 
          └─ THROW ClientNotFoundException ❌
                │
                ▼
    2. Si OK, crear cuenta
                │
                ▼
    3. Escuchar cambios de cliente
       ├─ RabbitMQ Queue: account-service-client-events
       ├─ Topics: client.created, client.updated, client.deleted
       │
       ├─ Si ClientDeletedEvent:
       │  └─ Marcar cuentas del cliente como INACTIVE
       │
       └─ Si ClientUpdatedEvent:
          └─ Actualizar cache de cliente (opcional)
```

---

## 6. TECNOLOGÍA STACK

### 6.1 Dependencias Requeridas

```xml
<!-- Spring Boot Web (REST APIs) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>

<!-- Spring Data JPA (Persistencia) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>

<!-- MySQL Driver (Base de datos) -->
<dependency>
    <groupId>mysql</groupId>
    <artifactId>mysql-connector-java</artifactId>
    <version>8.0.33</version>
</dependency>

<!-- Lombok (Clean Code) -->
<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <version>1.18.30</version>
    <scope>provided</scope>
</dependency>

<!-- Validation (Validación de datos) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>

<!-- Spring AMQP (RabbitMQ - Eventos asincronos) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-amqp</artifactId>
</dependency>

<!-- Spring Cloud OpenFeign (Comunicación síncrona con client-service) -->
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-openfeign</artifactId>
    <version>4.0.4</version>
</dependency>

<!-- MapStruct (Mapeo Entity ↔ DTO) -->
<dependency>
    <groupId>org.mapstruct</groupId>
    <artifactId>mapstruct</artifactId>
    <version>1.5.5.Final</version>
</dependency>

<dependency>
    <groupId>org.mapstruct</groupId>
    <artifactId>mapstruct-processor</artifactId>
    <version>1.5.5.Final</version>
    <scope>provided</scope>
</dependency>

<!-- Resilience4j (Circuit Breaker para OpenFeign) -->
<dependency>
    <groupId>io.github.resilience4j</groupId>
    <artifactId>resilience4j-spring-boot3</artifactId>
    <version>2.1.0</version>
</dependency>

<dependency>
    <groupId>io.github.resilience4j</groupId>
    <artifactId>resilience4j-circuitbreaker</artifactId>
    <version>2.1.0</version>
</dependency>

<dependency>
    <groupId>io.github.resilience4j</groupId>
    <artifactId>resilience4j-retry</artifactId>
    <version>2.1.0</version>
</dependency>

<!-- Spring Boot Test (Pruebas) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>

<!-- AssertJ (Assertions mejoradas) -->
<dependency>
    <groupId>org.assertj</groupId>
    <artifactId>assertj-core</artifactId>
    <scope>test</scope>
</dependency>

<!-- Testcontainers (Tests con contenedores Docker) -->
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>testcontainers</artifactId>
    <version>1.19.3</version>
    <scope>test</scope>
</dependency>

<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>mysql</artifactId>
    <version>1.19.3</version>
    <scope>test</scope>
</dependency>

<!-- Actuator (Monitoreo y health checks) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>

<!-- DevTools (Hot reload) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-devtools</artifactId>
    <scope>runtime</scope>
</dependency>
```

### 6.2 Configuración Maven (pom.xml)

```xml
<!-- IMPORTANTE: Spring Cloud BOM -->
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>2023.0.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

### 6.3 Propiedades de Configuración (application.yml)

```yaml
spring:
  application:
    name: account-service
  
  # JPA / Hibernate Configuration
  jpa:
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQL8Dialect
        format_sql: true
        jdbc:
          batch_size: 20
          fetch_size: 50
        order_inserts: true
        order_updates: true
    show-sql: false
    open-in-view: false
  
  # DataSource Configuration
  datasource:
    url: jdbc:mysql://localhost:3306/account_db?useSSL=false&serverTimezone=UTC
    username: root
    password: password
    driver-class-name: com.mysql.cj.jdbc.Driver
    hikari:
      maximum-pool-size: 20  # Más alto que client-service (más transacciones)
      minimum-idle: 5
      connection-timeout: 20000
      idle-timeout: 300000
      max-lifetime: 1200000
  
  # RabbitMQ Configuration
  rabbitmq:
    host: localhost
    port: 5672
    username: guest
    password: guest
    virtual-host: /
    listener:
      simple:
        concurrency: 3
        max-concurrency: 5
        prefetch: 1
  
  # Jackson Configuration
  jackson:
    serialization:
      write-dates-as-timestamps: false
      indent-output: true
    deserialization:
      fail-on-unknown-properties: false

# Server Configuration
server:
  port: 8082
  servlet:
    context-path: /api
  compression:
    enabled: true
    min-response-size: 1024

# Logging Configuration
logging:
  level:
    root: INFO
    com.tcs.intern: DEBUG
    org.springframework.web: WARN
    org.hibernate.SQL: DEBUG
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss} - %msg%n"
    file: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n"
  file:
    name: logs/account-service.log
    max-size: 10MB
    max-history: 10

# Actuator Configuration
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
  endpoint:
    health:
      show-details: when-authorized

# OpenFeign Configuration
feign:
  client:
    config:
      default:
        connect-timeout: 5000
        read-timeout: 5000
        logger-level: BASIC
  circuitbreaker:
    enabled: true

# Resilience4j Circuit Breaker Configuration
resilience4j:
  circuitbreaker:
    instances:
      clientServiceClient:
        registerHealthIndicator: true
        slidingWindowSize: 10
        failureRateThreshold: 50
        wait-duration-in-open-state: 10000
        permitted-number-of-calls-in-half-open-state: 3
        automatic-transition-enabled: true
  retry:
    instances:
      clientServiceClient:
        max-attempts: 3
        wait-duration: 1000
        retry-exceptions:
          - java.net.ConnectException
          - java.net.SocketTimeoutException

# Application Custom Properties
app:
  version: 1.0.0
  name: Account Service Microservice
  client-service:
    url: http://client-service:8081/api/v1
```

---

## 7. PATRONES DE DISEÑO

### 7.1 Repository Pattern

```java
// Interface - Define contrato
public interface IAccountRepository {
    Account save(Account account);
    Optional<Account> findById(UUID accountId);
    List<Account> findByClientId(UUID clientId, Pageable pageable);
    Optional<Account> findByAccountNumber(String accountNumber);
    boolean existsByClientIdAndAccountType(UUID clientId, AccountType type);
    Account update(Account account);
    void delete(UUID accountId);
}

// Implementation
@Repository
public class AccountRepository extends JpaRepositoryImpl implements IAccountRepository {
    
    @Query("""
        SELECT a FROM Account a 
        WHERE a.clientId = :clientId 
        AND a.status = 'ACTIVE'
    """)
    List<Account> findActiveAccountsByClientId(
        @Param("clientId") UUID clientId
    );
}
```

### 7.2 Service Layer Pattern (CRÍTICO)

```java
// Interface - Define contrato de negocio
public interface ITransactionService {
    TransactionDTO createTransaction(CreateTransactionDTO dto);
    TransactionDTO getTransaction(UUID transactionId);
    Page<TransactionDTO> getAllTransactions(Pageable pageable);
    List<TransactionDTO> getAccountTransactions(UUID accountId, LocalDate startDate, LocalDate endDate);
    TransactionDTO reverseTransaction(UUID transactionId);
}

// Implementation - Contiene lógica de negocio CRÍTICA
@Service
@Transactional  // IMPORTANTE: Por defecto, rollback en runtime exceptions
@Slf4j
public class TransactionServiceImpl implements ITransactionService {
    
    @Autowired
    private ITransactionRepository transactionRepository;
    
    @Autowired
    private IAccountRepository accountRepository;
    
    @Autowired
    private ITransactionMapper mapper;
    
    @Autowired
    private TransactionEventPublisher eventPublisher;
    
    /**
     * Crea una transacción y actualiza el saldo de la cuenta.
     * OPERACIÓN ATÓMICA - Si falla, se revierte TODO.
     * 
     * @param dto DTO con datos de la transacción
     * @return TransactionDTO con los datos guardados
     * @throws InsufficientBalanceException si no hay saldo
     * @throws AccountFrozenException si la cuenta no está activa
     */
    @Override
    @Transactional(rollbackFor = Exception.class)  // Rollback en ANY exception
    public TransactionDTO createTransaction(CreateTransactionDTO dto) {
        log.info("Creating transaction for account: {} of type: {}", 
                dto.getAccountId(), dto.getTransactionType());
        
        // 1. Validar que cuenta existe
        Account account = accountRepository.findById(dto.getAccountId())
            .orElseThrow(() -> new AccountNotFoundException(
                String.format("Account not found: %s", dto.getAccountId())
            ));
        
        // 2. Validar que cuenta está ACTIVE
        if (!account.getStatus().equals(AccountStatus.ACTIVE)) {
            throw new AccountFrozenException(
                "Account is frozen or inactive"
            );
        }
        
        // 3. Validar que amount es positivo
        if (dto.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException(
                "Transaction amount must be positive"
            );
        }
        
        // 4. Procesar según tipo de transacción
        if (dto.getTransactionType().equals(TransactionType.WITHDRAWAL)) {
            processWithdrawal(account, dto);
        } else if (dto.getTransactionType().equals(TransactionType.DEPOSIT)) {
            processDeposit(account, dto);
        }
        
        // 5. Crear y guardar transacción
        Transaction transaction = mapper.toEntity(dto);
        transaction.setBalanceAfter(account.getCurrentBalance());
        transaction.setStatus(TransactionStatus.COMPLETED);
        
        Transaction savedTransaction = transactionRepository.save(transaction);
        
        // 6. Publicar evento (después de persistencia)
        eventPublisher.publishTransactionCompletedEvent(
            TransactionCompletedEvent.builder()
                .transactionId(savedTransaction.getTransactionId())
                .accountId(savedTransaction.getAccountId())
                .amount(savedTransaction.getAmount())
                .balanceAfter(savedTransaction.getBalanceAfter())
                .transactionType(savedTransaction.getTransactionType())
                .transactionDate(savedTransaction.getTransactionDate())
                .build()
        );
        
        log.info("Transaction created successfully: {}", 
                savedTransaction.getTransactionId());
        
        return mapper.toDTO(savedTransaction);
    }
    
    /**
     * Procesa un retiro de la cuenta.
     * @param account Cuenta a procesar
     * @param dto DTO de la transacción
     * @throws InsufficientBalanceException si no hay saldo
     */
    private void processWithdrawal(Account account, CreateTransactionDTO dto) {
        BigDecimal currentBalance = account.getCurrentBalance();
        
        // Validar saldo DENTRO de la transacción
        if (currentBalance.compareTo(dto.getAmount()) < 0) {
            log.warn("Insufficient balance for account: {}. Available: {}, Requested: {}",
                    account.getAccountId(), currentBalance, dto.getAmount());
            
            throw new InsufficientBalanceException(
                String.format(
                    "Insufficient balance. Available: $%.2f, Requested: $%.2f",
                    currentBalance, dto.getAmount()
                )
            );
        }
        
        // Restar del saldo
        BigDecimal newBalance = currentBalance.subtract(dto.getAmount());
        account.setCurrentBalance(newBalance);
        accountRepository.save(account);  // UPDATE within transaction
        
        log.debug("Withdrawal processed. New balance: {}", newBalance);
    }
    
    /**
     * Procesa un depósito a la cuenta.
     * @param account Cuenta a procesar
     * @param dto DTO de la transacción
     */
    private void processDeposit(Account account, CreateTransactionDTO dto) {
        BigDecimal currentBalance = account.getCurrentBalance();
        
        // Sumar al saldo
        BigDecimal newBalance = currentBalance.add(dto.getAmount());
        account.setCurrentBalance(newBalance);
        accountRepository.save(account);  // UPDATE within transaction
        
        log.debug("Deposit processed. New balance: {}", newBalance);
    }
}
```

### 7.3 DTO y Mapeo (Mapper Pattern)

```java
// DTOs para crear
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTransactionDTO {
    
    @NotNull(message = "Account ID is required")
    private UUID accountId;
    
    @NotNull(message = "Transaction type is required")
    @Enumerated(EnumType.STRING)
    private TransactionType transactionType;
    
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be positive")
    @DecimalMax(value = "999999999.99", message = "Amount is too large")
    private BigDecimal amount;
    
    @Size(max = 255, message = "Description cannot exceed 255 characters")
    private String description;
}

// Mapper Interface
@Mapper(componentModel = "spring")
public interface ITransactionMapper {
    TransactionDTO toDTO(Transaction transaction);
    Transaction toEntity(CreateTransactionDTO dto);
    List<TransactionDTO> toDTOList(List<Transaction> transactions);
}
```

### 7.4 Circuit Breaker Pattern (para OpenFeign)

```java
@FeignClient(
    name = "client-service",
    url = "${app.client-service.url}",
    configuration = ClientServiceFeignConfig.class
)
public interface IClientServiceClient {
    
    @GetMapping("/clients/{clientId}")
    @CircuitBreaker(
        name = "clientServiceClient",
        fallbackMethod = "fallbackGetClient"
    )
    @Retry(
        name = "clientServiceClient"
    )
    ClientDTO getClient(@PathVariable UUID clientId);
    
    // Fallback si falla
    default ClientDTO fallbackGetClient(UUID clientId, Exception ex) {
        log.warn("Circuit breaker activated for client: {}", clientId);
        throw new ServiceUnavailableException(
            "Client service is temporarily unavailable"
        );
    }
}
```

### 7.5 Event Publishing Pattern

```java
@Component
@Slf4j
public class TransactionEventPublisher {
    
    @Autowired
    private RabbitTemplate rabbitTemplate;
    
    public void publishTransactionCompletedEvent(TransactionCompletedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                "account-service-exchange",
                "transaction.completed",
                event
            );
            log.info("Event published: TransactionCompletedEvent for transaction: {}", 
                    event.getTransactionId());
        } catch (Exception ex) {
            log.error("Failed to publish TransactionCompletedEvent", ex);
            // En producción: implementar retry logic
            throw ex;
        }
    }
}
```

### 7.6 Event Listening Pattern (RabbitMQ)

```java
@Component
@Slf4j
public class ClientEventListener {
    
    @Autowired
    private IAccountRepository accountRepository;
    
    /**
     * Escucha eventos cuando un cliente es eliminado.
     * Marca todas sus cuentas como INACTIVE.
     */
    @RabbitListener(queues = "account-service-client-deleted-queue")
    public void handleClientDeletedEvent(ClientDeletedEvent event) {
        log.info("Received ClientDeletedEvent for client: {}", event.getClientId());
        
        try {
            // Encontrar todas las cuentas del cliente
            List<Account> accounts = accountRepository.findByClientId(
                event.getClientId(), 
                Pageable.unpaged()
            ).getContent();
            
            // Marcar como INACTIVE
            accounts.forEach(account -> {
                account.setStatus(AccountStatus.INACTIVE);
                accountRepository.save(account);
            });
            
            log.info("Marked {} accounts as INACTIVE for client: {}", 
                    accounts.size(), event.getClientId());
        } catch (Exception ex) {
            log.error("Error processing ClientDeletedEvent", ex);
            throw new RuntimeException("Failed to process client deletion event", ex);
        }
    }
}
```

---

## 8. ESTÁNDARES DE CÓDIGO

### 8.1 Convenciones de Nomenclatura (TCS)

```
Package:        com.tcs.intern.accountservice.<capa>
Classes:        PascalCase (AccountService, TransactionController)
Methods:        camelCase (createAccount, processWithdrawal)
Variables:      camelCase (accountId, currentBalance)
Constants:      UPPER_SNAKE_CASE (DEFAULT_PAGE_SIZE, MAX_AMOUNT)
Database:       snake_case (account_id, current_balance)
Enums:          PascalCase values (ACTIVE, FROZEN, WITHDRAWAL, DEPOSIT)
```

### 8.2 Estructura de Archivos

```
src/main/java/com/tcs/intern/accountservice/
├── config/
│   ├── RabbitMQConfig.java
│   ├── JpaConfig.java
│   ├── FeignConfig.java
│   └── SecurityConfig.java
├── controller/
│   ├── AccountController.java
│   ├── TransactionController.java
│   └── AccountStatementController.java
├── service/
│   ├── contract/
│   │   ├── IAccountService.java
│   │   ├── ITransactionService.java
│   │   └── IAccountStatementService.java
│   └── impl/
│       ├── AccountServiceImpl.java
│       ├── TransactionServiceImpl.java
│       └── AccountStatementServiceImpl.java
├── repository/
│   ├── AccountRepository.java
│   └── TransactionRepository.java
├── entity/
│   ├── Account.java
│   └── Transaction.java
├── dto/
│   ├── AccountDTO.java
│   ├── CreateAccountDTO.java
│   ├── UpdateAccountDTO.java
│   ├── TransactionDTO.java
│   ├── CreateTransactionDTO.java
│   ├── UpdateTransactionDTO.java
│   ├── AccountStatementDTO.java
│   └── AccountStatementDetailDTO.java
├── mapper/
│   ├── IAccountMapper.java
│   └── ITransactionMapper.java
├── exception/
│   ├── InsufficientBalanceException.java
│   ├── AccountFrozenException.java
│   ├── ClientNotFoundException.java
│   ├── DuplicateAccountException.java
│   ├── InvalidTransactionException.java
│   └── GlobalExceptionHandler.java
├── messaging/
│   ├── event/
│   │   ├── TransactionCompletedEvent.java
│   │   ├── TransactionReversedEvent.java
│   │   ├── AccountCreatedEvent.java
│   │   └── ClientDeletedEvent.java
│   ├── publisher/
│   │   ├── TransactionEventPublisher.java
│   │   └── AccountEventPublisher.java
│   └── listener/
│       └── ClientEventListener.java
├── client/
│   ├── IClientServiceClient.java
│   └── ClientServiceFeignConfig.java
├── validator/
│   └── TransactionValidator.java
├── constant/
│   └── MessageConstants.java
├── enums/
│   ├── AccountStatus.java
│   ├── AccountType.java
│   ├── TransactionType.java
│   └── TransactionStatus.java
└── AccountServiceApplication.java

src/main/resources/
├── application.yml
├── application-docker.yml
└── db/
    └── migration/
        └── V1__Initial_Schema.sql

src/test/java/com/tcs/intern/accountservice/
├── service/
│   ├── TransactionServiceImplTest.java
│   └── AccountServiceImplTest.java
├── controller/
│   ├── TransactionControllerTest.java
│   └── AccountControllerTest.java
├── repository/
│   ├── TransactionRepositoryTest.java
│   └── AccountRepositoryTest.java
├── integration/
│   ├── TransactionServiceIntegrationTest.java
│   └── AccountStatementControllerIntegrationTest.java
└── messaging/
    └── ClientEventListenerTest.java
```

### 8.3 Convenciones de Código Java

#### Entidades (CRÍTICAS)

```java
// ✅ CORRECTO
@Entity
@Table(name = "accounts", indexes = {
    @Index(name = "idx_client_id", columnList = "client_id"),
    @Index(name = "idx_account_number", columnList = "account_number"),
    @Index(name = "idx_status", columnList = "status")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Account {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "account_id")
    private UUID accountId;
    
    @Column(name = "account_number", unique = true, nullable = false, length = 20)
    private String accountNumber;
    
    @Column(name = "client_id", nullable = false)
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
    
    @OneToMany(mappedBy = "account", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Transaction> transactions = new ArrayList<>();
}

// ✅ CORRECTO - Transaction Entity
@Entity
@Table(name = "transactions", indexes = {
    @Index(name = "idx_account_id", columnList = "account_id"),
    @Index(name = "idx_transaction_date", columnList = "transaction_date")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "transaction_id")
    private UUID transactionId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;
    
    @Column(name = "transaction_date", nullable = false)
    private LocalDateTime transactionDate;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 20)
    private TransactionType transactionType;
    
    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;
    
    @Column(name = "balance_after", nullable = false, precision = 15, scale = 2)
    private BigDecimal balanceAfter;
    
    @Column(name = "description", length = 255)
    private String description;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TransactionStatus status;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    @UpdateTimestamp
    private LocalDateTime updatedAt;
    
    @Version  // Optimistic locking para evitar race conditions
    private Long version;
}
```

#### Métodos de Servicio (CRÍTICOS)

```java
// ✅ CORRECTO - Con manejo de excepciones
@Service
@Transactional
public class TransactionServiceImpl implements ITransactionService {
    
    @Override
    @Transactional(rollbackFor = Exception.class)  // Rollback en cualquier exception
    public TransactionDTO createTransaction(CreateTransactionDTO dto) {
        try {
            // Validación y procesamiento
            Account account = accountRepository.findById(dto.getAccountId())
                .orElseThrow(() -> new AccountNotFoundException(
                    String.format("Account not found: %s", dto.getAccountId())
                ));
            
            // Guardar dentro de transacción
            Transaction transaction = transactionRepository.save(mappedTransaction);
            
            // Publicar evento después de persistencia
            eventPublisher.publishEvent(transaction);
            
            return mapper.toDTO(transaction);
        } catch (InsufficientBalanceException | AccountFrozenException ex) {
            log.warn("Business validation error: {}", ex.getMessage());
            throw ex;  // Re-throw business exceptions
        } catch (Exception ex) {
            log.error("Unexpected error creating transaction", ex);
            throw new TransactionException("Failed to create transaction", ex);
        }
    }
}

// ❌ INCORRECTO
public class TransactionService {
    
    public TransactionDTO create(CreateTransactionDTO dto) {
        // Sin @Transactional
        Account account = accountRepository.findById(dto.getAccountId()).get();  // NPE risk
        account.setCurrentBalance(account.getCurrentBalance().subtract(dto.getAmount()));
        // Sin validación de saldo
        // Sin publicación de eventos
        return mapper.toDTO(transactionRepository.save(mappedTransaction));
    }
}
```

### 8.4 Clean Code Principles

| Principio | Implementación |
|-----------|----------------|
| **Atomicidad Transaccional** | Usar @Transactional con rollbackFor = Exception.class |
| **Validación de Negocio** | En Service, nunca en Controller |
| **Excepciones Personalizadas** | Lanzar excepciones específicas del negocio |
| **Logging Estratégico** | En puntos críticos: entrada, salida, errores |
| **Sin State Global** | Servicios stateless |
| **Nombres Significativos** | `processWithdrawal()` no `pw()` |
| **Funciones Pequeñas** | Máximo 20 líneas |
| **Manejo de Errores** | No devolver null, lanzar excepciones |

---

## 9. GESTIÓN DE EXCEPCIONES

### 9.1 Excepciones Personalizadas

```java
// Clase base
public abstract class BusinessException extends RuntimeException {
    private final String errorCode;
    private final HttpStatus httpStatus;
    
    public BusinessException(String message, String errorCode, HttpStatus httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }
}

// Excepciones específicas
public class InsufficientBalanceException extends BusinessException {
    public InsufficientBalanceException(String message) {
        super(message, "INSUFFICIENT_BALANCE", HttpStatus.UNPROCESSABLE_ENTITY);
    }
}

public class AccountFrozenException extends BusinessException {
    public AccountFrozenException(String message) {
        super(message, "ACCOUNT_FROZEN", HttpStatus.CONFLICT);
    }
}

public class ClientNotFoundException extends BusinessException {
    public ClientNotFoundException(String message) {
        super(message, "CLIENT_NOT_FOUND", HttpStatus.NOT_FOUND);
    }
}

public class DuplicateAccountException extends BusinessException {
    public DuplicateAccountException(String message) {
        super(message, "DUPLICATE_ACCOUNT", HttpStatus.CONFLICT);
    }
}

public class InvalidTransactionException extends BusinessException {
    public InvalidTransactionException(String message) {
        super(message, "INVALID_TRANSACTION", HttpStatus.BAD_REQUEST);
    }
}

public class ServiceUnavailableException extends BusinessException {
    public ServiceUnavailableException(String message) {
        super(message, "SERVICE_UNAVAILABLE", HttpStatus.SERVICE_UNAVAILABLE);
    }
}
```

### 9.2 Global Exception Handler

```java
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    
    @ExceptionHandler(InsufficientBalanceException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientBalance(
            InsufficientBalanceException ex) {
        log.warn("Insufficient balance: {}", ex.getMessage());
        ErrorResponse error = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.UNPROCESSABLE_ENTITY.value())
            .error("Insufficient Balance")
            .errorCode("INSUFFICIENT_BALANCE")
            .message(ex.getMessage())
            .build();
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(error);
    }
    
    @ExceptionHandler(AccountFrozenException.class)
    public ResponseEntity<ErrorResponse> handleAccountFrozen(
            AccountFrozenException ex) {
        log.warn("Account frozen: {}", ex.getMessage());
        ErrorResponse error = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.CONFLICT.value())
            .error("Account Frozen")
            .errorCode("ACCOUNT_FROZEN")
            .message(ex.getMessage())
            .build();
        return ResponseEntity