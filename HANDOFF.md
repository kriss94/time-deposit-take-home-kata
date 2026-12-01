# HANDOFF

Concise working log. Read at the start of every task (see [AGENTS.md](AGENTS.md)).

## Current state

- **Done:** Kotlin-only repo at root, Spring Boot 4.2 skeleton with springdoc-openapi, Maven Wrapper + enforcer, CI/CodeQL/dependency review/Dependabot, AI agent setup, implementation plan ([PLAN.md](PLAN.md)), characterization tests pinning legacy `updateBalance` (`TimeDepositCalculatorTest`, PLAN.md §2 cases 1–18), interest calculation split into one `InterestPolicy` per plan in `domain.interest` with the calculator delegating to them, PostgreSQL persistence (Flyway V1 + `db/seed` sample data, `compose.yaml`), `JdbcTimeDepositRepository` behind the `TimeDepositRepository` port, `TimeDepositWithWithdrawals`/`Withdrawal` read model, `UpdateAllBalancesService` (keyset batches, transaction per batch), policies wired by `InterestPolicyConfiguration`, the two business endpoints `GET /time-deposits` and `POST /time-deposits/balance-updates` (`TimeDepositController`, `TimeDepositResponse`/`WithdrawalResponse`, `ListTimeDepositsService`, springdoc annotations), HTTP E2E and OpenAPI contract tests. Functionally complete.
- **Next task:** `feat/submission-docs` ([PLAN.md §10](PLAN.md#10-delivery-plan) step 8) — append the README sections (run, Swagger walkthrough, assumptions, AI summary), based on the walkthrough below; finish `docs/ai/AI_WORKFLOW.md`.
- **Run locally:** Docker running, then `./mvnw spring-boot:run` — Spring Boot's Docker Compose support starts `postgres:18.1-alpine` from `compose.yaml` on a random host port, Flyway applies V1 and the seed. Reset data: `docker compose down -v`. Tests need Docker too (Testcontainers). Port 8080 taken: add `-Dspring-boot.run.arguments=--server.port=8081`.
- **Blockers:** none.

## Manual walkthrough (verified 2026-12-01, step 7)

Run from the repo root with Docker running (bash; the app was run on port 8081 because 8080 was in use — use 8080 normally).

1. `docker compose down -v` — fresh database, so the seed is applied from scratch.
2. `./mvnw spring-boot:run` — wait for `Started TimeDepositApplicationKt`; the log shows Flyway "Successfully applied 2 migrations".
3. `curl -s http://localhost:8080/time-deposits` → HTTP 200, 8 deposits, every balance as in the "Balance" column of [PLAN.md §7](PLAN.md#7-persistence) (`1000.00`, id 8 `18.00`); deposit 2 has withdrawals 1 (`100.00`, `2026-10-15`) and 2 (`50.00`, `2026-11-02`), deposit 4 has withdrawal 3 (`250.00`, `2026-11-20`), the others `[]`.
4. `curl -s -i -X POST http://localhost:8080/time-deposits/balance-updates` → `HTTP/1.1 204`, no body.
5. `curl -s http://localhost:8080/time-deposits` → HTTP 200, balances by id: 1 `1000.00`, 2 `1000.83`, 3 `1000.00`, 4 `1004.17`, 5 `1002.50`, 6 `1000.00`, 7 `1000.00`, 8 `18.01` (PLAN.md §7 "after one POST"); days and withdrawals unchanged. Each further POST applies one more month.
6. `curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8080/swagger-ui/index.html` → `200`. In Swagger UI: "Time deposits" → `POST /time-deposits/balance-updates` → Try it out → Execute (204), then `GET /time-deposits` → Try it out → Execute.
7. Stop the app (Ctrl+C); `docker compose down -v` to reset the data.

## Decisions

1. Kotlin chosen; other language variants removed — keeps the repo focused on one solution.
2. Kotlin project moved from `kotlin/` to repo root (no package change) — standard Maven layout, simpler CI and tooling.
3. `pom.xml` upgraded and cleaned up (Kotlin, JUnit, AssertJ, Surefire; removed unused exec plugin and deprecated `kotlin-stdlib-jdk8`) — current, supported toolchain without dead config.
4. Spring Boot 4.2 skeleton with web + springdoc-openapi; groupId `org.ikigaidigital`; entry point in `org.ikigaidigital` — REST + OpenAPI contract required by README; same package as legacy code so component scan covers it.
5. Transitive dependencies with known CVEs overridden in `pom.xml` — keep dependency review / CodeQL green without waiting for upstream releases.
6. Maven Wrapper with pinned, checksum-verified Maven; enforcer rules for minimum Maven and Java versions — reproducible builds; hiring company requires Java >= 17.
7. CI pipeline, CodeQL, dependency review, Dependabot, CODEOWNERS, PR template — safety net for AI-generated changes and visible DevOps hygiene.
8. AI agent rules in `AGENTS.md`, working log in `HANDOFF.md`, prompts stored verbatim in `docs/ai/prompts/`; `CLAUDE.md` imports `AGENTS.md` — tool-agnostic rules, Claude Code reads `CLAUDE.md` natively but not `AGENTS.md`.
9. Read-only `change-reviewer` subagent (`.claude/agents/change-reviewer.md`) run at the end of each task — catches kata-constraint and `AGENTS.md` violations before the human reviews and commits; no Edit/Write tools and instructed to use Bash only for read-only git and `./mvnw -B verify` (prompt-enforced), so it reports instead of "fixing" things unreviewed.
10. Implementation plan approved; full list with reasons and rejected alternatives in [PLAN.md §8](PLAN.md#8-decisions). Highlights:
    - Update all = `POST /time-deposits/balance-updates` → 204 (was open question 1) — not idempotent, each call = one month.
    - `withdrawals` in GET = full list `{id, amount, date}` (was open question 2) — README names the field after the `withdrawals` table.
    - `TimeDepositCalculator` is the production entry point delegating to one `InterestPolicy` per plan (was open question 3) — single implementation guarded by characterization tests; no-arg constructor kept.
    - Policies registered by a filtered component scan; shared 30-day rule used by the existing policies — a new plan is one new file.
    - Update all: keyset batches + JDBC batch update, transaction per batch; GET: two queries, no pagination.
    - PostgreSQL + Flyway + `JdbcClient`; local DB via `compose.yaml`; seed in a separate `db/seed` location; code-first springdoc; no inbound port interfaces.
11. Characterization tests assert exact `Double` values (no tolerance) and treat the legacy code as the truth; case 18 (basic 150.00, interest exactly 0.125 → 150.13) added to PLAN.md §2 because a `HALF_UP` → `HALF_EVEN` mutant survived cases 1–17.
12. All three existing policies call `NoInterestPeriod`; premium also keeps its own `days > 45` — redundant for premium today, kept deliberately because README states the 30-day rule for every existing plan (PLAN.md §4).
13. `NoInterestPeriod` is an `object` with one function, not an `InterestPolicy` — the step 6 filtered scan registers only `InterestPolicy` implementations. Duplicate plan types in the calculator's list fail fast with `require` (`IllegalArgumentException` naming the plan type) instead of `associateBy` silently keeping the last one. A custom list replaces `legacyPolicies()`, it is not merged with it.
14. No explanatory comments in the step 5 code (human decision): the assumptions behind the policies and the calculator (30-day rule, 365-day student year, unknown plan 0%, redundant premium 30-day check) are recorded here and in PLAN.md §2/§4 instead. This departs from README's "justify assumptions in code comments".
15. Repository port (step 6 brief): `findBatchAfter(lastId: Int, limit: Int): List<TimeDeposit>` (`WHERE id > ? ORDER BY id LIMIT ?`, `FOR UPDATE` since step 7 — decision 27), `updateBalances(deposits)` (writes balance only), `findAllWithWithdrawals()` (ordered by deposit id). Read model `TimeDepositWithWithdrawals` / `Withdrawal` in `domain` with `BigDecimal` money, `LocalDate` date — Double exists only on the legacy `TimeDeposit` used for the calculation.
16. Identity columns are `GENERATED BY DEFAULT AS IDENTITY` (not `ALWAYS`) so the seed and tests can insert explicit ids; the seed then moves the sequences with `setval`. All columns `NOT NULL`, FK + index on `withdrawals.time_deposit_id`, no `CHECK` on `plan_type`. Migration file is `V1__create_time_deposit_tables.sql` (step 6 brief; PLAN.md previously named it differently).
17. Batch size is the plain property `time-deposit.balance-update.batch-size` (500 in `application.yml`, kept as `.yml`), injected with `@Value`; no `@Validated` properties class. The service rejects a non-positive value with `require`, because batch size 0 would loop forever (`0 == batchSize` on every empty batch).
18. Balances are written with `JdbcClient.sql(...).batch()` (Spring Framework 7.1), not `JdbcTemplate.batchUpdate(sql, collection, batchSize, setter)` as the step 6 brief said: that overload is deprecated in 7.1 (compiler warning). The new API delegates to `JdbcTemplate.batchUpdate(sql, List<Object[]>)` (checked in the bytecode), so it is still one JDBC batch per keyset batch, and the adapter needs only `JdbcClient`.
19. Testcontainers: `TestcontainersConfiguration` exposes a `@Bean @ServiceConnection` container per Spring test context (Boot's standard pattern), same `postgres:18.1-alpine` tag as `compose.yaml`. Three contexts → three containers: repository test (seed off), smoke test (default config, seed on), seed test (batch size 3 property, seed on, `@DirtiesContext` so its updated balances never leak into a shared context — `/code-review` finding).
20. `@Service` on application services and `@Repository` on the JDBC adapter are fine; `domain` and `domain.interest` stay annotation-free. The policies reach Spring only through `InterestPolicyConfiguration`'s filtered scan (`ASSIGNABLE_TYPE` `InterestPolicy`); `InterestPolicyConfigurationTest` pins the registered set to exactly `basic`, `student`, `premium`.
21. Known limitations of update-all are documented in a short KDoc on `UpdateAllBalancesService` (partial failure leaves earlier batches updated) — no "last interest month" column. Consequence for the API: a GET during a POST run can show some deposits with this month's interest and others without, because POST commits per batch. GET isolation cannot fix that (all balances come from one `SELECT`, and the app never writes withdrawals), so `ListTimeDepositsService` has no `@Transactional`. This assumes no writers outside the app: a withdrawal inserted by manual SQL between GET's two queries could be missing from that response.
22. Money in the API (`balance`, `amount`) is a JSON number with exactly two decimals (`1000.00`), `BigDecimal` from the DB to Jackson; dates are ISO `yyyy-MM-dd` strings. Pinned by `TimeDepositApiTest` comparing the raw response body (a JSON parser would accept `1000.0`). A `Double` DTO mutant fails 3 tests.
23. DTOs `TimeDepositResponse` / `WithdrawalResponse` are separate from the read model; mapping by `toResponse()` extension functions in `adapter.web`. Controller is thin (one service call + mapping per handler); POST uses `@ResponseStatus(HttpStatus.NO_CONTENT)`; GET declares `produces = application/json` so the spec does not say `*/*`. `ListTimeDepositsService` only delegates (inbound port, PLAN decision 14), so no unit test of its own — covered by `TimeDepositApiTest`; `InMemoryTimeDepositRepository.findAllWithWithdrawals` still throws (unused).
24. OpenAPI title/version via `springdoc.open-api.info.*` in `application.yml` — no code, no `OpenAPI` bean. Swagger examples avoid trailing zeros (`99.99`), because swagger-core stores numeric examples as numbers (`100.00` showed as `100.0`).
25. HTTP E2E client: Spring Framework 7 `RestTestClient.bindToServer()` with `@LocalServerPort` against `RANDOM_PORT` — real HTTP, already in `spring-test`; `TestRestTemplate` is in the separate `spring-boot-resttestclient` module in Boot 4, so no new dependency. Contract test parses `/v3/api-docs` with Jackson 3 `JsonMapper`.
26. `TimeDepositApiTest` loads the real seed with `@Sql("classpath:db/seed/R__seed_sample_data.sql")` after a class-level `@Sql` `TRUNCATE ... RESTART IDENTITY` (`@SqlMergeMode(MERGE)`; `@Sql` runs before `@BeforeEach`, so truncating there would wipe the seed). `OpenApiContractTest` has the same configuration and shares its context — four Testcontainers PostgreSQL containers per build now.
27. After `/code-review` (step 7, human decision): `findBatchAfter` reads with `FOR UPDATE`, because the POST endpoint lets anyone start overlapping runs (e.g. a double click in Swagger UI) and two runs reading the same old balance would lose a month. Now an overlapping run waits per batch and applies its month on top — two POSTs = two months, even concurrently. Pinned by a repository test (a concurrent write to a batch row hits `lock_timeout`, SQL state `55P03`; a row outside the batch is writable); the test fails without `FOR UPDATE`. Rejected `pg_try_advisory_lock` (needs error-to-HTTP mapping). The POST description now says the call is synchronous and must not be retried after a timeout.

## Assumptions

Checked against the code while planning ([PLAN.md §2](PLAN.md#2-legacy-behaviour)); where code and README wording differ, the code wins.

1. One `updateBalance` call = one month of interest (`balance * annualRate / 12` in each `domain.interest.*InterestPolicy`). Confirmed by `TimeDepositCalculatorTest`.
2. `days` is never incremented (calculator and update endpoint only change `balance`) — updates never move a deposit across a threshold. Calculator part confirmed by `TimeDepositCalculatorTest`.
3. Withdrawals do not affect interest; stored `balance` is already net of withdrawals; update-all does not read withdrawals.
4. Unknown plan type gets 0% interest, balance unchanged (no policy registered for it in `TimeDepositCalculator`). Confirmed by `TimeDepositCalculatorTest`.
5. Student earns interest on days 31–365, none from day 366 (`days < 366`). Confirmed by `TimeDepositCalculatorTest`.
6. Premium interest starts on day 46 (`days > 45`). Confirmed by `TimeDepositCalculatorTest`.
7. No interest for days ≤ 30 (`days > 30`); README limits the rule to "existing" plans, so a future plan may opt out. Confirmed by `TimeDepositCalculatorTest`.
8. Money is `Double` in `TimeDeposit` and `NUMERIC(15,2)` in the DB (15 significant digits, so every stored balance round-trips exactly through `Double`; a balance growing past 9,999,999,999,999.99 fails the write instead of silently losing cents); conversion only in the persistence adapter: `BigDecimal.valueOf(d).setScale(2, HALF_UP)` on write (the in-memory balance can drift, e.g. `10.139999999999999`), `getBigDecimal(...).toDouble()` on read. The "list all" read model keeps `BigDecimal` from the DB, so JSON never sees Double drift.
9. Swagger/OpenAPI paths are not business endpoints; a contract test asserts exactly two business paths.
10. Plan types are case-sensitive strings (`basic` / `student` / `premium`); no DB `CHECK` on `plan_type`. Confirmed by `TimeDepositCalculatorTest`.
11. Rounding reproduces the legacy arithmetic exactly: interest as `balance * rate / 12` in `Double` (this order), then `BigDecimal(double).setScale(2, HALF_UP)`, half-up on exact ties (case 18). A pure BigDecimal or reordered calculation differs by a cent (basic 18.00: legacy 0.01, pure 0.02). Confirmed by `TimeDepositCalculatorTest`.
12. GET uses separate response DTOs; `TimeDeposit` gets no new fields.
13. Sample data is seeded by Flyway from `db/seed` (no create endpoint allowed); the repository test disables it and inserts its own data; the smoke and seed tests keep it on; the HTTP tests keep it on, then truncate and reload it with `@Sql`.
14. Physical names are snake_case (`time_deposits`, `plan_type`, `time_deposit_id`); README names are logical.
15. Calling update-all twice applies two months of interest — no idempotency guard; a re-run after a mid-run failure double-applies interest to already committed batches. Calculator level (two calls = two months, `1000.83` → `1001.6600000000001`) confirmed by `TimeDepositCalculatorTest`; HTTP level (two POSTs → `1001.66`, stored with 2 dp) confirmed by `TimeDepositApiTest`.
16. Update-all is meant to run once a month (e.g. a scheduler); overlapping runs are not rejected but are safe — each applies one month (decision 27).
17. The `db/seed` location is on by default, in every environment (human decision after `/code-review`, step 6): the kata has no create endpoint, so `./mvnw spring-boot:run` must show data without extra flags. A real deployment would enable the seed only in a local profile. A schema change adding a `NOT NULL` column must update the seed in the same change (PLAN.md §7).

## Open questions

None.

## Task log

| Date | Branch | PR | Summary |
|---|---|---|---|
| 2026-12-01 | `feat/spring-boot-setup` | #1 | Kotlin-only repo at root, pom cleanup, Spring Boot 4.2 + springdoc skeleton, CVE overrides, context smoke test. |
| 2026-12-01 | `chore/ci-and-repo-safeguards` | #2 | Maven Wrapper + enforcer, CI build & test, CodeQL, dependency review, Dependabot, CODEOWNERS, PR template. |
| 2026-12-01 | `feat/ai-agent-setup` | #3 | `AGENTS.md`, `HANDOFF.md`, `CLAUDE.md`, AI workflow docs skeleton, prompts log; read-only `change-reviewer` subagent wired into workflow and definition of done. |
| 2026-12-01 | `feat/implementation-plan` | #4 | `PLAN.md`: traceability, characterization cases, architecture, extensibility, scalability, API, persistence, tests, delivery steps 4–9; open questions 1–3 resolved; assumptions confirmed. |
| 2026-12-01 | `feat/characterization-tests` | #5 | `TimeDepositCalculatorTest`: PLAN.md §2 cases 1–18 as parameterised groups per rule + multi-element list (distinct balances, whole-deposit compare), double call; exact `Double` asserts; boundary mutants verified to fail; case 18 pins `HALF_UP`. |
| 2026-12-01 | `feat/interest-strategies` | #6 | `InterestPolicy` + basic/student/premium policies + `NoInterestPeriod` in `domain.interest`; calculator delegates via a `planType` map, keeps legacy rounding and no-arg constructor; characterization tests unchanged and green; 3 extensibility tests (custom policy applied and centrally rounded, unregistered plan 0%, duplicate rejected); rate-precompute, no-rounding and no-duplicate-check mutants verified to fail. |
| 2026-12-01 | `feat/persistence` | #7 | PostgreSQL + Flyway V1 (`NUMERIC(15,2)` money) + `db/seed` (8 deposits, 3 withdrawals), `compose.yaml`; `TimeDepositRepository` port, `JdbcTimeDepositRepository` (keyset batch read, `JdbcClient` batch write rounded to 2 dp, two-query list with in-memory grouping); `TimeDepositWithWithdrawals`/`Withdrawal` read model; `UpdateAllBalancesService` (keyset batches, transaction per batch); `InterestPolicyConfiguration`. Tests: service with copying in-memory fake, config scan, Testcontainers repository (incl. empty batch write), seed + update integration, smoke on Testcontainers. Mutants verified to fail: no save, `lastId` not advanced (caught by `@Timeout`), `days` written. |
| 2026-12-01 | `feat/time-deposit-api` | #8 | `GET /time-deposits` + `POST /time-deposits/balance-updates` (204) in `TimeDepositController`, response DTOs with `toResponse()` mapping, `ListTimeDepositsService`, springdoc annotations + title via properties. `TimeDepositApiTest` (real HTTP via `RestTestClient`, seed via `@Sql`, raw-body asserts: empty DB, README schema, one POST = PLAN §7 values, two POSTs = two months) and `OpenApiContractTest` (exact paths/methods, POST 204 without body). Mutants verified to fail: `Double` balance, POST 200, extra endpoint. Manual curl walkthrough recorded above. After `/code-review`: batch read `FOR UPDATE` against overlapping POSTs (repository lock test; fails without it), POST description warns against retry after timeout. |
