# Wallet Service

Backend service for Spring course.

## Practice 1
- Spring Boot project generated.
- Healthcheck endpoint: `GET /api/v1/status`

## Practice 2
- Added `WalletProperties` with `@ConfigurationProperties`.
- Configured profiles: `dev` and `test` in `application.yml`.
- Config endpoint: `GET /api/v1/wallet/config`

## Practice 3
- Service layer refactored to use constructor injection (`WalletService`).
- No `@Autowired` on private fields; dependencies are `final`.
- Added conditional beans for commission calculation:
    - `StandardCommissionCalculator` (when `commission-enabled: true`)
    - `ZeroCommissionCalculator` (when `commission-enabled: false` or missing)

### How to toggle conditional bean:
Open `src/main/resources/application.yml` and switch active profile:
- `spring.profiles.active: dev` -> sets `commission-enabled: true` and calculates commission based on `commission-fee`.
- `spring.profiles.active: test` -> sets `commission-enabled: false` and uses zero commission.

The application starts successfully in both cases.

## Practice 4
REST API with DTOs, validation and unified error format; persistence on PostgreSQL with Flyway.

### Endpoints
| Method | URL | Description | Success |
|---|---|---|---|
| POST | `/api/v1/wallets` | Create a wallet | 201 + `Location` |
| GET | `/api/v1/wallets?page=0&size=20` | List wallets (paged) | 200 |
| GET | `/api/v1/wallets/{id}` | Get a wallet | 200 |
| PATCH | `/api/v1/wallets/{id}/status` | Change status (ACTIVE / BLOCKED) | 200 |
| DELETE | `/api/v1/wallets/{id}` | Close a wallet (balance must be 0) | 204 |
| POST | `/api/v1/wallets/{id}/deposits` | Deposit money | 200 |
| POST | `/api/v1/wallets/{id}/withdrawals` | Withdraw money | 200 |
| POST | `/api/v1/transfers` | Transfer between wallets (with commission) | 200 |
| GET | `/api/v1/fees?amount=` | Calculate commission | 200 |

### Validation and errors
- Request DTOs are validated with Bean Validation (`@Valid`); messages are in `ValidationMessages.properties`.
- All errors are returned as RFC 7807 `ProblemDetail` by `GlobalExceptionHandler`:
  - 400 — invalid request (list of field errors)
  - 404 — wallet not found
  - 409 — business rule violated (insufficient funds, wallet already exists, wallet blocked/closed, currency mismatch)
  - 500 — unexpected error

### Persistence
- PostgreSQL 16 in `docker-compose.yml`; connection settings from env variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.
- Schema is managed only by Flyway (`ddl-auto: validate`):
  - `V1__init_schema.sql` — `wallets` table, non-negative balance check, one open wallet per user and currency
  - `V2__seed_data.sql` — demo wallets
- Layered structure: `web` (controllers, DTOs) → `app` (services) → `domain` (Wallet, rules) → `persistence` (JPA entity, repository); mappers between layers.

### How to run
```bash
docker compose up -d
./mvnw spring-boot:run
```
A Postman collection is in `Wallet-Service.postman_collection.json`.

## Practice 5
- `ServiceLoggingAspect` (`@Around`) logs every call in the service layer (`app` package):
  method, arguments, execution time; failures are logged as WARN and rethrown.
- Caching (`@EnableCaching`, in-memory cache `wallets`):
  - `getById` is cached by wallet id (`@Cacheable`);
  - `deposit`, `withdraw`, `updateStatus`, `close` evict the wallet (`@CacheEvict`);
  - `transfer` evicts both wallets (`@Caching`).

### How to check the cache (watch `Hibernate: select` in the console)
1. `GET /api/v1/wallets/1` → SQL select (cache miss)
2. `GET /api/v1/wallets/1` again → no select (cache hit)
3. `POST /api/v1/wallets/1/deposits` `{"amount": 100}` → cache entry evicted
4. `GET /api/v1/wallets/1` → select again, new balance

## Practice 6
### API documentation
- springdoc-openapi: Swagger UI at `/swagger-ui.html`, OpenAPI JSON at `/v3/api-docs`.
- Every endpoint has `@Operation` and `@ApiResponse` including error responses (`ProblemDetail` schema).
- API title/version/description come from `api-info` in `application.yml`.

### External service call with fallback
- `GET /api/v1/wallets/{id}/converted?to=USD` — wallet balance in another currency.
- Rate comes from the Frankfurter API (`FrankfurterExchangeRateClient`, `RestClient`).
- Settings in `application.yml` (`exchange`): base URL, connect and read timeouts, fallback rates.
- On any call failure (service down, timeout, 4xx/5xx) the fallback rate from configuration
  is used and the response has `"fallback": true`. No fallback rate for the pair → 503.
- Test for the failure path: `FrankfurterExchangeRateClientTest`.

### How to show the fallback
```bash
EXCHANGE_BASE_URL=http://localhost:1 ./mvnw spring-boot:run
```
Then `GET /api/v1/wallets/1/converted?to=USD` → `"fallback": true` and a WARN line in the log.

## SIS 3 — Kafka
- Producer: after a successful transfer `TransferCompletedEvent` is sent to topic `wallet.transfers`,
  key = sender wallet id (events of one wallet keep their order).
- Consumer `TransferNotificationConsumer` in its own group `wallet-notifications`.
- Idempotent: processed `eventId`s are stored in table `processed_events`; duplicates are skipped.
- Errors: 2 retries, then the message goes to dead-letter topic `wallet.transfers.DLT`.
- Resilient exchange client: timeouts, retry, circuit breaker, fallback (Resilience4j).
- Bounded cache: Caffeine, `maximumSize=1000, expireAfterWrite=10m`.

### How to start Kafka locally
docker compose up -d        # starts PostgreSQL and Kafka (localhost:9092)
./mvnw spring-boot:run

### Poison-message demo
docker exec -it wallet-kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic wallet.transfers --property parse.key=true --property key.separator=:
> 1:this-is-not-json
docker exec -it wallet-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic wallet.transfers.DLT --from-beginning