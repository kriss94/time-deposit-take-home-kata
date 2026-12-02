# PLAN — XA Bank Time Deposit

Implementation plan for the kata. Requirements: [README.md](README.md). Rules: [AGENTS.md](AGENTS.md). State: [HANDOFF.md](HANDOFF.md). Assumptions: [ASSUMPTIONS.md](ASSUMPTIONS.md).
Decisions here were approved by the human on 2026-12-01; changing one requires a new decision in HANDOFF.md.

## 1. Requirements traceability

| README requirement / design goal | Design decision | Where in the code | Verified by |
|---|---|---|---|
| Endpoint: update balances of all deposits | `POST /time-deposits/balance-updates` → 204 | `adapter.web.TimeDepositController`, `application.UpdateAllBalancesService` | HTTP E2E test |
| Endpoint: list all deposits with `id, planType, balance, days, withdrawals` | `GET /time-deposits` → 200, nested withdrawals list | `TimeDepositController`, `application.ListTimeDepositsService`, `adapter.web.TimeDepositResponse` | HTTP E2E test |
| Tables `timeDeposits`, `withdrawals` | Flyway `V1`, snake_case, `NUMERIC(15,2)`, FK + index | `db/migration/V1__create_time_deposit_tables.sql` | Testcontainers repository test |
| Basic 1% / Student 3% (not after 1 year) / Premium 5% (from day 46), monthly | One `InterestPolicy` per plan, expression copied verbatim | `domain.interest.*InterestPolicy` | Characterization tests |
| No interest for first 30 days, existing plans | Shared rule used by the three existing policies | `domain.interest.NoInterestPeriod` | Characterization tests (day 30/31) |
| No breaking change to `TimeDeposit` | File untouched | `org.ikigaidigital.TimeDeposit` | Empty `git diff`; change-reviewer |
| `updateBalance` signature and behaviour unchanged | Same signature, body delegates to policies, legacy rounding kept | `org.ikigaidigital.TimeDepositCalculator` | Characterization tests (written before the refactor) |
| Extensible interest calculation / scalability (a): new plan without modifying code | New plan = one new class, picked up by component scan filter | `config.InterestPolicyConfiguration` | Calculator test with a test-only policy |
| Scalability (b): update all in batches | Keyset pagination + JDBC batch update, transaction per batch | `UpdateAllBalancesService`, `adapter.persistence.JdbcTimeDepositRepository` | Application test (batch size < data size), repository test |
| No N+1 on GET | Two queries, grouping in the adapter | `JdbcTimeDepositRepository.findAllWithWithdrawals` | By design; change-reviewer |
| Exactly two API endpoints | Only two handler methods | `TimeDepositController` | Contract test on `/v3/api-docs` |
| OpenAPI Swagger contract | Code-first springdoc | `TimeDepositController` annotations | Contract test |
| Hexagonal architecture | Domain / application / adapters / config packages | Section 3 | change-reviewer |
| Testcontainers | PostgreSQL container via `@ServiceConnection` | `src/test/.../TestcontainersConfiguration` | Persistence + E2E tests |
| Invalid input handling not required | Not built | — | — |
| Ambiguities justified in code comments | `ASSUMPTIONS.md` (stable IDs, "Pinned by" tests); no comments in the Kotlin production code (HANDOFF decision 32, a deliberate departure from the README wording); the applied `V1` migration keeps its two column comments (decision 33) | `ASSUMPTIONS.md` | change-reviewer |
| How to trigger endpoints via Swagger; AI usage docs | Appended README section, `ASSUMPTIONS.md`, `AI_USAGE.md`, `docs/ai/prompts/` | Steps 8–9 | Manual check |

## 2. Legacy behaviour

`updateBalance(xs)` mutates each element in place, `balance += round2(interest)`; `days` is never changed.

| Plan (exact, case-sensitive) | Interest when | Expression (Double, this exact order) |
|---|---|---|
| `basic` | `days > 30` | `balance * 0.01 / 12` |
| `student` | `days > 30 && days < 366` | `balance * 0.03 / 12` |
| `premium` | `days > 45` | `balance * 0.05 / 12` |
| anything else | never | `0.0` |

`round2(x) = BigDecimal(x).setScale(2, HALF_UP).toDouble()` — `BigDecimal(double)` sees the exact binary value, so results differ from a "pure" BigDecimal calculation and from `balance * (rate / 12)` (e.g. basic 18.00 → legacy 0.01, pure 0.02). Only the interest is rounded; the in-memory balance can drift (`10.139999999999999`).

**Characterization cases for step 4** (computed by executing the current code's expressions; one test per business rule, cases parameterised):

| # | Plan | Balance | Days | Expected balance | Rule pinned |
|---|---|---|---|---|---|
| 1 | basic | 1000.00 | 30 | 1000.0 | no interest in first 30 days |
| 2 | basic | 1000.00 | 31 | 1000.83 | basic 1% from day 31 |
| 3 | student | 1000.00 | 30 | 1000.0 | no interest in first 30 days |
| 4 | student | 1000.00 | 31 | 1002.5 | student 3% from day 31 |
| 5 | student | 1000.00 | 365 | 1002.5 | student still earns on day 365 |
| 6 | student | 1000.00 | 366 | 1000.0 | student stops on day 366 |
| 7 | premium | 1000.00 | 30 | 1000.0 | no interest in first 30 days |
| 8 | premium | 1000.00 | 31 | 1000.0 | premium nothing on day 31 |
| 9 | premium | 1000.00 | 45 | 1000.0 | premium nothing on day 45 |
| 10 | premium | 1000.00 | 46 | 1004.17 | premium 5% from day 46 |
| 11 | gold | 1000.00 | 100 | 1000.0 | unknown plan → 0% |
| 12 | Basic | 1000.00 | 100 | 1000.0 | plan type is case-sensitive |
| 13 | basic | 18.00 | 31 | 18.01 | legacy Double rounding (pure BigDecimal: 18.02) |
| 14 | student | 6.00 | 31 | 6.01 | legacy Double rounding (pure: 6.02) |
| 15 | premium | 18.00 | 46 | 18.07 | legacy Double rounding (pure: 18.08) |
| 16 | premium | 10.10 | 46 | 10.139999999999999 | balance itself is not rounded |
| 17 | basic | 1234567.00 | 45 | 1235595.81 | case from the original placeholder test |
| 18 | basic | 150.00 | 31 | 150.13 | interest is exactly 0.125: rounding mode is HALF_UP (HALF_EVEN/HALF_DOWN: 150.12) |

Plus: a list with several plans is updated element by element in one call; calling twice applies interest twice (basic 1000.00 day 31 → 1000.83 → `1001.6600000000001`, Double drift again); `days` unchanged.

## 3. Architecture

Minimal hexagonal. Dependency rule: `adapter → application → domain`; `config` wires everything; domain classes (incl. `TimeDeposit`, `TimeDepositCalculator`) import nothing from Spring, JDBC or web.

```
org.ikigaidigital
├── TimeDeposit.kt                  legacy, untouched
├── TimeDepositCalculator.kt        legacy API; body delegates to policies
├── TimeDepositApplication.kt       Spring Boot entry point
├── domain
│   ├── Withdrawal.kt               id, amount: BigDecimal, date: LocalDate
│   ├── TimeDepositWithWithdrawals.kt  read model for "list all"
│   └── interest
│       ├── InterestPolicy.kt       planType + monthlyInterest(deposit): Double
│       ├── NoInterestPeriod.kt     shared "first 30 days" rule
│       ├── BasicInterestPolicy.kt
│       ├── StudentInterestPolicy.kt
│       └── PremiumInterestPolicy.kt
├── application
│   ├── TimeDepositRepository.kt    out port (interface)
│   ├── UpdateAllBalancesService.kt batch loop, transaction per batch
│   └── ListTimeDepositsService.kt
├── adapter
│   ├── web
│   │   ├── TimeDepositController.kt
│   │   └── TimeDepositResponse.kt  + WithdrawalResponse, toResponse() mapping extensions
│   └── persistence
│       └── JdbcTimeDepositRepository.kt
└── config
    └── InterestPolicyConfiguration.kt  policy scan + calculator bean
```

- **root** — `TimeDeposit` and `TimeDepositCalculator` stay here because their package is part of the public contract; conceptually they are domain.
- **domain** — business rules only, pure Kotlin, unit-testable without Spring.
- **domain.interest** — one class per plan so a new plan never touches existing ones (OCP).
- **application** — use cases. Services are the inbound ports themselves (no `UseCase` interfaces: one implementation each, AGENTS rule). The only interface is the outbound `TimeDepositRepository` (JDBC + in-memory fake). Application may use Spring (`@Service`, `TransactionOperations`); only the domain must not.
- **adapter.web** — HTTP + OpenAPI + DTOs; the only place that knows JSON.
- **adapter.persistence** — SQL and Double ↔ BigDecimal conversion; the only place that knows the schema.
- **config** — wiring that domain classes cannot do themselves (they carry no annotations).

```mermaid
sequenceDiagram
    participant C as Client
    participant W as TimeDepositController
    participant S as UpdateAllBalancesService
    participant K as TimeDepositCalculator
    participant R as JdbcTimeDepositRepository
    C->>W: POST /time-deposits/balance-updates
    W->>S: updateAll()
    loop per batch (own transaction)
        S->>R: findBatchAfter(lastId, batchSize)
        S->>K: updateBalance(batch)
        S->>R: updateBalances(batch)
    end
    W-->>C: 204 No Content
```

```mermaid
sequenceDiagram
    participant C as Client
    participant W as TimeDepositController
    participant S as ListTimeDepositsService
    participant R as JdbcTimeDepositRepository
    C->>W: GET /time-deposits
    W->>S: listAll()
    S->>R: findAllWithWithdrawals()
    Note over R: query 1: deposits ORDER BY id<br/>query 2: withdrawals ORDER BY time_deposit_id, id<br/>group in memory
    W-->>C: 200 [TimeDepositResponse]
```

## 4. Extensibility

```kotlin
interface InterestPolicy {
    val planType: String
    fun monthlyInterest(deposit: TimeDeposit): Double   // raw, unrounded
}
```

- `TimeDepositCalculator(policies: List<InterestPolicy> = legacyPolicies())` builds `planType → policy` (`require` unique plan types — `associateBy` would silently drop a duplicate). `updateBalance` looks up the policy, unknown plan → `0.0`, then applies the legacy rounding and `balance +=`. Because the only parameter has a default, Kotlin also emits a public no-arg constructor, so `TimeDepositCalculator()` keeps working (no `@JvmOverloads` needed).
- Two registries by design: `legacyPolicies()` (root package → `domain.interest`, an accepted small cycle caused by the fixed legacy package) serves old no-arg callers; production gets the scanned list. The E2E test covers the scanned wiring through the seed-like boundary rows of all three plans.
- Registration: `InterestPolicyConfiguration` has `@ComponentScan(basePackageClasses = [InterestPolicy::class], useDefaultFilters = false, includeFilters = [Filter(type = ASSIGNABLE_TYPE, classes = [InterestPolicy::class])])` and `@Bean fun timeDepositCalculator(policies: List<InterestPolicy>)`. Domain classes stay annotation-free.
- The 30-day rule lives in `NoInterestPeriod` (a plain `object`, not an `InterestPolicy`, so the scan never registers it) and is called by the three existing policies — README says "for any **existing** plans", so a future plan may opt out. Premium calls it too and keeps its own `days > 45`: redundant today, but every existing plan states the README rule explicitly instead of relying on premium's threshold happening to cover it.
- Rounding stays in the calculator: it is legacy behaviour common to every plan.

**Adding a plan (live-coding scenario), e.g. `corporate`:**
1. Create `domain/interest/CorporateInterestPolicy.kt` implementing `InterestPolicy` (use `NoInterestPeriod` if the rule applies).
2. Create `CorporateInterestPolicyTest` (boundaries of the new plan, through `TimeDepositCalculator(listOf(CorporateInterestPolicy()))`).
3. Add the plan type to the expected set in `InterestPolicyConfigurationTest`, which pins exactly the registered plans.
4. Optionally add a seed row in a new `db/seed` file or the E2E data.

No existing production file changes: the scan registers the bean, Spring injects it into the calculator, the DB has no `CHECK` on `plan_type`. The only existing file that changes is `InterestPolicyConfigurationTest` (step 3), on purpose, so a policy cannot be registered or dropped unnoticed. `legacyPolicies()` stays the fixed legacy set for no-arg callers; the new plan reaches production through the scanned list (wired in delivery step 6, §10).

Test doubles of `InterestPolicy` must be anonymous `object : InterestPolicy` expressions inside the test method, never named classes in `org.ikigaidigital.domain.interest` — the filtered scan would register them in every Spring test context.

## 5. Scalability

**Update all** (`UpdateAllBalancesService`):

```
var lastId = Int.MIN_VALUE
do {
    val batch = tx.execute {                    // one transaction per batch (TransactionOperations)
        val b = repo.findBatchAfter(lastId, batchSize)   // WHERE id > ? ORDER BY id LIMIT ? FOR UPDATE
        calculator.updateBalance(b)
        repo.updateBalances(b)                  // JdbcClient batch(): UPDATE ... SET balance=? WHERE id=?
        b
    }
    if (batch.isNotEmpty()) lastId = batch.last().id
} while (batch.size == batchSize)
```

- Keyset, not `OFFSET`: constant cost per page and stable under concurrent inserts.
- `batchSize` from `time-deposit.balance-update.batch-size` (default 500 in `application.yml`), injected into the service constructor; `require(batchSize > 0)` because a zero batch size would loop forever.
- Transaction per batch: short locks, bounded memory and undo. **Deliberate limitation:** a failure mid-run leaves earlier batches updated; re-running applies their interest again. Fix (extension): a "last interest month" column checked per row.
- Writes are rounded at the adapter: `BigDecimal.valueOf(balance).setScale(2, HALF_UP)` (Double drift, see case 16).
- All rows are written, including zero-interest ones — simpler; skipping them is a one-line extension.
- Rejected: a single SQL `UPDATE ... CASE plan_type` — duplicates the rules in SQL, cannot reproduce the legacy Double rounding (case 13 would differ) and breaks OCP.
- Concurrency: the batch read is `FOR UPDATE` (added in step 7 after `/code-review`, because POST makes update-all reachable by anyone, e.g. a double click in Swagger UI). An overlapping run waits for the locked batch to commit and then reads the new balance, so two runs apply two months, never a lost one — consistent with "not idempotent". Rejected: `pg_try_advisory_lock` (needs a "run in progress" HTTP response, i.e. error mapping, out of scope).
- POST is synchronous; a client timeout followed by a retry applies interest again to the batches already committed (stated in the POST description).

**List all**: two queries regardless of table size (deposits; withdrawals ordered by `time_deposit_id, id`), grouped with `groupBy` in the adapter — no N+1. No pagination because README says "all"; extension: keyset query params `?afterId=&limit=` on the same endpoint.

## 6. API contract

Code-first: springdoc annotations (`@Tag`, `@Operation`, `@ApiResponse`) on `TimeDepositController`, `@Schema(example = ...)` on the DTO fields; title and version from `springdoc.open-api.info.*` in `application.yml` (no `OpenAPI` bean, groups, servers or security schemes). The contract is served at `/v3/api-docs`, UI at `/swagger-ui/index.html`. A contract test asserts the spec has exactly the paths and methods below. No `/api` prefix, no version in the path.

- **Money** (`balance`, `amount`): JSON numbers with exactly two decimals (`1000.00`, `18.01`), `BigDecimal` from `NUMERIC(15,2)` all the way to Jackson; no `Double` on the response path. Swagger examples avoid trailing zeros (`99.99`) because swagger-core stores examples as numbers and would show `100.0`.
- **Dates**: ISO `yyyy-MM-dd` strings.
- **Mapping**: `TimeDepositWithWithdrawals.toResponse()` / `Withdrawal.toResponse()` extensions next to the DTOs in `adapter.web`; the DTOs are separate from the read model because they are the HTTP contract.
- **Controller**: one service call per handler plus mapping; POST answers 204 via `@ResponseStatus(HttpStatus.NO_CONTENT)`. `ListTimeDepositsService.listAll()` only delegates to `findAllWithWithdrawals()`: it is the inbound port (decision 14), so the controller never touches the repository.

### `GET /time-deposits`
- Summary: "List all time deposits with their withdrawals". Produces `application/json`.
- `200 OK` — deposits ordered by id, withdrawals ordered by id, `[]` when none:

```json
[
  {
    "id": 2,
    "planType": "basic",
    "balance": 1000.83,
    "days": 31,
    "withdrawals": [
      { "id": 1, "amount": 100.00, "date": "2026-10-15" },
      { "id": 2, "amount": 50.00, "date": "2026-11-02" }
    ]
  },
  { "id": 7, "planType": "gold", "balance": 1000.00, "days": 100, "withdrawals": [] }
]
```

### `POST /time-deposits/balance-updates`
- Summary: "Apply one month of interest to all time deposits". Description states it is not idempotent (each call = one month) and runs in batches.
- No request body. `204 No Content` with an empty body; the only documented response.

## 7. Persistence

PostgreSQL + Flyway + `JdbcClient` for reads and writes (writes use `JdbcClient.sql(...).batch()`, new in Spring Framework 7.1, which delegates to `JdbcTemplate.batchUpdate(sql, List<Object[]>)`; the `batchUpdate(sql, collection, batchSize, setter)` overload is deprecated in 7.1). Spring Data JDBC rejected (withdrawals would join the deposit aggregate and be deleted/re-inserted on every save); JPA rejected (heavy, lazy-loading N+1 traps, extra batching config).

New dependencies (versions from the Boot parent, checked against the effective POM): `spring-boot-starter-jdbc`, `spring-boot-starter-flyway`, `org.flywaydb:flyway-database-postgresql`, `org.postgresql:postgresql` (runtime), `spring-boot-docker-compose` (runtime, optional, local run), `spring-boot-testcontainers` + `org.testcontainers:testcontainers-postgresql` (test; Testcontainers 2.x artifact name, class `org.testcontainers.postgresql.PostgreSQLContainer`).

Local run: `compose.yaml` at repo root (`postgres:18.1-alpine`, random host port); `./mvnw spring-boot:run` starts it automatically. Docker compose support is skipped in tests by default; tests use Testcontainers with the same image tag.

Outbound port `application.TimeDepositRepository`:

```kotlin
fun findBatchAfter(lastId: Int, limit: Int): List<TimeDeposit>    // WHERE id > ? ORDER BY id LIMIT ? FOR UPDATE
fun updateBalances(deposits: List<TimeDeposit>)                   // balance only; days, plan_type, withdrawals never written
fun findAllWithWithdrawals(): List<TimeDepositWithWithdrawals>    // ordered by deposit id
```

Read model in `domain`: `TimeDepositWithWithdrawals(id: Int, planType: String, balance: BigDecimal, days: Int, withdrawals: List<Withdrawal>)` and `Withdrawal(id: Int, amount: BigDecimal, date: LocalDate)`. Money in the read model is `BigDecimal` straight from `NUMERIC`, so the GET response never shows Double drift; `Double` exists only on `TimeDeposit` for the calculation.

`db/migration/V1__create_time_deposit_tables.sql`:

```sql
CREATE TABLE time_deposits (
    id        INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    plan_type VARCHAR(50)    NOT NULL, -- no CHECK: unknown plans are valid (0%), new plans need no migration
    days      INTEGER        NOT NULL,
    balance   NUMERIC(15, 2) NOT NULL  -- 15 digits: every value round-trips exactly through the legacy Double balance
);

CREATE TABLE withdrawals (
    id              INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    time_deposit_id INTEGER        NOT NULL REFERENCES time_deposits (id),
    amount          NUMERIC(15, 2) NOT NULL,
    date            DATE           NOT NULL
);

CREATE INDEX idx_withdrawals_time_deposit_id ON withdrawals (time_deposit_id);
```

Seed data: `db/seed/R__seed_sample_data.sql` — a separate Flyway location enabled in `application.yml` (`spring.flyway.locations: classpath:db/migration,classpath:db/seed`); the repository test disables it and inserts its own data, the smoke and seed tests keep it on, the HTTP tests keep it on and then truncate and reload it with `@Sql`. Repeatable migration, so it never collides with schema version numbers; `ON CONFLICT (id) DO NOTHING` keeps it safe to re-apply, which also means editing an existing row has no effect on an existing DB (reset with `docker compose down -v`). Explicit ids do not advance identity sequences, so the file ends with `SELECT setval(pg_get_serial_sequence('time_deposits', 'id'), (SELECT max(id) FROM time_deposits));` and the same for `withdrawals`. The seed lists today's columns explicitly and Flyway re-applies a repeatable migration whenever its checksum changes (after any pending versioned migrations): a later migration that adds a `NOT NULL` column without a default must update this file in the same change, or the next re-run fails at startup. The seed location is on by default in every environment — a kata assumption so `./mvnw spring-boot:run` shows data (human decision after `/code-review`, step 6); a real deployment would enable it only in a local profile.

| id | plan | days | balance | Purpose (after one POST) |
|---|---|---|---|---|
| 1 | basic | 30 | 1000.00 | day 30: unchanged |
| 2 | basic | 31 | 1000.00 | day 31: 1000.83; has 2 withdrawals |
| 3 | premium | 45 | 1000.00 | day 45: unchanged |
| 4 | premium | 46 | 1000.00 | day 46: 1004.17; has 1 withdrawal |
| 5 | student | 365 | 1000.00 | day 365: 1002.50 |
| 6 | student | 366 | 1000.00 | day 366: unchanged |
| 7 | gold | 100 | 1000.00 | unknown plan: unchanged, `withdrawals: []` |
| 8 | basic | 31 | 18.00 | legacy rounding: 18.01 |

Withdrawals: (1, deposit 2, 100.00, 2026-10-15), (2, deposit 2, 50.00, 2026-11-02), (3, deposit 4, 250.00, 2026-11-20).

## 8. Decisions

1. **Update-all endpoint: `POST /time-deposits/balance-updates` → 204.** Not idempotent (each call = one month), so not PUT; result is checked via GET. Rejected: `PUT /time-deposits/balances` (promises idempotency), 200 with a count (extra DTO, little business value — extension).
2. **`withdrawals` = full list `{id, amount, date}`.** README names the field after the `withdrawals` table; nesting implies `timeDepositId`. Rejected: count/sum (invented aggregate, loses data).
3. **`TimeDepositCalculator` is the production entry point delegating to policies.** One implementation, guarded by the characterization tests. Rejected: legacy facade only used by tests (two copies of the rules, tests pin dead code).
4. **Policy registration via filtered component scan.** New plan = new file; domain stays Spring-free. Rejected: `@Component` on policies (Spring in domain), one `@Bean` per plan (edit config for each plan).
5. **30-day rule in the existing policies via a shared function.** README limits it to "existing" plans. Rejected: central check in the calculator (forces it on future plans).
6. **Keyset batches, JDBC batch update, transaction per batch.** Scales with bounded memory and short locks; partial-failure risk documented. Rejected: single transaction (long table lock), single SQL UPDATE (bypasses domain).
7. **GET with two queries, no pagination.** No N+1; README says "all". Rejected: JOIN folding (harder to read), pagination (not requested).
8. **PostgreSQL + Flyway + JdbcClient.** Simplest option with explicit SQL and native batching. Rejected: Spring Data JDBC, JPA (see section 7).
9. **snake_case names, `NUMERIC(15,2)`, identity ids, FK index, no `CHECK` on plan type.** Unquoted Postgres convention; exact money, limited to 15 significant digits so a balance survives the round trip through the legacy `Double` (19 digits would silently lose cents above ~9e13; with 15, an overflow fails loudly); index serves the withdrawals query.
10. **Local DB via `compose.yaml` + `spring-boot-docker-compose`.** `./mvnw spring-boot:run` keeps working. Rejected: `spring-boot:test-run` (changes the run command).
11. **Seed in a separate `db/seed` location.** Schema and demo data separated; tests control their data. Rejected: `V2__seed.sql` (tests must work around demo rows).
12. **Code-first OpenAPI (springdoc).** Already a dependency, least ceremony for two endpoints. Rejected: contract-first with a generator (plugin + generated code to defend).
13. **Separate response DTOs; Double ↔ BigDecimal only in adapters** (`BigDecimal.valueOf(d).setScale(2, HALF_UP)` out, `toDouble()` in); domain keeps the legacy `BigDecimal(double)` rounding. `TimeDeposit` cannot gain fields.
14. **No inbound port interfaces.** Application services are the inbound ports; AGENTS forbids single-implementation interfaces. Outbound `TimeDepositRepository` has two implementations.

## 9. Test strategy

No `verify()`, no mocks; tests assert balances, DB state and HTTP responses.

| Level | Test | What it proves |
|---|---|---|
| Domain (pure unit) | `TimeDepositCalculatorTest` | Characterization cases 1–18 + multi-element list + double call, via the no-arg constructor |
| Domain (pure unit) | `TimeDepositCalculatorTest` (extensibility) | An anonymous test policy passed to the constructor is applied and its raw interest rounded by the calculator; a custom list replaces the legacy policies (unregistered plan earns 0%); duplicate plan types are rejected |
| Application (real domain + in-memory fake) | `UpdateAllBalancesServiceTest` | Every one of 4 deposits (non-contiguous ids 3, 7, 8, 20) gets exactly one month of interest with batch size 2, 3, 4, 5 (several batches, partial last batch, exact multiple, one partial batch); 0 deposits; batch size must be positive; the fake hands out copies so only `updateBalances` persists. Uses `TransactionOperations.withoutTransaction()`, no mocks; `@Timeout` turns a non-terminating loop into a failure |
| Config (Spring, no DB) | `InterestPolicyConfigurationTest` | The filtered scan registers exactly `basic`, `student`, `premium` (cannot drift from `legacyPolicies()`) and one calculator |
| Persistence (Testcontainers) | `JdbcTimeDepositRepositoryTest` | Keyset page order/limit; the batch rows (only those) are locked against concurrent writes until the transaction ends; only the balance is written, stored with 2 dp (case 16 → 10.14; the column scale would round it too, so this pins the stored value, not the adapter's `setScale`), days, plan type and withdrawals untouched; withdrawals grouped per deposit, `[]` when none |
| Application + persistence (Testcontainers) | `UpdateAllBalancesServiceTransactionTest` | The real service, repository and `TransactionTemplate`: while a batch's interest is calculated, a concurrent write to its rows hits `lock_timeout` (`55P03`), so read, calculation and write share one transaction; fails if the batch runs outside a transaction (mutant: `run { … }` instead of `transactions.execute { … }`) |
| Integration (Testcontainers, seed on) | `SampleDataBalanceUpdateTest` | Seed loads 8 deposits + 3 withdrawals; the Spring-wired `UpdateAllBalancesService` (property override: batch size 3) gives the section 7 "after one POST" balances |
| HTTP E2E (Testcontainers, random port) | `TimeDepositApiTest` | GET on an empty DB → `[]`; GET on the seed (loaded with `@Sql` from `db/seed/R__seed_sample_data.sql`, no copy in test code) returns exactly the README fields, nested withdrawals, two-decimal money, ISO dates; POST → 204 with empty body, then GET shows the section 7 "after one POST" values with days and withdrawals unchanged; two POSTs = two months (1000.00 → 1001.66). Bodies are compared as raw text, because a JSON parser treats `1000.0` and `1000.00` as equal |
| HTTP E2E | `OpenApiContractTest` | `/v3/api-docs` has exactly `/time-deposits` (GET) and `/time-deposits/balance-updates` (POST), compared as the full path → methods map; POST has no request body and documents only 204 |
| Smoke | `TimeDepositApplicationTest` | Context starts (now with Testcontainers DB) |

Integration tests import `TestcontainersConfiguration` (a `@Bean @ServiceConnection` container), so every test class with the same context configuration shares one cached context and one container. The repository test (and `UpdateAllBalancesServiceTransactionTest`, which shares its context) disables the seed location (`spring.flyway.locations=classpath:db/migration`) and runs `TRUNCATE withdrawals, time_deposits RESTART IDENTITY` before each test; the smoke test uses the default configuration (seed on); the seed test has its own context (batch size 3 property) and `@DirtiesContext`, so no other test touches the seed before it and its updated balances never reach a later test; the two HTTP tests share one random-port context and truncate before each test with a class-level `@Sql` merged with the method-level seed `@Sql` (`@SqlMergeMode(MERGE)`; a `@BeforeEach` would run after `@Sql` and wipe the seed). HTTP calls use Spring Framework 7's `RestTestClient.bindToServer()` against `@LocalServerPort` — real HTTP, already in `spring-test`, no extra dependency (Boot 4 moved `TestRestTemplate` to a separate module). One static container for all contexts was rejected: the contexts use different Flyway locations, so the seed applied by one context would be a missing migration for the other (Flyway's default validation rejects that; reasoned, not tried). Coverage measured with the IDE runner in step 4 (no plugin); guide only. Day 29 is not a separate case: the code has a single `> 30` comparison, so 30 vs 31 pins it.

## 10. Delivery plan

Order of work: requirements → analysis (this plan) → problems → tests (step 4) → coverage → refactor (step 5) → build-out (6–7) → architecture review, dead code, review, full test run (step 9). Each step ends with `./mvnw -B verify`, change-reviewer, HANDOFF update, commit + PR proposal.

| Step | Branch | Scope | Definition of done | Proposed commits |
|---|---|---|---|---|
| 4 ✅ done (#5) | `feat/characterization-tests` | Replace placeholder test with section 2 cases | All cases green against untouched legacy code; IDE coverage of `updateBalance` = 100% branches | `test: pin legacy updateBalance behaviour with characterization tests` |
| 5 ✅ done (#6) | `feat/interest-strategies` | `InterestPolicy`, 3 policies, `NoInterestPeriod`, calculator delegates, extensibility tests | Characterization tests unchanged and green; `TimeDeposit` diff empty | `refactor: extract interest policy per plan type`; `test: cover registering a custom interest policy` |
| 6 ✅ done (#7) | `feat/persistence` | Dependencies, `compose.yaml`, V1 + seed, `TimeDepositRepository`, `Withdrawal`, read model, JDBC adapter, `UpdateAllBalancesService`, policy configuration | Repository + application tests green; app starts with `./mvnw spring-boot:run` | `build: add jdbc, flyway, postgresql and testcontainers dependencies`; `feat: add time deposit schema and sample data`; `feat: add jdbc time deposit repository`; `feat: wire interest policies into spring context`; `feat: update all balances in keyset batches` |
| 7 ✅ done (#8) | `feat/time-deposit-api` | Controller, DTOs, `ListTimeDepositsService`, OpenAPI annotations, E2E + contract tests | Both endpoints work in Swagger UI; contract test green | `fix: lock update batch rows against overlapping runs`; `feat: add time deposit api endpoints`; `test: assert api exposes exactly two business endpoints`; `docs: record api decisions in plan and handoff`; `docs(ai): add time deposit api prompt` |
| 8 ✅ done (#9) | `feat/submission-docs` | Append README sections (run, Swagger walkthrough, assumptions, AI summary); finish the AI workflow doc table (now `AI_USAGE.md`) | A reader can run and trigger both endpoints from README alone | `docs: add run and swagger instructions`; `docs: summarise ai-assisted development` |
| 9 ✅ done | `fix/final-review` | Architecture review, dead code, full change-reviewer pass over `main`, full test run; upstream's new submission checklist (`ASSUMPTIONS.md`, `AI_USAGE.md`, literal-value tests) | No open blockers; `./mvnw -B verify` green | `docs: …` per deliverable (see HANDOFF task log); `refactor: remove comments from production code`; `test: pin one transaction per update batch` |

## 11. Out of scope / risks

- **Invalid input / exception handling** — README says not required; no validation or error mapping.
- **Idempotency of update-all** — each POST applies one month by design (assumption); guard is an extension.
- **Partial failure mid-run** — per-batch commits can lead to double interest on re-run (decision 6).
- **Concurrent update-all calls** — serialized per batch by `FOR UPDATE`; each call still applies its month (no "run in progress" rejection).
- **`days` progression** — not incremented anywhere (legacy behaviour); thresholds are never crossed by updates.
- **Authorization / authentication** — not in requirements.
- **Creating deposits / withdrawals** — no endpoint allowed beyond the two; data comes from the seed.
- **GET over a huge table** — returns everything as required; pagination is an extension.
- **Docker required** — for tests (Testcontainers) and local run (compose); CI runners have Docker.
- **Negative balances** — produce negative interest (legacy); not validated.
