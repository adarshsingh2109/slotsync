# SlotSync

![CI](https://github.com/adarshsingh2109/slotsync/actions/workflows/ci.yaml/badge.svg)

**A concurrency-safe resource reservation backend built with Java, Spring Boot and PostgreSQL.**

SlotSync solves the problem of multiple users attempting to reserve the same university resource, laboratory or facility simultaneously.

## Key Features

- JWT-based authentication and role-based authorization
- Resource and time-slot management
- Transactional reservation and cancellation
- Pessimistic database locking
- Double-booking prevention
- PostgreSQL exclusion constraints for overlapping slots
- Idempotent reservation requests
- Automatic reservation expiration
- Docker Compose deployment
- Automated testing with GitHub Actions

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 25 | Backend development |
| Spring Boot 4.2 | REST API and application framework |
| Spring Security | Authentication and authorization |
| Spring Data JPA | Database persistence |
| PostgreSQL 17 | Relational database |
| Flyway | Versioned database migrations |
| JUnit and Mockito | Automated testing |
| Apache JMeter | Performance benchmarking |
| Docker Compose | Containerized deployment |
| GitHub Actions | Continuous integration |

## System Architecture

```mermaid
flowchart LR
    A[Client] --> B[Spring Security]
    B --> C[REST Controllers]
    C --> D[Transactional Services]
    D --> E[Repositories]
    E --> F[(PostgreSQL)]
```

See [System Architecture](docs/architecture.md) for detailed architecture, database and concurrency diagrams.

## Performance Results

| Metric | 100 Requests | 1,000 Requests |
|---|---:|---:|
| Concurrent threads | 100 | 100 |
| Successful reservations | 1 | 1 |
| Expected booking conflicts | 99 | 999 |
| Duplicate bookings | 0 | 0 |
| Unexpected errors | 0% | 0% |
| Average response time | 1,758 ms | 517 ms |
| P95 response time | 2,564 ms | 1,047 ms |
| Dashboard throughput | 38.11 req/s | 102.85 req/s |

These local contention benchmarks used one authenticated test account and one available slot per run. The 1,000-request test consisted of 100 threads executing 10 requests each.

See [Benchmark Results](benchmarks/README.md) for the methodology and limitations.

## Getting Started

### Prerequisites

- Git
- Docker Desktop or Docker Engine with Compose

### 1. Clone the repository

```bash
git clone https://github.com/adarshsingh2109/slotsync.git
cd slotsync
```

### 2. Configure environment variables

Copy `.env.example` to `.env`.

Set the following values:

- `SLOTSYNC_DB_PASSWORD`: A strong random database password.
- `SLOTSYNC_JWT_SECRET`: A Base64-encoded random 32-byte secret.

On systems with OpenSSL and Bash, generate the file if it does not already exist:

```bash
if [ ! -e .env ]; then
  umask 077
  printf 'SLOTSYNC_DB_PASSWORD=%s\nSLOTSYNC_JWT_SECRET=%s\n' \
    "$(openssl rand -hex 32)" \
    "$(openssl rand -base64 32)" > .env
fi
```

Never commit the actual `.env` file.

### 3. Start the application

```bash
docker compose up --build -d --wait
```

### 4. Check application health

Open:

http://localhost:8080/actuator/health

The API is available at `http://localhost:8080`.

Flyway automatically initializes the database.

### 5. Stop the application

```bash
docker compose down
```

The PostgreSQL volume preserves data. Do not use `down -v` unless you intend to delete the database.

## API Documentation
For a hands-on walkthrough, see the [Local API Demonstration](docs/demo.md).
See [REST API Reference](docs/api.md) for all endpoints, request examples, roles and response status codes.

For local testing, register an account through the API. An administrator can promote a trusted account using the database; there is intentionally no public admin-registration endpoint. Log in again after a role change to receive an updated JWT.

## Automated Testing

13 automated tests cover:

- Reservation lifecycle and invalid state transitions.
- Spring Boot application startup.
- Test database connection.
- Concurrent booking with 20 competing threads.
- Concurrent idempotency with 20 identical requests.

GitHub Actions automatically runs the test suite against a PostgreSQL service on pushes and pull requests targeting main.

To run locally, Java 25 and a PostgreSQL test database named `slotsync_test` on port 5433 are required. Configure `DB_USERNAME`, `DB_PASSWORD` and `JWT_SECRET`, then run:

```powershell
.\mvnw.cmd test
```

The test profile uses a database separate from the development and Docker Compose databases.

## Project Structure

```text
slotsync/
├── src/main/java/com/slotsync/
│   ├── config/
│   ├── controller/
│   ├── dto/
│   ├── entity/
│   ├── repository/
│   ├── scheduler/
│   └── service/
├── src/main/resources/db/migration/
├── src/test/
├── docs/
├── benchmarks/
├── .github/workflows/
├── Dockerfile
├── compose.yaml
└── pom.xml
```

## Current Scope and Future Improvements

SlotSync is a backend portfolio project with a verified local Docker deployment.

Future improvements include:

- Public cloud deployment with HTTPS.
- API rate limiting.
- Refresh tokens and token revocation.
- Pagination and observability.
- Distributed and mixed-workload performance testing.
- Web-based user interface.

## Author

Adarsh Singh

Built as a hands-on backend engineering project focused on concurrency, database integrity and software reliability.
