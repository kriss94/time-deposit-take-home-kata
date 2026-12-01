Task: implement step 7 of PLAN.md – the two business endpoints, their OpenAPI documentation, ListTimeDepositsService, the response DTOs, and the HTTP end-to-end and contract tests. After this step the solution is functionally complete: a reviewer can start the app, open Swagger UI, call POST and see the result with GET.

Scope (from PLAN.md): TimeDepositController, TimeDepositResponse, WithdrawalResponse, ListTimeDepositsService, springdoc annotations, TimeDepositApiTest, OpenApiContractTest. Nothing else: no new business endpoints, no validation, no exception-to-HTTP mapping, no pagination (decisions 1, 2, 7, 12–14, scope §11).

Read before you start
AGENTS.md, HANDOFF.md, and in PLAN.md: API contract, code locations, sequences for GET/POST, decisions 1, 2, 7, 12–14, test strategy, step 7 delivery entry.
The step 6 code as it actually is – TimeDepositRepository, JdbcTimeDepositRepository, TimeDepositWithWithdrawals, Withdrawal, UpdateAllBalancesService, TestcontainersConfiguration, the seed file. Where PLAN.md and the code differ, the code wins; note the difference and update PLAN.md.
Run ./mvnw -B verify first and confirm it is green (Docker available).
Contract (as agreed in PLAN.md)
GET /time-deposits → 200, JSON array of {id, planType, balance, days, withdrawals}; withdrawals is the full list of {id, amount, date}, [] when none; deposits ordered by id, withdrawals by id.
POST /time-deposits/balance-updates → 204 No Content, no request body, no response body. Not idempotent: each call applies one month of interest.
No /api prefix, no versioning in the path.
Gaps in PLAN.md – resolved here
Money format: balance and amount are JSON numbers with exactly two decimals (1000.00, 1000.83, 100.00), coming from BigDecimal read from NUMERIC(19,2). No Double anywhere on the response path. Pin this in a test that cannot pass on 1000.0 – e.g. assert on the raw response body or parse numbers as BigDecimal and compare including scale (JsonPath parses to Double by default and would hide the problem).
Date format: ISO yyyy-MM-dd strings ("2026-10-15"), pinned by a test.
Mapping: small extension functions in adapter.web (TimeDepositWithWithdrawals.toResponse(), Withdrawal.toResponse()). DTOs are separate from domain types even though the fields match – the README schema is an HTTP contract, the read model is not.
Controller: thin – one call to a service per handler, mapping, nothing else. POST returns 204 via @ResponseStatus(HttpStatus.NO_CONTENT) (or ResponseEntity<Void> – pick one and keep it consistent).
ListTimeDepositsService.listAll(): delegates to findAllWithWithdrawals(). Thin on purpose: it is the inbound port (decision 14), so the controller never touches the repository.
springdoc: code-first annotations only (@Tag, @Operation, @ApiResponse), summaries/descriptions as in PLAN.md; the POST description states that it is not idempotent and runs in batches. @Schema(example = ...) on DTO fields so Swagger UI shows realistic values. API title/version via the simplest option (springdoc properties or a single OpenAPI bean in config) – no groups, no servers, no security schemes.
HTTP client for E2E: real HTTP against @SpringBootTest(webEnvironment = RANDOM_PORT), not MockMvc – the plan defines these as HTTP end-to-end tests. Spring Boot 4 / Spring Framework 7 moved and changed the HTTP test clients (TestRestTemplate, RestTestClient, RestClient); check what the managed dependencies provide and use the simplest real-HTTP option. Add a test dependency only if needed, and say why.
Tests

Assert HTTP responses and DB state; no mocks, no verify(). Shared Testcontainers PostgreSQL, TRUNCATE ... RESTART IDENTITY before each test.

TimeDepositApiTest

Fixture: for the main scenario load the real sample data by running the seed script with @Sql("classpath:db/seed/R__seed_sample_data.sql") after truncation, so the test exercises exactly the data a reviewer sees in Swagger – one source of truth, no copy of the seed in test code. Smaller tests may insert their own rows.
GET on an empty database → 200 and [].
GET returns the README schema: exactly the fields id, planType, balance, days, withdrawals (no extra fields), nested withdrawals in id order, [] for a deposit without withdrawals, two-decimal money, ISO dates.
POST → 204 with an empty body; a following GET shows every seed row with the value from the "after one POST" column of the PLAN.md seed table (boundaries 30/31, 45/46, 365/366, unknown plan, legacy rounding 18.00 → 18.01).
POST does not change days or withdrawals.
POST twice applies two months: basic 1000.00 on day 31 → 1000.83 → 1001.66 (stored with 2 dp, so no 1001.6600000000001 in the response). This documents the non-idempotency assumption.

OpenApiContractTest

/v3/api-docs has exactly two paths: /time-deposits with only get, and /time-deposits/balance-updates with only post. Compare the full set of paths and methods, so any extra endpoint (including an accidentally documented error controller) fails the test.
POST documents 204 and has no request body.

Test names describe behaviour ("POST applies one month of interest to every deposit"), not implementation.

Definition of done
./mvnw -B verify green, locally and in CI.
Manual walkthrough with the real app (./mvnw spring-boot:run with compose.yaml): curl GET → POST → GET on the seed data; report the responses and confirm they match the PLAN.md seed table. Confirm /swagger-ui/index.html returns 200. I will click through Swagger UI myself.
Write the exact walkthrough you used (commands and expected results) into HANDOFF.md – step 8 will turn it into the README instructions for reviewers.
TimeDeposit.kt diff empty; TimeDepositCalculatorTest unchanged; domain packages free of Spring/web imports; no unused code.
Finishing the task

Follow the end-of-task checklist in AGENTS.md:

HANDOFF.md: current state, next step (feat/submission-docs), decisions resolved above (money/date format, mapping, HTTP client), the walkthrough, any new assumptions or open questions, task log row.
PLAN.md: update the API contract and code locations where the implementation fills a gap or differs.
Save this prompt verbatim in docs/ai/prompts/07-time-deposit-api.md (same format as previous prompts), with a "Follow-ups" section.
Run the change-reviewer subagent; report its findings, what you fixed and what you deliberately left.
Propose atomic commits (Conventional Commits), each with its own tests, following PLAN.md:
feat: add list time deposits endpoint
feat: add update all balances endpoint
test: assert api exposes exactly two business endpoints
docs: record api decisions in plan and handoff
docs(ai): add time deposit api prompt
plus a PR description following .github/pull_request_template.md. Do not commit or push.

## Follow-ups

Baseline `./mvnw -B verify` was green (37 tests) with Docker running.

Differences between the brief and the code:
- The brief says `NUMERIC(19,2)`; since step 6 the columns are `NUMERIC(15, 2)` (HANDOFF assumption 8). The code wins; the money format is unaffected.
- HTTP client: Spring Framework 7's `RestTestClient.bindToServer()` with `@LocalServerPort`. It is already in `spring-test`, while `TestRestTemplate` moved to the separate `spring-boot-resttestclient` artifact in Boot 4 (checked: not in `spring-boot-test` 4.2.0). No new dependency.
- Money is pinned by comparing the raw response body (whitespace stripped from the expected text), not by parsing JSON.
- Truncation is a class-level `@Sql` merged with the method-level seed `@Sql` (`@SqlMergeMode(MERGE)`), because `@Sql` runs before `@BeforeEach`.
- "POST does not change days or withdrawals" is covered in the main POST test: the full expected body after POST includes days and withdrawals. It is not a separate test, to avoid a duplicate.
- API title and version come from `springdoc.open-api.info.*` in `application.yml`, with no code.
- No unit test for `ListTimeDepositsService` (pure delegation, covered by the E2E test); `InMemoryTimeDepositRepository.findAllWithWithdrawals` still throws.

Found during the manual run and fixed:
- GET was documented with content type `*/*`, so it now declares `produces = application/json`.
- swagger-core stores a numeric `@Schema` example as a number, so `100.00` showed as `100.0`. The `amount` example is now `99.99`.

Mutation checks, each restored from a backup copy:
- A `Double` balance in the DTO failed 3 API tests.
- POST returning 200 failed the 204 test (API and contract).
- An extra `GET /time-deposits/extra` failed the exactly-two-endpoints test (`but was: {..., "/time-deposits/extra"=["get"]}`). A first, malformed version of this mutant was discarded: sed had put it between `updateAllBalances`'s annotations and the function.

Manual walkthrough (recorded in HANDOFF.md):
- Port 8080 was already held by an older instance of this app (started 14:10, not by the agent), whose compose container had already exited. The agent left that instance running and used `--server.port=8081`.
- After `docker compose down -v`, GET returned the seed and POST returned `204`. The second GET returned 1000.00, 1000.83, 1000.00, 1004.17, 1002.50, 1000.00, 1000.00, 18.01, which matches PLAN.md §7. Days and withdrawals were unchanged.
- `/swagger-ui/index.html` returned 200, and `/v3/api-docs` showed the title, the two paths, `application/json` and the examples.
- The agent stopped its own instance and reset the DB again.

change-reviewer: no blockers, `./mvnw -B verify` green (43 tests).
- Fixed should-fix 1. HANDOFF had an open question proposing `REPEATABLE_READ` on GET, which was wrong: all balances come from one `SELECT`, and POST never writes withdrawals. A GET during a POST run shows a partly updated set because POST commits per batch, and GET isolation cannot change that. The open question was removed and the consequence noted under decision 21.
- Fixed nit 2: the controller properties were renamed to `*Service`, so they no longer share the handler's name.
- Fixed nit 3: both HTTP tests now inject the port with `@Autowired constructor`.
- Fixed nit 4: `OpenApiContractTest` now warns that the shared context's DB state is arbitrary.
- Fixed nit 5: PLAN §7 and HANDOFF assumption 13 now mention that the HTTP tests reload the seed.
- Left nit 1: the raw-body comparison also pins JSON key order. That is accepted as the price of pinning `1000.00` vs `1000.0` without another library.
- Left nit 6: `SampleDataBalanceUpdateTest` overlaps the POST E2E values, but it uniquely covers batch size 3 across 8 rows through the Spring wiring. It is a pre-existing test and outside the step 7 scope.

`/code-review` (run by the human after the change-reviewer) reported 1 important finding and 5 nits. The human chose what to apply:
- **Applied, important:** with POST public, two overlapping update-all runs (e.g. a double click in Swagger UI) could read the same old balance and lose a month. `findBatchAfter` now reads with `FOR UPDATE`: an overlapping run waits per batch and applies its month on top. A new repository test checks the lock. Inside the batch read's transaction, a concurrent write to the batch row hits `lock_timeout` (SQL state `55P03`, which Spring leaves as `UncategorizedSQLException`, so the first version of the assertion on `PessimisticLockingFailureException` failed even though the lock worked), while a row outside the batch stays writable. Without `FOR UPDATE` the test fails (`{1=null, 2=null}`). HANDOFF assumption 16 was rewritten and decision 27 added; PLAN §5/§9/§11 and the `UpdateAllBalancesService` KDoc were updated.
- **Applied:** the POST description says the call is synchronous and must not be retried after a timeout.
- **Applied:** the expected JSON in `TimeDepositApiTest` is joined from trimmed lines instead of having every whitespace character stripped, so string values with spaces stay intact.
- **Applied:** the in-memory fake's `findAllWithWithdrawals` message now states why it is not implemented. Implementing it would be unused code.
- **Applied:** decision 21 now states that GET assumes no writers outside the app.
- **Left:** GET loads the whole table in memory (PLAN decision 7, §11).

Second change-reviewer pass on the final state (at the human's request): no blockers, `./mvnw -B verify` green (44 tests). It confirmed the `FOR UPDATE` reasoning: an overlapping run re-reads the committed balance, rows are locked in id order so there is no deadlock, and the keyset loop is unaffected. It also found the lock test deterministic. The human chose what to apply:
- **Applied, should-fix:** decision 27 had been inserted between 21 and 22, so Markdown renumbered it and every "decision 27" reference pointed at the wrong item. Moved below 26.
- **Applied, nit 1:** the port `findBatchAfter` got a KDoc stating the lock contract; PLAN §7 and HANDOFF decision 15 now show `FOR UPDATE`.
- **Applied, nit 2:** a comment in `UpdateAllBalancesService` says the read, calculation and write must share the transaction that holds the locks. No Spring-wired concurrency test.
- **Applied, nit 3:** the lock test catches `DataAccessException` and reads the cause's SQL state, so a future Spring mapping of 55P03 to `CannotAcquireLockException` would not break it.
- **Left, nit 4:** a row deleted while a run waits for its lock would end the keyset loop early. Not reachable: nothing deletes deposits.

Commits: by the human's decision, the briefed `feat: add list time deposits endpoint` and `feat: add update all balances endpoint` were merged into one `feat: add time deposit api endpoints`, because the controller and `TimeDepositApiTest` hold both endpoints. `fix: lock update batch rows against overlapping runs` comes first. PLAN.md §10 was updated to match.
