# FinFlow — Digital Wallet & Payments Platform

A production-grade reference backend for a digital wallet: users register, get a
wallet, top it up, withdraw, and send peer-to-peer transfers. Every money
movement is **idempotent**, **concurrency-safe**, **double-entry audited**, and
**reliably evented**.

It exists to demonstrate how a modern enterprise Java stack fits together around
a domain where correctness genuinely matters — money.

---

## Tech stack

| Concern              | Technology                                                        |
|----------------------|-------------------------------------------------------------------|
| Language / runtime   | Java 21, Spring Boot 3.3                                           |
| Web                  | Spring MVC, Bean Validation, RFC 7807 `ProblemDetail` errors      |
| Persistence          | Spring Data JPA / Hibernate, PostgreSQL, Flyway migrations        |
| Security             | Spring Security, stateless JWT (access + refresh), BCrypt         |
| Caching              | Spring Cache over Redis                                           |
| Rate limiting        | Redis token-bucket via an atomic Lua script                       |
| Messaging            | Apache Kafka + the **transactional outbox** pattern               |
| Resilience           | Resilience4j (retry + circuit breaker) on event publication       |
| Observability        | Actuator, Micrometer → Prometheus, Grafana dashboard              |
| API docs             | springdoc OpenAPI / Swagger UI                                    |
| Mapping / boilerplate| MapStruct, Lombok                                                 |
| Testing              | JUnit 5, Mockito, AssertJ, Spring Security Test, Testcontainers   |
| Packaging / ops      | Multi-stage Docker build, Docker Compose, GitHub Actions CI       |

---

## Architecture at a glance

```
            ┌──────────────┐     HTTP/JSON (JWT)
   client ─▶│  Controllers │  /api/v1/auth, /wallet, /payments, /transactions
            └──────┬───────┘
                   ▼
            ┌──────────────┐   business rules, @Transactional
            │   Services   │   PaymentService = the core orchestrator
            └──────┬───────┘
        ┌──────────┼─────────────┬───────────────┐
        ▼          ▼             ▼               ▼
   ┌─────────┐ ┌────────┐  ┌───────────┐   ┌──────────────┐
   │ Wallets │ │ Ledger │  │  Outbox   │   │ Redis cache  │
   │ (locked)│ │(2-entry)│ │  (events) │   │ + rate limit │
   └─────────┘ └────────┘  └─────┬─────┘   └──────────────┘
   PostgreSQL  (one ACID transaction)│
                                     ▼  scheduled relay (Resilience4j)
                               ┌───────────┐      ┌─────────────────────┐
                               │   Kafka   │ ───▶ │ Notification consumer│
                               └───────────┘      └─────────────────────┘
```

### Why these choices

- **Money as integer minor units.** Balances and amounts are stored as `long`
  paise/cents (`MoneyUtil`), never floating point, so arithmetic never drifts.
- **Idempotency keys.** Every payment requires an `Idempotency-Key` header. A
  unique constraint on the transaction table means a retried request returns the
  original result instead of double-charging.
- **Pessimistic locking in a fixed order.** Transfers lock both wallets with
  `SELECT … FOR UPDATE`, always ordered by id, so concurrent transfers can't
  deadlock or lose updates. An optimistic `@Version` column is the backstop.
- **Double-entry ledger.** Each movement writes balanced DEBIT/CREDIT rows that
  net to zero — a tamper-evident audit trail independent of the wallet balance.
- **Transactional outbox.** The domain change and its event are written in the
  *same* DB transaction; a scheduled relay ships pending rows to Kafka. This
  removes the dual-write race and gives at-least-once delivery. The consumer is
  idempotent, so duplicates are harmless.

---

## Running locally

### Option A — everything in Docker (recommended)

```bash
docker compose up --build
```

This starts PostgreSQL, Redis, Kafka, the app, Prometheus and Grafana.

- API:        http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- Prometheus: http://localhost:9090
- Grafana:    http://localhost:3000  (anonymous access enabled)

### Option B — app on the host, infra in Docker

```bash
docker compose up postgres redis kafka
mvn spring-boot:run
```

> Requires JDK 21. Set `JWT_SECRET` (Base64, ≥256-bit) in any real deployment.

---

## Build & test

```bash
mvn clean verify
```

The integration tests use **Testcontainers**, which needs a running Docker
daemon. The pure unit tests (`MoneyUtilTest`, `WalletTest`, `JwtServiceTest`,
`PaymentServiceTest`) run without Docker.

---

## API walkthrough

```bash
# 1. Register (also provisions a wallet)
curl -X POST localhost:8080/api/v1/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"alice@example.com","phone":"9990000001","password":"password123","fullName":"Alice"}'

# 2. Login → returns accessToken + refreshToken
TOKEN=$(curl -s -X POST localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"alice@example.com","password":"password123"}' | jq -r .accessToken)

# 3. Deposit 100.00 (note the Idempotency-Key)
curl -X POST localhost:8080/api/v1/payments/deposit \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: dep-001' \
  -d '{"amount":100.00,"description":"salary"}'

# 4. Check balance
curl localhost:8080/api/v1/wallet -H "Authorization: Bearer $TOKEN"

# 5. Transfer 30.00 to another user
curl -X POST localhost:8080/api/v1/payments/transfer \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: tr-001' \
  -d '{"recipientEmail":"bob@example.com","amount":30.00,"description":"lunch"}'

# 6. Transaction history (paginated)
curl localhost:8080/api/v1/transactions -H "Authorization: Bearer $TOKEN"
```

### Endpoints

| Method | Path                          | Auth | Purpose                          |
|--------|-------------------------------|------|----------------------------------|
| POST   | `/api/v1/auth/register`       | —    | Create user + wallet             |
| POST   | `/api/v1/auth/login`          | —    | Obtain token pair                |
| POST   | `/api/v1/auth/refresh`        | —    | Exchange refresh token           |
| GET    | `/api/v1/users/me`            | JWT  | Current user profile             |
| GET    | `/api/v1/wallet`              | JWT  | Wallet & balance                 |
| POST   | `/api/v1/payments/deposit`    | JWT  | Top up (idempotent)              |
| POST   | `/api/v1/payments/withdraw`   | JWT  | Withdraw (idempotent)            |
| POST   | `/api/v1/payments/transfer`   | JWT  | P2P transfer (idempotent)        |
| GET    | `/api/v1/transactions`        | JWT  | Paginated history                |
| GET    | `/api/v1/transactions/{id}`   | JWT  | Single transaction               |

---

## Configuration

All settings have sensible local defaults and are overridable by environment
variable (see `application.yml`). The ones you'll care about in production:

| Variable                 | Meaning                                    |
|--------------------------|--------------------------------------------|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | PostgreSQL connection      |
| `REDIS_HOST` / `REDIS_PORT`              | Redis connection           |
| `KAFKA_BOOTSTRAP_SERVERS`                | Kafka brokers              |
| `JWT_SECRET`             | Base64 HMAC key, **must** be overridden    |
| `JWT_ACCESS_TTL_MINUTES` | Access-token lifetime (default 15)         |
| `RATE_LIMIT_ENABLED`     | Toggle the API rate limiter                |

---

## Project layout

```
src/main/java/com/finflow/wallet
├── common         # BaseEntity, MoneyUtil, RFC 7807 error handling
├── config         # OpenAPI, Kafka topic, cache
├── security       # JWT service/filter, Spring Security config
├── user           # registration, auth, profile
├── wallet         # wallet entity, balance, caching
├── transaction    # transactions + double-entry ledger
├── payment        # deposit / withdraw / transfer orchestration
├── outbox         # transactional outbox + Kafka relay
├── ratelimit      # Redis token-bucket limiter
└── notification   # Kafka consumer → notifications
```

---

## License

Apache-2.0. Provided as a reference/demonstration project.
