# TCS Banking Microservices — Reto Técnico

Solución al reto técnico de **TATA Consultancy Services (TCS)** para el nivel **SemiSenior/Senior**.  
Sistema bancario basado en arquitectura de microservicios con Spring Boot 3, MySQL, RabbitMQ y Docker.

---

## Estructura del Repositorio

```
tcs-banking-microservices/
├── client-service/                             # Microservicio de Clientes y Personas
├── account-service/                            # Microservicio de Cuentas y Transacciones
└── TCS-Banking-System.postman_collection.json  # Colección Postman para pruebas
```

---

## Arquitectura

```
┌─────────────────────────────────────────────────────────┐
│                      API Consumers                       │
└───────────────────────┬─────────────────────────────────┘
                        │ HTTP REST
          ┌─────────────┴──────────────┐
          │                            │
  ┌───────▼──────┐            ┌────────▼──────┐
  │client-service│            │account-service│
  │  :8081       │◄──Feign───►│  :8082        │
  │  MySQL: 3306 │            │  MySQL: 3307  │
  └──────┬───────┘            └───────┬───────┘
         │                            │
         └────────────┬───────────────┘
                      │ RabbitMQ Events
               ┌──────▼──────┐
               │  RabbitMQ   │
               │  :5672      │
               └─────────────┘
```

| Microservicio | Puerto | Base de datos | Responsabilidad |
|---|---|---|---|
| `client-service` | 8081 | MySQL 3306 | Gestión de Personas y Clientes |
| `account-service` | 8082 | MySQL 3307 | Gestión de Cuentas y Transacciones |

---

## Inicio Rápido (Docker — recomendado)

> Requiere Docker Desktop instalado.

```bash
# 1. Levantar client-service
cd client-service
docker-compose up --build -d

# 2. Levantar account-service
cd ../account-service
docker-compose up --build -d
```

Verificar que ambos servicios estén corriendo:

```bash
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
```

---

## Ejecución Local (sin Docker)

Consulta el `README.md` de cada servicio para las instrucciones detalladas:

- [`client-service/README.md`](./client-service/README.md)
- [`account-service/README.md`](./account-service/README.md)

**Requisitos mínimos:**

| Herramienta | Versión |
|---|---|
| JDK | 17+ |
| MySQL | 8 |
| RabbitMQ | 3 |
| Maven | 3.8+ (o usar `mvnw`) |

---

## Colección Postman

El archivo [`TCS-Banking-System.postman_collection.json`](./TCS-Banking-System.postman_collection.json) contiene todos los endpoints organizados por servicio.

**Importar en Postman:**
1. Abrir Postman → `Import`
2. Seleccionar el archivo `TCS-Banking-System.postman_collection.json`
3. Asegurarse de que ambos servicios estén corriendo antes de ejecutar las requests

---

## Stack Tecnológico

| Tecnología | Uso |
|---|---|
| Java 17 | Lenguaje de programación |
| Spring Boot 3.x | Framework principal |
| Spring Cloud OpenFeign | Comunicación sincrónica entre microservicios |
| RabbitMQ 3 | Comunicación asincrónica (eventos de dominio) |
| MySQL 8 | Persistencia relacional |
| Flyway | Migraciones de base de datos |
| MapStruct | Mapeo Entity ↔ DTO |
| Resilience4j | Circuit Breaker y Retry |
| Lombok | Reducción de boilerplate |
| Docker | Contenedores y orquestación |

---

## Patrones Aplicados

- **Arquitectura en capas**: Controller → Service (interface + impl) → Repository
- **DTO Pattern**: separación entre entidades JPA y contratos de API
- **Repository Pattern**: Spring Data JPA
- **Event-Driven Architecture**: publicación y consumo de eventos vía RabbitMQ
- **Circuit Breaker**: Resilience4j para llamadas Feign al `client-service`
- **Optimistic Locking**: `@Version` en transacciones bancarias
- **Pessimistic Locking**: `SELECT ... FOR UPDATE` en operaciones de modificación de saldo
- **Global Exception Handler**: `@RestControllerAdvice` centralizado

---

## Autor

**Luis Cutiopala** — Backend Developer  
Reto Técnico TCS — 2026
