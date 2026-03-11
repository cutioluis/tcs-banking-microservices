# Client Service Microservice

Technical challenge for **TATA Consultancy Services (TCS)**.
Este microservicio gestiona **Personas** y **Clientes** en un sistema bancario. Expone APIs REST y publica eventos de dominio vía RabbitMQ.
Construido con **Java 17** y **Spring Boot 3**, siguiendo principios de arquitectura limpia y prácticas empresariales.


## Overview

El servicio provee:

- Operaciones CRUD para **Person**
- Operaciones CRUD para **Client**
- **Soft delete** para clientes (cambio de estado a INACTIVE)
- Publicación de **eventos de dominio** vía RabbitMQ
- **Encriptación de contraseñas** con BCrypt
- **Validación de entrada** y **manejo centralizado de excepciones**
- **Pruebas unitarias**
- Entorno **dockerizado**

---

## Technology Stack

| Component   | Version                    |
|-------------|----------------------------|
| Java        | 17                         |
| Spring Boot | 3.x                        |
| MySQL       | 8                          |
| RabbitMQ    | 3                          |
| MapStruct   | 1.5                        |
| Flyway      | gestionado por Spring Boot |
| BCrypt      | gestionado por Spring Boot |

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

> **Nota:** `client-service` no depende de otros microservicios y puede levantarse de forma independiente.

### Paso 1 — Configurar MySQL

Ejecuta en tu cliente MySQL (como root):

```sql
CREATE DATABASE client_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER 'client_user'@'localhost' IDENTIFIED BY 'client_password';

GRANT ALL PRIVILEGES ON client_db.* TO 'client_user'@'localhost';

FLUSH PRIVILEGES;
```

Verifica la conexión:

```bash
mysql -u client_user -pclient_password client_db -e "SELECT 'OK';"
```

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

Las propiedades en `src/main/resources/application.yml` ya están configuradas para entorno local:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/client_db
    username: client_user
    password: client_password
  rabbitmq:
    host: localhost
    port: 5672
```

Ejecuta con Maven wrapper:

```bash
./mvnw spring-boot:run
```

O empaqueta y ejecuta:

```bash
./mvnw clean package -DskipTests
java -jar target/client-service-0.0.1-SNAPSHOT.jar
```

Verifica que el servicio arrancó correctamente:

```bash
curl http://localhost:8081/actuator/health
# Esperado: {"status":"UP"}
```

---

## Ejecución con Docker

### Requisitos

- Docker Desktop (o Docker Engine)
- Puertos libres en la máquina anfitriona:
    - 3306 — MySQL
    - 5672 — RabbitMQ (AMQP)
    - 15672 — RabbitMQ UI
    - 8081 — Aplicación

### Arrancar el entorno

Desde la raíz del proyecto:

```bash
docker-compose up --build -d
```

Verificar:

```bash
docker ps
curl http://localhost:8081/actuator/health
```

---

## REST API

Base URL local: `http://localhost:8081`

### Person Endpoints

| Método | Endpoint                    | Descripción       |
|--------|-----------------------------|-------------------|
| POST   | /api/v1/persons             | Crear person      |
| GET    | /api/v1/persons             | Listar persons    |
| GET    | /api/v1/persons/{personId}  | Obtener person    |
| PUT    | /api/v1/persons/{personId}  | Actualizar person |
| DELETE | /api/v1/persons/{personId}  | Eliminar person   |

Ejemplo de request (crear Person):

```json
{
  "firstName": "John",
  "lastName": "Doe",
  "gender": "MALE",
  "age": 30,
  "identification": "ABC12345",
  "address": "Main Street 123",
  "phone": "+1 555-0100"
}
```

Valores válidos para `gender`: `MALE`, `FEMALE`, `OTHER`

### Client Endpoints

| Método | Endpoint                    | Descripción                          |
|--------|-----------------------------|--------------------------------------|
| POST   | /api/v1/clients             | Crear client                         |
| GET    | /api/v1/clients             | Listar clients                       |
| GET    | /api/v1/clients/{clientId}  | Obtener client                       |
| PUT    | /api/v1/clients/{clientId}  | Actualizar client                    |
| DELETE | /api/v1/clients/{clientId}  | Soft delete (marcar como INACTIVE)   |

**Query params para GET /api/v1/clients:**

| Param  | Tipo   | Ejemplo            |
|--------|--------|--------------------|
| status | String | `?status=ACTIVE`   |
| page   | int    | `?page=0`          |
| size   | int    | `?size=10`         |

Ejemplo de request (crear Client):

```json
{
  "personId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "password": "Passw0rd!"
}
```

---

## Política de contraseñas

La contraseña del cliente debe cumplir:

- Mínimo **8 caracteres**
- Al menos **una letra mayúscula**
- Al menos **un número**
- Al menos **un carácter especial** (`!@#$%^&*`)

Ejemplo válido: `Passw0rd!`

---

## Event Messaging (RabbitMQ)

El servicio publica eventos al exchange `client-service-exchange` (tipo `topic`).

| Evento         | Routing Key    | Cola                 |
|----------------|----------------|----------------------|
| Client created | client.created | client-created-queue |
| Client updated | client.updated | client-updated-queue |
| Client deleted | client.deleted | client-deleted-queue |

---

## Testing

Ejecutar todas las pruebas:

```bash
./mvnw test
```

---

## Health Check

```bash
curl http://localhost:8081/actuator/health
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
