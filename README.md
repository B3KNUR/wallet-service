# Wallet Service

Backend service for the **Backend Framework Spring** course: wallets, deposits, withdrawals and transfers with commission.
Built step by step as course practices (P1–P8) and SIS assignments.

**Stack:** Java 21 · Spring Boot 4 · PostgreSQL 16 · Flyway · Kafka · Caffeine · Resilience4j · springdoc-openapi · Docker

---

## Quick start

### Everything in Docker (app + PostgreSQL + Kafka)
```bash
docker compose up --build -d
docker logs -f wallet-app
```

### App from the IDE (only infrastructure in Docker)
```bash
docker compose up -d postgres kafka
./mvnw spring-boot:run
```

| What | URL |
|---|---|
| API | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |

A Postman collection is in `Wallet-Service.postman_collection.json`.

### Configuration (environment variables)
| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/wallet_db` | Database URL |
| `DB_USERNAME` / `DB_PASSWORD` | `wallet` / `wallet` | Database credentials |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka address |
| `EXCHANGE_BASE_URL` | `https://api.frankfurter.dev/v2` | External exchange-rate API |

All other settings (limits, currencies, timeouts, topics, cache) are in `application.yml` — nothing is hardcoded.

---

## Architecture

```
web/           controllers, DTOs, mappers, GlobalExceptionHandler, OpenAPI config
  ↓
app/           WalletService + ports (interfaces): ExchangeRateClient, TransferEventPublisher
               config/ — typed @ConfigurationProperties
  ↓
domain/        Wallet (business rules), events, results, exceptions, WalletRepository (port)
  ↓
persistence/   JPA entities, Spring Data repositories, mappers
integration/   adapters to the outside world: HTTP client (Frankfurter), Kafka producer/consumer
aspect/        logging / timing aspect
```

The service layer depends only on **interfaces**; database, HTTP and Kafka details live in `persistence` and `integration`.
Entities never leave the service — the API returns DTOs.

### Endpoints
| Method | URL | Description | Success |
|---|---|---|---|
| POST | `/api/v1/wallets` | Create a wallet | 201 + `Location` |
| GET | `/api/v1/wallets?page=0&size=20` | List wallets (paged) | 200 |
| GET | `/api/v1/wallets/{id}` | Get a wallet (cached) | 200 |
| PATCH | `/api/v1/wallets/{id}/status` | Change status (ACTIVE / BLOCKED) | 200 |
| DELETE | `/api/v1/wallets/{id}` | Close a wallet (balance must be 0) | 204 |
| POST | `/api/v1/wallets/{id}/deposits` | Deposit money | 200 |
| POST | `/api/v1/wallets/{id}/withdrawals` | Withdraw money | 200 |
| GET | `/api/v1/wallets/{id}/converted?to=USD` | Balance in another currency | 200 |
| POST | `/api/v1/transfers` | Transfer between wallets (with commission) | 200 |
| GET | `/api/v1/fees?amount=` | Calculate commission | 200 |
| GET | `/api/v1/status` | Service status | 200 |
| GET | `/api/v1/wallet/config` | Current wallet settings | 200 |

### Errors
All errors use one format — RFC 7807 `ProblemDetail` from `GlobalExceptionHandler`:

| Code | When |
|---|---|
| 400 | Invalid request (field errors listed) |
| 404 | Wallet not found |
| 409 | Business rule violated (insufficient funds, wallet exists, not active, currency mismatch, limit) |
| 503 | Exchange API unavailable and no fallback rate |
| 500 | Unexpected error |

---

## Practices

### Practice 1 — Project setup
- Spring Boot project, health endpoint `GET /api/v1/status`.

### Practice 2 — Configuration
- `WalletProperties` with `@ConfigurationProperties` (currencies, transfer limit, commission).
- Profiles `dev` and `test`; endpoint `GET /api/v1/wallet/config`.

### Practice 3 — Dependency injection
- Constructor injection only, `final` dependencies, no field `@Autowired`.
- Conditional beans: `StandardCommissionCalculator` (`commission-enabled: true`) or `ZeroCommissionCalculator` (otherwise).
- The profile is selected by the Maven profile:
  ```bash
  ./mvnw spring-boot:run          # dev  → commission enabled
  ./mvnw spring-boot:run -Ptest   # test → zero commission
  ```

### Practice 4 — REST API and persistence
- Resource-oriented REST API under `/api/v1`, request/response DTOs, Bean Validation (`@Valid`, messages in `ValidationMessages.properties`).
- PostgreSQL, schema managed only by Flyway (`ddl-auto: validate`):
  - `V1__init_schema.sql` — `wallets` table, non-negative balance, one open wallet per user and currency
  - `V2__seed_data.sql` — demo wallets
  - `V3__processed_events.sql` — processed Kafka events (see SIS 3)
- Layered structure with mappers between DTOs, domain objects and entities.

### SIS 2 — Tests
- Unit tests for `WalletService` with Mockito.
- Web slice tests with `@WebMvcTest`, including the error format.
- Repository integration test on real PostgreSQL via Testcontainers (Docker must be running).
- `./mvnw verify` runs all tests and builds a JaCoCo report: `target/site/jacoco/index.html`.

### Practice 5 — AOP and caching
- `ServiceLoggingAspect` (`@Around`) logs every service call: method, arguments, execution time; failures are logged as WARN and rethrown.
- Caching: `getById` is cached by wallet id (`@Cacheable`); `deposit`, `withdraw`, `updateStatus`, `close` evict it (`@CacheEvict`); `transfer` evicts both wallets (`@Caching`).

**Check the cache** (watch `Hibernate: select` in the log):
1. `GET /api/v1/wallets/1` → select (cache miss)
2. `GET /api/v1/wallets/1` again → no select (cache hit)
3. `POST /api/v1/wallets/1/deposits` `{"amount": 100}` → entry evicted
4. `GET /api/v1/wallets/1` → select again, new balance

### Practice 6 — API docs and external call
- **Swagger:** springdoc generates OpenAPI from controllers; every endpoint has `@Operation` and `@ApiResponse` including errors (`ProblemDetail` schema).
- **External client:** `FrankfurterExchangeRateClient` (`RestClient`) gets exchange rates for `/wallets/{id}/converted`.
  - connect and read timeouts from configuration (`exchange` in `application.yml`);
  - on any failure a fallback rate from configuration is returned with `"fallback": true`;
  - failure path is covered by `FrankfurterExchangeRateClientTest`.

### SIS 3 — Documented API and event-driven communication
**Resilient outbound client** (Resilience4j): `retry( circuitBreaker( HTTP call ) )` → fallback.
- **Retry** — up to 3 attempts for temporary errors (connection refused, timeout, 5xx).
- **Circuit breaker** — after ≥50% failures it goes **OPEN** and stops calling the API (instant fallback); after 30 s **HALF_OPEN** tries again.

```bash
EXCHANGE_BASE_URL=http://localhost:1 ./mvnw spring-boot:run
# GET /api/v1/wallets/1/converted?to=USD several times:
# 1st → retries + fallback, 2nd → "CLOSED to OPEN", 3rd → "Circuit breaker is OPEN", 0 ms
```

**Bounded cache:** Caffeine, `maximumSize=1000, expireAfterWrite=10m`.

**Kafka:**
| Part | Implementation |
|---|---|
| Event | `TransferCompletedEvent` (with unique `eventId`) |
| Producer | `KafkaTransferEventPublisher` → topic `wallet.transfers`, **key = sender wallet id** (events of one wallet stay in order) |
| Consumer | `TransferNotificationConsumer`, own group `wallet-notifications` |
| Idempotency | processed `eventId`s stored in `processed_events`; duplicates are skipped |
| Errors | 2 retries, then the message goes to dead-letter topic `wallet.transfers.DLT` |

Flow: `POST /transfers` → money moved and saved → event published → consumer logs `NOTIFICATION` (or `Duplicate ... skipped`).

**Duplicate and poison-message demo:**
```bash
# producer console
docker exec -it wallet-kafka /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server localhost:9092 --topic wallet.transfers \
  --property parse.key=true --property key.separator=:

# send the same line twice → NOTIFICATION, then "Duplicate event ... skipped"
1:{"eventId":"33333333-3333-3333-3333-333333333333","fromWalletId":1,"toWalletId":3,"amount":5,"fee":0,"currency":"KZT","occurredAt":"2026-12-05T10:00:00Z"}

# send a broken message → 2 retries → dead-letter topic
1:poison-demo

# read the dead-letter topic
docker exec -it wallet-kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic wallet.transfers.DLT --from-beginning
```

### Practice 7 — Security
- Users table (Flyway `V4__users.sql`) with roles; demo users seeded with **BCrypt** hashes.
- `JpaUserDetailsService` loads users from the database; `BCryptPasswordEncoder` checks passwords.
- `POST /api/auth/login` returns a **JWT** (HS256, 1 h). The signing key comes only from the `JWT_SECRET` environment variable (see `.env.example`).
- Every request is checked by the OAuth2 Resource Server filter: no / invalid token → **401**.
- `DELETE /api/v1/wallets/{id}` requires role ADMIN (`@PreAuthorize`): STUDENT → **403**.
- Open endpoints: login, `/api/v1/status`, Swagger. Swagger has an **Authorize** button for the token.
- Proof: `WalletControllerTest` (401 / 403 / 204) and the Postman requests.

| User | Password | Role |
|---|---|---|
| student | student123 | STUDENT |
| admin | admin123 | ADMIN |

```bash
openssl rand -base64 32   # generate JWT_SECRET, put it into .env
```

### Practice 8 — Docker
- **Multi-stage `Dockerfile`:** build stage (Maven + JDK 21) → runtime stage (JRE 21 + jar only), so the final image is small.
- **`docker-compose.yml`** starts the app with PostgreSQL and Kafka:
  - healthchecks + `depends_on: condition: service_healthy` — the app starts only when its dependencies are ready;
  - inside Docker services are reached by name: `postgres:5432`, `kafka:29092`;
  - database data is kept in the `wallet-pgdata` volume.