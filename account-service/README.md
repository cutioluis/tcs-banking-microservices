# Account Service Microservice

Technical challenge for **TATA Consultancy Services (TCS)**.
Este microservicio gestiona **Cuentas** y **Transacciones** en un sistema bancario. Expone APIs REST, publica eventos de dominio vía RabbitMQ y consume eventos del `client-service`.
Construido con **Java 17** y **Spring Boot 3**, siguiendo principios de arquitectura limpia y prácticas empresariales.


## Overview

El servicio provee:

- Operaciones CRUD para **Account** (cuentas bancarias)
- Operaciones CRUD para **Transaction** (depósitos y retiros)
- **Reversión de transacciones** (DELETE revierte el saldo automáticamente)
- **Estado de cuenta** (reporte RF-004) por rango de fechas
- **Soft delete** para cuentas (cambio de estado a INACTIVE)
- Publicación y consumo de **eventos de dominio** vía RabbitMQ
- Comunicación sincrónica con `client-service` vía **OpenFeign**
- **Circuit Breaker & Retry** con Resilience4j
- **Validación de entrada** y **manejo centralizado de excepciones**
- **Pruebas unitarias**
- Entorno **dockerizado**

---

## Technology Stack

| Component      | Version                     |
|----------------|-----------------------------|
| Java           | 17                          |
| Spring Boot    | 3.x                         |
| Spring Cloud   | 2023.0.0                    |
| MySQL          | 8                           |
| RabbitMQ       | 3                           |
| MapStruct      | 1.5                         |
| Flyway         | gestionado por Spring Boot  |
| Resilience4j   | gestionado por Spring Cloud |
| OpenFeign      | gestionado por Spring Cloud |

---

## Desarrollo local (sin Docker)

### Prerrequisitos

Asegúrate de tener instalado y corriendo:

| Herramienta | Versión mínima | Verificar |
|-------------|----------------|-----------|
| Java (JDK)  | 17             | `java -version` |
| Maven       | 3.8+           | `./mvnw -version` |
| MySQL       | 8.0            | `mysql --version` |
| RabbitMQ    | 3.x            | http://localhost:15672 |

> **Importante:** `account-service` depende de `client-service` vía OpenFeign.
> Debes tener `client-service` corriendo en `http://localhost:8081` antes de iniciar este servicio.

### Orden de arranque recomendado

```
1. MySQL (local)
2. RabbitMQ (local)
3. client-service  →  http://localhost:8081
4. account-service →  http://localhost:8082
```

### Paso 1 — Configurar MySQL

Ejecuta en tu cliente MySQL (como root):

```sql
CREATE DATABASE account_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER 'account_user'@'localhost' IDENTIFIED BY 'account_password';

GRANT ALL PRIVILEGES ON account_db.* TO 'account_user'@'localhost';

FLUSH PRIVILEGES;
```

Verifica la conexión:

```bash
mysql -u account_user -paccount_password account_db -e "SELECT 'OK';"
```

> **Nota:** En local se usa el puerto **3306** (a diferencia de Docker que expone 3307).
> Flyway ejecutará las migraciones automáticamente en el primer arranque.

### Paso 2 — Instalar RabbitMQ (si no está instalado)

**Windows (con Chocolatey):**
```bash
choco install rabbitmq
rabbitmq-service start
```

**Mac (con Homebrew):**
```bash
brew install rabbitmq
brew services start rabbitmq
```

**Linux:**
```bash
sudo apt-get install rabbitmq-server
sudo systemctl start rabbitmq-server
sudo rabbitmq-plugins enable rabbitmq_management
```

Verifica que RabbitMQ está corriendo: http://localhost:15672 (usuario: `guest`, contraseña: `guest`)

### Paso 3 — Levantar client-service

Consulta el README de `client-service` para sus instrucciones. Una vez corriendo, verifica:

```bash
curl http://localhost:8081/actuator/health
# Esperado: {"status":"UP"}
```

### Paso 4 — Levantar account-service

Las propiedades en `src/main/resources/application.yml` ya están configuradas para entorno local:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/account_db
    username: account_user
    password: account_password
  rabbitmq:
    host: localhost
    port: 5672

app:
  client-service:
    url: http://localhost:8081/api/v1
```

Ejecuta con Maven wrapper:

```bash
./mvnw spring-boot:run
```

O empaqueta y ejecuta:

```bash
./mvnw clean package -DskipTests
java -jar target/account-service-0.0.1-SNAPSHOT.jar
```

Verifica que el servicio arrancó correctamente:

```bash
curl http://localhost:8082/actuator/health
# Esperado: {"status":"UP"}
```

---

## Ejecución con Docker

### Requisitos

- Docker Desktop (o Docker Engine)
- Puertos libres en la máquina anfitriona:
    - 3307 — MySQL (account-service, evita conflicto con client-service en 3306)
    - 5672 — RabbitMQ (AMQP)
    - 15672 — RabbitMQ UI
    - 8082 — Aplicación

> **Nota:** El `docker-compose.yml` usa la red `client-service_banking-network` (externa).
> Por tanto, `client-service` debe levantarse primero con su propio `docker-compose`.

### Orden de arranque con Docker

```bash
# 1. Levantar client-service primero (crea la red compartida)
cd ../client-service/client-service
docker-compose up -d

# 2. Levantar account-service
cd ../../account-service/account-service
docker-compose up --build -d
```

### Verificar estado

```bash
docker ps
curl http://localhost:8082/actuator/health
```

---

## REST API

Base URL local: `http://localhost:8082`

### Account Endpoints

| Método | Endpoint                         | Descripción                          |
|--------|----------------------------------|--------------------------------------|
| POST   | /v1/accounts                     | Crear cuenta                         |
| GET    | /v1/accounts                     | Listar cuentas (filtros opcionales)  |
| GET    | /v1/accounts/{accountId}         | Obtener cuenta por ID                |
| PUT    | /v1/accounts/{accountId}         | Actualizar estado de la cuenta       |
| DELETE | /v1/accounts/{accountId}         | Soft delete (marcar como INACTIVE)   |

**Query params para GET /v1/accounts:**

| Param    | Tipo   | Ejemplo          |
|----------|--------|------------------|
| clientId | UUID   | `?clientId=...`  |
| status   | String | `?status=ACTIVE` |
| page     | int    | `?page=0`        |
| size     | int    | `?size=10`       |

Ejemplo de request (crear Account):

```json
{
  "clientId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "accountType": "SAVINGS",
  "initialBalance": 500.00
}
```

Valores válidos para `accountType`: `SAVINGS`, `CHECKING`, `INVESTMENT`

### Transaction Endpoints

| Método | Endpoint                                   | Descripción                                  |
|--------|--------------------------------------------|----------------------------------------------|
| POST   | /v1/transactions                           | Crear transacción (depósito o retiro)        |
| GET    | /v1/transactions                           | Listar transacciones                         |
| GET    | /v1/transactions/{transactionId}           | Obtener transacción por ID                   |
| GET    | /v1/accounts/{accountId}/transactions      | Listar transacciones de una cuenta           |
| PUT    | /v1/transactions/{transactionId}           | Actualizar transacción (solo estado PENDING) |
| DELETE | /v1/transactions/{transactionId}           | Cancelar (PENDING) o revertir (COMPLETED)    |

Ejemplo de request (crear Transaction):

```json
{
  "accountId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "transactionType": "DEPOSIT",
  "amount": 200.00,
  "description": "Depósito inicial"
}
```

Valores válidos para `transactionType`: `DEPOSIT`, `WITHDRAWAL`

### Account Statement Endpoint (RF-004)

| Método | Endpoint                        | Descripción                           |
|--------|---------------------------------|---------------------------------------|
| GET    | /v1/reports/account-statement   | Reporte de estado de cuenta por rango |

**Query params requeridos:**

| Parámetro  | Tipo | Formato      | Ejemplo          |
|------------|------|--------------|------------------|
| clientId   | UUID | UUID         | `?clientId=...`  |
| startDate  | date | `yyyy-MM-dd` | `2024-01-01`     |
| endDate    | date | `yyyy-MM-dd` | `2024-12-31`     |

Ejemplo completo:

```bash
curl "http://localhost:8082/v1/reports/account-statement?clientId=3fa85f64-5717-4562-b3fc-2c963f66afa6&startDate=2024-01-01&endDate=2024-12-31"
```

---

## Reglas de negocio

- **Saldo insuficiente**: un retiro que supere el saldo disponible lanza `InsufficientBalanceException` (HTTP 422).
- **Cuenta no activa**: operaciones sobre cuentas `INACTIVE` o `FROZEN` lanzan `AccountNotActiveException` (HTTP 409).
- **Reversión**: DELETE sobre una transacción COMPLETED crea una transacción inversa (DEPOSIT↔WITHDRAWAL) y marca la original como `FAILED`.
- **Aislamiento transaccional**: las operaciones de escritura usan `SERIALIZABLE` + bloqueo optimista (`@Version`) para prevenir condiciones de carrera.

---

## Event Messaging (RabbitMQ)

### Eventos publicados

El servicio publica eventos al exchange `account-service-exchange` (tipo `topic`).

| Evento               | Routing Key           | Cola                        |
|----------------------|-----------------------|-----------------------------|
| Account created      | account.created       | account-created-queue       |
| Account updated      | account.updated       | account-updated-queue       |
| Account deleted      | account.deleted       | account-deleted-queue       |
| Transaction created  | transaction.completed | transaction-completed-queue |
| Transaction reversed | transaction.reversed  | transaction-reversed-queue  |

### Eventos consumidos

El servicio consume eventos publicados por `client-service`:

| Cola                 | Evento             | Acción                                            |
|----------------------|--------------------|---------------------------------------------------|
| client-deleted-queue | ClientDeletedEvent | Marca todas las cuentas del cliente como INACTIVE |
| client-updated-queue | ClientUpdatedEvent | Log de actualización                              |

---

## Testing

Ejecutar todas las pruebas (no requiere MySQL ni RabbitMQ — usa H2 en memoria):

```bash
./mvnw test
```

Cobertura de pruebas:

| Suite                           | Tests |
|---------------------------------|-------|
| AccountControllerTest           | 5     |
| TransactionServiceImplTest      | 7     |
| AccountServiceImplTest          | 4     |
| ClientEventListenerTest         | 2     |
| AccountServiceApplicationTests  | 1     |
| **Total**                       | **19**|

---

## Health Check

```bash
curl http://localhost:8082/actuator/health
```

Respuesta esperada:

```json
{
  "status": "UP"
}
```

---

## Autor

Luis Cutiopala
Backend Developer

---
