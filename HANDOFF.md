# HANDOFF

Concise working log. Read at the start of every task (see [AGENTS.md](AGENTS.md)).

## Current state

- **Done:** Kotlin-only repo at root, Spring Boot 4.2 skeleton with springdoc-openapi, Maven Wrapper + enforcer, CI/CodeQL/dependency review/Dependabot, AI agent setup, implementation plan ([PLAN.md](PLAN.md)), characterization tests pinning legacy `updateBalance` (`TimeDepositCalculatorTest`, PLAN.md §2 cases 1–18), interest calculation split into one `InterestPolicy` per plan in `domain.interest` with the calculator delegating to them, PostgreSQL persistence (Flyway V1 + `db/seed` sample data, `compose.yaml`), `JdbcTimeDepositRepository` behind the `TimeDepositRepository` port, `TimeDepositWithWithdrawals`/`Withdrawal` read model, `UpdateAllBalancesService` (keyset batches, transaction per batch), policies wired by `InterestPolicyConfiguration`. No HTTP endpoints yet.
- **Next task:** `feat/time-deposit-api` ([PLAN.md §6](PLAN.md#6-api-contract), §10 step 7) — controller, DTOs, `ListTimeDepositsService`, OpenAPI annotations, E2E + contract tests. `InMemoryTimeDepositRepository.findAllWithWithdrawals` currently throws; implement it if a `ListTimeDepositsService` test uses the fake.
- **Run locally:** Docker running, then `./mvnw spring-boot:run` — Spring Boot's Docker Compose support starts `postgres:18.1-alpine` from `compose.yaml` on a random host port, Flyway applies V1 and the seed. Reset data: `docker compose down -v`. Tests need Docker too (Testcontainers).
- **Blockers:** none.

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
15. Repository port (step 6 brief): `findBatchAfter(lastId: Int, limit: Int): List<TimeDeposit>` (`WHERE id > ? ORDER BY id LIMIT ?`), `updateBalances(deposits)` (writes balance only), `findAllWithWithdrawals()` (ordered by deposit id). Read model `TimeDepositWithWithdrawals` / `Withdrawal` in `domain` with `BigDecimal` money, `LocalDate` date — Double exists only on the legacy `TimeDeposit` used for the calculation.
16. Identity columns are `GENERATED BY DEFAULT AS IDENTITY` (not `ALWAYS`) so the seed and tests can insert explicit ids; the seed then moves the sequences with `setval`. All columns `NOT NULL`, FK + index on `withdrawals.time_deposit_id`, no `CHECK` on `plan_type`. Migration file is `V1__create_time_deposit_tables.sql` (step 6 brief; PLAN.md previously named it differently).
17. Batch size is the plain property `time-deposit.balance-update.batch-size` (500 in `application.yml`, kept as `.yml`), injected with `@Value`; no `@Validated` properties class. The service rejects a non-positive value with `require`, because batch size 0 would loop forever (`0 == batchSize` on every empty batch).
18. Balances are written with `JdbcClient.sql(...).batch()` (Spring Framework 7.1), not `JdbcTemplate.batchUpdate(sql, collection, batchSize, setter)` as the step 6 brief said: that overload is deprecated in 7.1 (compiler warning). The new API delegates to `JdbcTemplate.batchUpdate(sql, List<Object[]>)` (checked in the bytecode), so it is still one JDBC batch per keyset batch, and the adapter needs only `JdbcClient`.
19. Testcontainers: `TestcontainersConfiguration` exposes a `@Bean @ServiceConnection` container per Spring test context (Boot's standard pattern), same `postgres:18.1-alpine` tag as `compose.yaml`. Three contexts → three containers: repository test (seed off), smoke test (default config, seed on), seed test (batch size 3 property, seed on, `@DirtiesContext` so its updated balances never leak into a shared context — `/code-review` finding).
20. `@Service` on application services and `@Repository` on the JDBC adapter are fine; `domain` and `domain.interest` stay annotation-free. The policies reach Spring only through `InterestPolicyConfiguration`'s filtered scan (`ASSIGNABLE_TYPE` `InterestPolicy`); `InterestPolicyConfigurationTest` pins the registered set to exactly `basic`, `student`, `premium`.
21. Known limitations of update-all are documented in a short KDoc on `UpdateAllBalancesService` (partial failure leaves earlier batches updated; one run at a time) — no advisory lock or "last interest month" column.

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
13. Sample data is seeded by Flyway from `db/seed` (no create endpoint allowed); the repository test disables it and inserts its own data; the smoke and seed tests keep it on.
14. Physical names are snake_case (`time_deposits`, `plan_type`, `time_deposit_id`); README names are logical.
15. Calling update-all twice applies two months of interest — no idempotency guard; a re-run after a mid-run failure double-applies interest to already committed batches. Calculator level (two calls = two months, `1000.83` → `1001.6600000000001`) confirmed by `TimeDepositCalculatorTest`.
16. One update-all run at a time (e.g. a monthly scheduler) — no concurrency guard.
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
