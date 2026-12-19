# SlotSync — System Architecture

## 1. High-Level Architecture

```mermaid
flowchart TD
    C[Client / JMeter] --> S[Spring Security - JWT and RBAC]

    subgraph APP[Spring Boot Container]
        S --> A[REST Controllers]
        A --> B[Service Layer]
        B --> R[Spring Data JPA Repositories]
        E[Reservation Expiry Scheduler] --> R
    end

    R --> D[(PostgreSQL 17)]
    D --> V[(Persistent Docker Volume)]
    F[Flyway Migrations] --> D
```

SlotSync follows a layered monolithic architecture. Controllers handle HTTP requests, services enforce business rules and transaction boundaries, and repositories communicate with PostgreSQL.

## 2. Database Design

```mermaid
erDiagram
    USERS ||--o{ RESERVATIONS : makes
    RESOURCES ||--o{ SLOTS : contains
    SLOTS ||--o{ RESERVATIONS : has

    USERS {
        bigint id PK
        varchar name
        varchar email UK
        varchar password_hash
        varchar role
        timestamptz created_at
    }

    RESOURCES {
        bigint id PK
        varchar name UK
        varchar description
        boolean active
        timestamptz created_at
    }

    SLOTS {
        bigint id PK
        bigint resource_id FK
        timestamptz start_time
        timestamptz end_time
        timestamptz created_at
    }

    RESERVATIONS {
        bigint id PK
        bigint user_id FK
        bigint slot_id FK
        varchar status
        varchar idempotency_key
        timestamptz created_at
        timestamptz expires_at
    }
```

A slot can have multiple historical reservations but at most one confirmed reservation at any time.

## 3. Concurrent Booking Flow

```mermaid
sequenceDiagram
    participant A as Request A
    participant B as Request B
    participant S as Reservation Service
    participant DB as PostgreSQL

    A->>S: Reserve slot
    S->>DB: Transaction A acquires slot lock
    B->>S: Reserve same slot
    S->>DB: Transaction B attempts slot lock
    Note over DB: Transaction B waits
    S->>DB: Transaction A checks availability
    S->>DB: Insert reservation and commit
    S-->>A: HTTP 201 Created
    DB-->>S: Transaction B acquires lock
    S->>DB: Check confirmed reservation
    S-->>B: HTTP 409 Conflict
```

The winner depends on which transaction acquires the lock first. The database partial unique index acts as a final integrity safeguard.

## 4. Reservation Lifecycle

```mermaid
stateDiagram-v2
    [*] --> CONFIRMED
    CONFIRMED --> CANCELLED: User cancellation before slot starts
    CONFIRMED --> EXPIRED: Slot end time reached and scheduler runs
    CANCELLED --> [*]
    EXPIRED --> [*]
```

## 5. Engineering Decisions

- Pessimistic locking serializes conflicting booking requests.
- Shared resource locks coordinate bookings and resource deactivation.
- GiST exclusion constraints prevent overlapping resource slots.
- Idempotency keys are scoped to individual users.
- Repeated requests with the same key and slot return the existing reservation's current state.
- PostgreSQL constraints enforce integrity even when application-level checks race.
- UTC timestamps simplify time handling across environments.
- Docker Compose provides an isolated and reproducible local deployment.
- GitHub Actions runs automated tests against PostgreSQL.

Availability responses are snapshots, not guarantees. A slot may be booked by another request before the client attempts its reservation.
