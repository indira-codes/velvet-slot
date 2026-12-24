# VelvetSlot

> Salon appointments without the chaos.

[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring Data JPA](https://img.shields.io/badge/Spring%20Data%20JPA-6DB33F?logo=spring&logoColor=white)](https://spring.io/projects/spring-data-jpa)
[![Hibernate](https://img.shields.io/badge/Hibernate-ORM-59666C?logo=hibernate&logoColor=white)](https://hibernate.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Maven](https://img.shields.io/badge/Maven-Build-C71A36?logo=apachemaven&logoColor=white)](https://maven.apache.org/)
[![Lombok](https://img.shields.io/badge/Lombok-Boilerplate%20Free-FF6A00)](https://projectlombok.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

## Overview

**VelvetSlot** is a REST API for managing salon appointments. It provides full CRUD operations over appointments — customer details, service, date, time, and lifecycle status — with request validation, a consistent error contract, and a clean layered architecture built on Spring Boot 4.2 and Java 21. The application persists data to MySQL through Spring Data JPA and exposes its REST endpoints under `/api/appointments`.

The design prioritizes clarity and maintainability: entities are never leaked to the API surface, business rules live in the service layer, and cross-cutting concerns are handled once by a global exception handler.

---

## System Architecture

```mermaid
graph TB
    subgraph Client["Client"]
        PM["Postman / REST Client"]
    end

    subgraph App["VelvetSlot Application"]
        subgraph Web["Web Layer"]
            C["AppointmentController<br/>/api/appointments"]
            GEH["GlobalExceptionHandler<br/>@RestControllerAdvice"]
        end

        subgraph Service["Service Layer"]
            S["AppointmentService<br/>interface"]
            SI["AppointmentServiceImpl<br/>business logic"]
        end

        subgraph Mapper["Mapping Layer"]
            M["AppointmentMapper<br/>static entity-DTO mapping"]
        end

        subgraph Data["Data Layer"]
            R["AppointmentRepository<br/>JpaRepository"]
            E["Appointment<br/>extends BaseEntity"]
        end

        subgraph CrossCut["Cross-Cutting"]
            DTO["Request / Response DTOs"]
            EX["ResourceNotFoundException<br/>ErrorResponse"]
        end
    end

    subgraph DB["Persistence"]
        MYSQL[("MySQL 8<br/>salon_appointment_db")]
    end

    PM -->|HTTP JSON| C
    C -->|"@Valid"| DTO
    C -->|calls| S
    S -->|implemented by| SI
    SI -->|uses| M
    SI -->|uses| R
    SI -->|throws| EX
    R -->|JPA / Hibernate| E
    E -->|SQL| MYSQL
    C -.->|exceptions| GEH
    SI -.->|exceptions| GEH
    DTO -->|maps via| M
    M -->|builds| E
```

---

## Entity Relationship Diagram

```mermaid
erDiagram
    APPOINTMENT {
        UUID id PK "GeneratedType.UUID"
        string customer_name "not null"
        string customer_phone "not null, 10 digits"
        string service_name "not null"
        date appointment_date "not null, future or present"
        time appointment_time "not null"
        string status "not null, enum STRING PENDING CONFIRMED COMPLETED CANCELLED"
        datetime created_at "updatable = false"
        datetime updated_at "set on update"
    }

    USER {
        UUID id PK "PLANNED - not implemented"
        string email "PLANNED"
        string password "PLANNED, hashed"
        string full_name "PLANNED"
    }

    APPOINTMENT ||--o| USER : "PLANNED assigned_staff_id"
```

> `BaseEntity` is a `@MappedSuperclass` — its `id`, `createdAt`, and `updatedAt` fields are inherited into `appointments` rather than materialized as a separate table. The `USER` entity is shown as planned for context only; it is not part of the current schema.
> 
> ---

## Key Flow Diagrams

### Create Appointment — Happy Path

```mermaid
sequenceDiagram
    autonumber
    participant C as Client (Postman)
    participant AC as AppointmentController
    participant S as AppointmentServiceImpl
    participant M as AppointmentMapper
    participant R as AppointmentRepository
    participant DB as MySQL

    C->>AC: POST /api/appointments (customerName, customerPhone, serviceName, appointmentDate, appointmentTime)
    AC->>AC: @Valid Bean Validation
    alt Validation fails
        AC-->>C: 400 Bad Request (field to message map)
    else Validation passes
        AC->>S: createAppointment(AppointmentRequest)
        S->>M: toEntity(request)
        M-->>S: Appointment (status null)
        S->>S: setStatus(PENDING) + setCreatedAt(now) + setUpdatedAt(now)
        S->>R: save(appointment)
        R->>DB: INSERT INTO appointments
        DB-->>R: persisted row
        R-->>S: Appointment (generated UUID)
        S->>M: toResponse(appointment)
        M-->>S: AppointmentResponse
        S-->>AC: AppointmentResponse
        AC-->>C: 201 Created (id, customerName, status PENDING, etc.)
    end
```

### Get Appointment By ID — Not Found Path

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant AC as AppointmentController
    participant S as AppointmentServiceImpl
    participant R as AppointmentRepository
    participant GEH as GlobalExceptionHandler

    C->>AC: GET /api/appointments/{id}
    AC->>S: getAppointmentById(id)
    S->>R: findById(id)
    R-->>S: Optional.empty()
    S->>GEH: throw ResourceNotFoundException
    GEH-->>AC: 404 ErrorResponse (timestamp, status, error, message, path)
    AC-->>C: 404 Not Found (error JSON)
```

### Update & Delete Appointment Flow

```mermaid
flowchart TD
    A["PUT or DELETE /api/appointments/{id}"] --> B{"findById(id)"}
    B -->|Not found| C["throw ResourceNotFoundException"]
    C --> D["GlobalExceptionHandler"]
    D --> E["404 ErrorResponse JSON"]
    B -->|Found - PUT| F["Update customerName, customerPhone, serviceName, appointmentDate, appointmentTime"]
    F --> G["setUpdatedAt(now)"]
    G --> H["save(appointment)"]
    H --> I["Map to AppointmentResponse"]
    I --> J["200 OK JSON"]
    B -->|Found - DELETE| K["delete(appointment)"]
    K --> L["200 OK - Appointment deleted successfully"]
```

### Request Lifecycle Through Layers

```mermaid
flowchart TD
    A["HTTP Request"] --> B{"Controller @Valid"}
    B -->|Invalid| C["400 Bad Request field-to-message map"]
    B -->|Valid| D["Service Layer"]
    D --> E{"Entity found"}
    E -->|No| F["ResourceNotFoundException"]
    E -->|Yes| G["Mapper Entity to DTO"]
    F --> H["GlobalExceptionHandler"]
    H --> I["404 ErrorResponse JSON"]
    G --> J["200 or 201 Success JSON"]
    D --> K{"Any other error"}
    K -->|Yes| H
    K -->|No| J
```
---

## Tech Stack

### Backend

| Component | Technology | Version | Purpose |
|---|---|---|---|
| Language | Java | 21 | Runtime language |
| Framework | Spring Boot | 4.2.0 | Application foundation |
| Web MVC | Spring Web MVC | via Boot | REST controllers |
| Persistence | Spring Data JPA | via Boot | Repository abstraction |
| ORM | Hibernate | via Boot | Entity-to-SQL mapping |
| Validation | Jakarta Bean Validation | via Boot | Request validation |
| Boilerplate | Lombok | via Boot | Getters, setters, constructors |
| Build | Maven | 3.9+ | Dependency management and build |

### Database

| Component | Technology | Version | Purpose |
|---|---|---|---|
| Database | MySQL | 8 | Primary persistence store |
| Driver | MySQL Connector/J | via Boot | JDBC driver |
| Schema | `salon_appointment_db` | — | `utf8mb4` / `utf8mb4_general_ci` |

### Frontend, Cache, Messaging, Infra

| Component | Technology | Status |
|---|---|---|
| Frontend | None | API-only project |
| Cache | None | Not implemented |
| Messaging | None | Not implemented |
| Docker | None | Not implemented |
| Auth / Security | None | JWT + Signup/Signin planned |

---

## Features

### Appointment CRUD

| Feature | Endpoint | Description |
|---|---|---|
| Create Appointment | `POST /api/appointments` | Creates an appointment with server-assigned `PENDING` status |
| Get All Appointments | `GET /api/appointments` | Returns all appointments as response DTOs |
| Get Appointment By ID | `GET /api/appointments/{id}` | Returns a single appointment or 404 |
| Update Appointment | `PUT /api/appointments/{id}` | Updates customer and service details; status untouched |
| Delete Appointment | `DELETE /api/appointments/{id}` | Deletes an appointment and returns plain-text confirmation |

### Cross-Cutting Features

| Feature | Description |
|---|---|
| Request Validation | `@Valid` on controller; name/phone/service non-blank, phone 10 digits, date future-or-present |
| Global Exception Handling | `@RestControllerAdvice` maps `ResourceNotFoundException` to 404, validation failures to 400, generic to 500 |
| Consistent Error Contract | `ErrorResponse` carries `timestamp`, `status`, `error`, `message`, `path` |
| UUID Primary Keys | Generated by Hibernate via `GenerationType.UUID` |
| BaseEntity Inheritance | `@MappedSuperclass` shares `id`, `createdAt`, `updatedAt` |
| Enum Status | `AppointmentStatus` stored as STRING (`PENDING`, `CONFIRMED`, `COMPLETED`, `CANCELLED`) |
| JSON Property Order | `@JsonPropertyOrder` fixes response field order via Jackson |

---

## API Endpoints

Base URL: `http://localhost:8080`  
Base Path: `/api/appointments`

| Method | Path | Request Body | Success Response | Error Responses |
|---|---|---|---|---|
| `POST` | `/api/appointments` | `AppointmentRequest` JSON | `201 Created` + `AppointmentResponse` | `400` validation, `500` generic |
| `GET` | `/api/appointments` | — | `200 OK` + `AppointmentResponse[]` | `500` generic |
| `GET` | `/api/appointments/{id}` | — | `200 OK` + `AppointmentResponse` | `404` not found, `500` generic |
| `PUT` | `/api/appointments/{id}` | `AppointmentRequest` JSON | `200 OK` + `AppointmentResponse` | `404` not found, `400` validation, `500` generic |
| `DELETE` | `/api/appointments/{id}` | — | `200 OK` + `"Appointment deleted successfully"` | `404` not found, `500` generic |

### Sample Request Bodies

**Create Appointment (`POST /api/appointments`)**

```json
{
  "customerName": "Priya Sharma",
  "customerPhone": "9876543210",
  "serviceName": "Haircut",
  "appointmentDate": "2026-12-20",
  "appointmentTime": "11:00:00"
}
```

**Update Appointment (`PUT /api/appointments/{id}`)**

```json
{
  "customerName": "Priya Sharma",
  "customerPhone": "9876543210",
  "serviceName": "Haircut and Blow Dry",
  "appointmentDate": "2026-12-21",
  "appointmentTime": "12:30:00"
}
```

---

## Standard Response Format

### Success — `AppointmentResponse`

```json
{
  "id": "7a02cb4a-b63d-4d53-8f67-6de481753ad4",
  "customerName": "Priya Sharma",
  "customerPhone": "9876543210",
  "serviceName": "Haircut",
  "appointmentDate": "2026-12-20",
  "appointmentTime": "11:00:00",
  "status": "PENDING",
  "createdAt": "2026-12-19T02:55:24.0730523",
  "updatedAt": "2026-12-19T02:55:24.0730523"
}
```

### Error — `ResourceNotFoundException`

```json
{
  "timestamp": "2026-12-19T02:55:24.073",
  "status": 404,
  "error": "Not Found",
  "message": "Appointment not found with id: 7a02cb4a-b63d-4d53-8f67-6de481753ad4",
  "path": "/api/appointments/7a02cb4a-b63d-4d53-8f67-6de481753ad4"
}
```

### Error — Validation Failure

```json
{
  "customerName": "Customer name must be between 2 and 100 characters",
  "customerPhone": "Customer phone must be a 10-digit number",
  "appointmentDate": "Appointment date cannot be in the past"
}
```
---

## Setup Guide

### Prerequisites

| Tool | Version | Notes |
|---|---|---|
| Java | 21 | Required; `java -version` must report 21 |
| Maven | 3.9+ | Or use the bundled `mvnw` wrapper |
| MySQL | 8 | With MySQL Workbench or CLI access |

### Setup Flow

```mermaid
flowchart LR
    A["Clone Repo"] --> B["Create MySQL DB"]
    B --> C["Configure application.properties"]
    C --> D["Run mvnw spring-boot:run"]
    D --> E["Hibernate creates appointments table"]
    E --> F["Test endpoints on localhost:8080"]
```

### 1. Clone the Repository

```bash
git clone <repository-url>
cd salon-appointment-system
```

### 2. Create the Database

Execute in MySQL Workbench or MySQL CLI:

```sql
CREATE DATABASE salon_appointment_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_general_ci;
```

Optional dedicated application user:

```sql
CREATE USER 'salon_user'@'localhost' IDENTIFIED BY 'your_password';
GRANT ALL PRIVILEGES ON salon_appointment_db.* TO 'salon_user'@'localhost';
FLUSH PRIVILEGES;
```

### 3. Configure Database Connection

Edit `src/main/resources/application.properties`:

```properties
spring.application.name=salon-appointment-system

spring.datasource.url=jdbc:mysql://localhost:3306/salon_appointment_db?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8
spring.datasource.username=root
spring.datasource.password=your_mysql_password
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect
```

### 4. Run the Application

**Windows (PowerShell):**

```powershell
cd D:\salon-appointment-system
.\mvnw.cmd spring-boot:run
```

**macOS / Linux:**

```bash
cd salon-appointment-system
./mvnw spring-boot:run
```

The application starts on `http://localhost:8080`. Hibernate creates the `appointments` table on first run (`ddl-auto=update`).

### 5. Verify

```bash
curl http://localhost:8080/api/appointments
```

Expected: `200 OK` with `[]`.

### Docker

Docker is not configured yet. See Roadmap.

---

## Environment Variables

Current configuration reads credentials from `application.properties`. For shared or CI environments, override using Spring Boot relaxed binding environment variables:

| Variable | Property | Required | Example |
|---|---|---|---|
| `SPRING_DATASOURCE_URL` | `spring.datasource.url` | Yes | `jdbc:mysql://localhost:3306/salon_appointment_db?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8` |
| `SPRING_DATASOURCE_USERNAME` | `spring.datasource.username` | Yes | `root` |
| `SPRING_DATASOURCE_PASSWORD` | `spring.datasource.password` | Yes | `your_mysql_password` |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `spring.jpa.hibernate.ddl-auto` | No | `update` |
| `SERVER_PORT` | `server.port` | No | `8080` |

Example:

```bash
export SPRING_DATASOURCE_URL="jdbc:mysql://localhost:3306/salon_appointment_db?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8"
export SPRING_DATASOURCE_USERNAME="root"
export SPRING_DATASOURCE_PASSWORD="your_mysql_password"
./mvnw spring-boot:run
```

---

## Database Constraints & Indexes

### Table: `appointments`

| Column | Type | Nullable | Constraint | Notes |
|---|---|---|---|---|
| `id` | `BINARY(16)` | No | Primary Key | UUID generated by Hibernate |
| `customer_name` | `VARCHAR(255)` | No | — | Validated `2..100` chars at API layer |
| `customer_phone` | `VARCHAR(255)` | No | — | Validated 10 digits at API layer |
| `service_name` | `VARCHAR(255)` | No | — | Validated `2..100` chars at API layer |
| `appointment_date` | `DATE` | No | — | Validated future-or-present at API layer |
| `appointment_time` | `TIME` | No | — | — |
| `status` | `VARCHAR(255)` | No | — | Enum stored as STRING |
| `created_at` | `DATETIME(6)` | Yes | — | `updatable = false` |
| `updated_at` | `DATETIME(6)` | Yes | — | Set on update |

### Indexes

| Index | Columns | Type | Status |
|---|---|---|---|
| `PRIMARY` | `id` | Clustered | Present (default) |

No secondary indexes yet. Candidate indexes are in the Roadmap.

### Constraints

| Constraint | Status | Note |
|---|---|---|
| Primary key on `id` | Present | UUID |
| `NOT NULL` on business fields | Present | Enforced by `@Column(nullable = false)` |
| Unique on `(customer_phone, appointment_date, appointment_time)` | Not present | Duplicate slots currently possible |
| Foreign keys | None | Single-entity schema |

---

## Design Decisions

### 1. Layered Architecture — Controller, Service, Repository
The controller handles HTTP concerns only; the service layer owns business rules; the repository handles persistence. **Why:** each layer has one reason to change, and business logic can be tested without the web layer.

### 2. Service as Interface + Implementation
`AppointmentService` is an interface with `AppointmentServiceImpl` as the concrete class. **Why:** the controller depends on the contract, not the implementation, keeping future changes trivial and matching Spring's standard wiring pattern.

### 3. DTO Separation — `request` and `response` Packages
Entities are never serialized directly to clients. **Why:** entities carry persistence concerns that should not leak to the API contract, and validation annotations belong on the DTO, not the entity.

### 4. `BaseEntity` as `@MappedSuperclass`
`id`, `createdAt`, and `updatedAt` live in a shared superclass. **Why:** every future entity will need the same audit columns; inheritance avoids duplication and keeps the schema consistent.

### 5. UUID Primary Keys via `GenerationType.UUID`
Identifiers are UUIDs generated by Hibernate, not auto-increment longs. **Why:** UUIDs do not leak record counts, are safe to expose in URLs, and need no database round-trip.

### 6. Enum Stored as `STRING`
`AppointmentStatus` uses `@Enumerated(EnumType.STRING)`. **Why:** ordinal storage breaks silently if enum constants are reordered. STRING keeps the database readable and safe across enum changes.

### 7. Status Is Server-Assigned, Not Client-Supplied
`AppointmentRequest` has no `status` field; service sets `PENDING` on creation. **Why:** clients should not create `COMPLETED` or `CANCELLED` appointments. Lifecycle transitions belong to the server.

### 8. Validation at the Boundary
`@Valid` activates Jakarta Bean Validation annotations on the request DTO. **Why:** invalid input is rejected before reaching the service, keeping business logic free of defensive checks.

### 9. Global Exception Handling via `@RestControllerAdvice`
Exceptions are mapped centrally. **Why:** error responses stay consistent across all endpoints; no scattered `try/catch` in controllers.

### 10. Static Mapper with Private Constructor
`AppointmentMapper` exposes static `toEntity` and `toResponse` methods. **Why:** mapping is stateless and pure; a static utility is simpler than MapStruct or a Spring-managed bean for a single entity.

### 11. Constructor Injection via Lombok `@RequiredArgsConstructor`
Dependencies are `private final` and injected through the generated constructor. **Why:** fields are immutable after construction and dependencies are explicit.

### 12. Timestamps Set in Service Layer
`createdAt` and `updatedAt` are set explicitly in the service. **Why:** keeps the entity free of lifecycle callbacks, making it predictable. If audit consistency becomes an issue across many entities, `@PrePersist`/`@PreUpdate` can be centralized in `BaseEntity` later.

### 13. Explicit JSON Property Order
`@JsonPropertyOrder` on `AppointmentResponse`. **Why:** predictable API output makes client integration and Postman assertions deterministic.

### 14. Validation Error Contract Is a Field Map
Validation failures return a field-to-message map while other errors return `ErrorResponse`. **Why:** a field map is the most useful shape for a form-driven client. Unification is tracked in the Roadmap as a deliberate breaking change.

---

## Testing

### Manual Testing with Postman

Base URL: `http://localhost:8080`

| # | Method | URL | Body | Expected |
|---|---|---|---|---|
| 1 | `POST` | `/api/appointments` | valid JSON | `201` + `status: PENDING` |
| 2 | `GET` | `/api/appointments` | — | `200` + array |
| 3 | `GET` | `/api/appointments/{id}` | — | `200` + object |
| 4 | `PUT` | `/api/appointments/{id}` | updated JSON | `200` + updated object |
| 5 | `DELETE` | `/api/appointments/{id}` | — | `200` + `"Appointment deleted successfully"` |
| 6 | `GET` | `/api/appointments/{random-uuid}` | — | `404` + error JSON |
| 7 | `POST` | `/api/appointments` | invalid JSON | `400` + field errors |

### Automated Tests

The project includes `spring-boot-starter-test` (JUnit, Mockito, AssertJ, Spring Test). Automated test coverage for service and controller layers is planned — see Roadmap.

---

## Project Structure

```
salon-appointment-system
├── pom.xml
├── mvnw
├── mvnw.cmd
├── readme.md
└── src
    ├── main
    │   ├── java
    │   │   └── com
    │   │       └── salon
    │   │           └── appointment
    │   │               ├── SalonAppointmentSystemApplication.java
    │   │               ├── controller
    │   │               │   └── AppointmentController.java
    │   │               ├── dto
    │   │               │   ├── request
    │   │               │   │   └── AppointmentRequest.java
    │   │               │   └── response
    │   │               │       └── AppointmentResponse.java
    │   │               ├── entity
    │   │               │   ├── BaseEntity.java
    │   │               │   ├── Appointment.java
    │   │               │   └── AppointmentStatus.java
    │   │               ├── exception
    │   │               │   ├── GlobalExceptionHandler.java
    │   │               │   ├── ResourceNotFoundException.java
    │   │               │   └── ErrorResponse.java
    │   │               ├── mapper
    │   │               │   └── AppointmentMapper.java
    │   │               ├── repository
    │   │               │   └── AppointmentRepository.java
    │   │               └── service
    │   │                   ├── AppointmentService.java
    │   │                   └── impl
    │   │                       └── AppointmentServiceImpl.java
    │   └── resources
    │       └── application.properties
    └── test
        └── java
            └── com
                └── salon
                    └── appointment
                        └── SalonAppointmentSystemApplicationTests.java
```

### Layer Responsibilities

| Package | Responsibility |
|---|---|
| `controller` | HTTP endpoints, status codes, request validation trigger |
| `dto.request` | Validated inbound payloads |
| `dto.response` | Outbound response payloads |
| `entity` | JPA entities, enum, shared `BaseEntity` |
| `exception` | Custom exceptions, global handler, error response shape |
| `mapper` | Entity-to-DTO and DTO-to-entity conversion |
| `repository` | Spring Data JPA interfaces |
| `service` | Business logic contract |
| `service.impl` | Business logic implementation |

---

## Known Limitations

| Limitation | Impact | Notes |
|---|---|---|
| No authentication or authorization | Any caller can create, read, update, or delete appointments | JWT + Signup/Signin planned |
| No double-booking protection | Two appointments can occupy the same slot | Unique constraint + service check planned |
| No pagination on `GET /api/appointments` | Large result sets returned in full | Spring Data `Pageable` planned |
| No status-transition endpoint | Status cannot move from `PENDING` to `CONFIRMED` etc. via API | `PATCH /{id}/status` planned |
| Inconsistent error contracts | Validation returns field map; other errors return `ErrorResponse` | Unification planned as deliberate breaking change |
| No automated tests | Regressions rely on manual Postman checks | Service and controller tests planned |
| No Docker support | Local setup requires manual MySQL | Compose file planned |
| Credentials in `application.properties` | Not safe for shared environments | Externalize via environment variables |
| No secondary indexes | Queries by phone or date scan the table | Index plan in Roadmap |

---

## Roadmap

| Priority | Item | Description |
|---|---|---|
| High | Signup / Signin + JWT | User entity, BCrypt hashing, `/api/auth/signup`, `/api/auth/signin`, JWT filter, `SecurityConfig` |
| High | Status transition endpoint | `PATCH /api/appointments/{id}/status` with valid-transition rules |
| High | Double-booking prevention | Unique constraint on `(customer_phone, appointment_date, appointment_time)` plus service-level conflict check |
| Medium | Pagination and sorting | `Pageable` on `GET /api/appointments` |
| Medium | Automated tests | JUnit + Mockito for service, MockMvc for controller |
| Medium | Error contract unification | Standardize validation errors onto `ErrorResponse` |
| Medium | Externalized configuration | Move credentials to environment variables, add profiles |
| Low | Docker | `Dockerfile` and `docker-compose.yml` with MySQL |
| Low | Secondary indexes | Index on `customer_phone`, `appointment_date`, `status` |
| Low | OpenAPI documentation | Springdoc OpenAPI + Swagger UI |
| Low | Audit fields via JPA auditing | Centralize `createdAt`/`updatedAt` in `BaseEntity` |

---

## License

This project is licensed under the **MIT License**.

```
MIT License

Copyright (c) 2026 Indira Priyadarshini Nayak

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

---

## Author

**Indira Priyadarshini Nayak**

[![LinkedIn](https://img.shields.io/badge/LinkedIn-Connect-0A66C2?logo=linkedin&logoColor=white)](https://www.linkedin.com/in/indira-priyadarshini-nayak/)
[![GitHub](https://img.shields.io/badge/GitHub-indira--codes-181717?logo=github&logoColor=white)](https://github.com/indira-codes)

- **LinkedIn:** [indira-priyadarshini-nayak](https://www.linkedin.com/in/indira-priyadarshini-nayak/)
- **GitHub:** [@indira-codes](https://github.com/indira-codes)

Built as a fresher-level, industry-standard Spring Boot project demonstrating layered architecture, DTO boundaries, validation, and centralized exception handling.
