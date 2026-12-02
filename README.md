> **Solution:** see [Solution](#solution) (run instructions, Swagger walkthrough, design), [ASSUMPTIONS.md](ASSUMPTIONS.md) and [AI_USAGE.md](AI_USAGE.md).

# Time Deposit Refactoring Kata - Take-Home Assignment

## XA Bank Time Deposit

### Context
A junior developer implemented domain logic for a time deposit system but did not complete the API functionality. Your task is to refactor the existing codebase to implement all required functionalities based on the provided business requirements, ensuring no breaking changes occur.

### Requirements

1. **API Endpoints**:
    - Create a RESTful API endpoint to update the balances of all time deposits in the database.
    - Create a RESTful API endpoint to retrieve all time deposits.
        - The GET endpoint should return a list of all time deposits with the following schema:
            - `id`
            - `planType`
            - `balance`
            - `days`
            - `withdrawals`

2. **Database Setup**:
    - Store all time deposit plans in a database.
    - Define the following tables:
        - `timeDeposits`:
            - `id`: Integer (primary key)
            - `planType`: String (required)
            - `days`: Integer (required)
            - `balance`: Decimal (required)
        - `withdrawals`:
            - `id`: Integer (primary key)
            - `timeDepositId`: Integer (foreign key, required)
            - `amount`: Decimal (required)
            - `date`: Date (required)

3. **Interest Calculation**:
    - Implement logic to calculate monthly interest based on the plan type:
        - **Basic Plan**: 1% interest
        - **Student Plan**: 3% interest (no interest after 1 year)
        - **Premium Plan**: 5% interest (interest starts after 45 days)
    - No interest is applied for the first 30 days for any existing plans.

4. **Refactoring Constraints**:
    - Do not introduce breaking changes to the shared `TimeDeposit` class or modify the `updateBalance` method signature.
    - Ensure the design is extensible to accommodate future complexities in interest calculations.

5. **Code Quality**:
    - Adhere to SOLID principles, design patterns, and clean code practices where applicable.

6. **AI-Assisted Development**:
    - Set up an AI harness or agent workflow and use it throughout the development for this take-home exercise.
    - Briefly document the tools and setup used (e.g., LLMs, coding assistants, agentic frameworks, configuration).
    - Ensure your AI setup is practical and reproducible.
    - Include any custom rules, system prompts, or agent configurations used.
    - Include a brief summary of which parts of the solution were AI-assisted and why.

### Important Guidelines
- The existing `TimeDepositCalculator.updateBalance` method is functioning correctly. Ensure its behavior remains unchanged after refactoring.
- The final solution must include **exactly two API endpoints**. Do not develop additional endpoints.
- **Do not** create a pull request or a new branch in the ikigai-digital repository. Instead, fork the repository into your own GitHub repository and develop the solution there.
- Handling invalid input or exceptions is not required.
- Use any tools, frameworks, or libraries you find suitable.
- In case of ambiguity, make logical assumptions and justify them in code comments.

### Preferred Stack
- Use an OpenAPI Swagger contract.
- Embrace Hexagonal Architecture.
- Follow atomic commit practices.
- Utilize testcontainers.
- Leverage AI-assisted development tools for code generation, testing, and refactoring.

### Submission Instructions
- Provide clear instructions on how to trigger the endpoints using the Swagger contract.
- Email the link to your public GitHub repository.
- Include `ASSUMPTIONS.md`: some details are left out on purpose. For each one you noticed, write a line or two: what was unclear, what you assumed, and why.
- Include `AI_USAGE.md`: what tools and setup you used and why (including custom rules or agent configuration); the brief you gave your agent, pasted as written; 3 to 5 key prompts; at least two agent corrections, how you caught each, and what you changed so it doesn't recur; and how you proved `updateBalance` behaves the same.
- Optional: in `AI_USAGE.md`, you may add an approximate cost of this take-home (subscription or API spend, tokens if known), and the model or combination of models you'd recommend for this kind of task and why. This is optional. Leaving it out won't count against you.
- Include tests that show your refactor did not change the existing calculator's results. Assert literal expected values; do not re-implement the calculation in the test code.


## Solution

Kotlin, Spring Boot 4.2, PostgreSQL with Flyway, springdoc-openapi, Testcontainers. Plan and design rationale: [PLAN.md](PLAN.md). Assumptions: [ASSUMPTIONS.md](ASSUMPTIONS.md). AI setup, prompts and how the unchanged behaviour was proved: [AI_USAGE.md](AI_USAGE.md). Decisions log: [HANDOFF.md](HANDOFF.md).

### Quick start

Prerequisites: Java 17+ and Docker running. Maven comes with the wrapper.

```bash
./mvnw spring-boot:run
```

- Spring Boot's Docker Compose support starts PostgreSQL from [`compose.yaml`](compose.yaml) (`postgres:18.1-alpine`, random host port).
- Flyway applies the schema (`db/migration`) and the sample data (`db/seed`). The log shows `Successfully applied 2 migrations`.
- The app listens on port 8080. If 8080 is taken: `./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081` (and use 8081 in the URLs below).
- Stop with Ctrl+C. Spring Boot then stops the PostgreSQL container but does not remove it.

**Reset the sample data.** A POST changes balances permanently, and a restart keeps them: the container and its volume survive, and Flyway does not re-run the unchanged seed (which also uses `ON CONFLICT DO NOTHING`). For a fresh database, stop the app and run:

```bash
docker compose down -v
```

The next `./mvnw spring-boot:run` creates a new container and loads the seed again.

### Trigger the endpoints with Swagger

1. Open http://localhost:8080/swagger-ui/index.html and expand **Time deposits**.
2. `GET /time-deposits` → **Try it out** → **Execute**. Response 200 with the 8 sample deposits below.
3. `POST /time-deposits/balance-updates` → **Try it out** → **Execute**. Response 204, no body.
4. `GET /time-deposits` → **Execute** again. The balances now include one month of interest.

| id | plan | days | balance before | after one POST | demonstrates |
|---|---|---|---|---|---|
| 1 | basic | 30 | 1000.00 | 1000.00 | no interest in the first 30 days |
| 2 | basic | 31 | 1000.00 | 1000.83 | basic 1% p.a. from day 31; has 2 withdrawals |
| 3 | premium | 45 | 1000.00 | 1000.00 | premium earns nothing up to day 45 |
| 4 | premium | 46 | 1000.00 | 1004.17 | premium 5% p.a. from day 46; has 1 withdrawal |
| 5 | student | 365 | 1000.00 | 1002.50 | student 3% p.a. still on day 365 |
| 6 | student | 366 | 1000.00 | 1000.00 | student earns nothing after 1 year |
| 7 | gold | 100 | 1000.00 | 1000.00 | unknown plan: 0%; `withdrawals: []` |
| 8 | basic | 31 | 18.00 | 18.01 | legacy rounding kept (exact decimal maths would give 18.02) |

Each POST applies one more month of interest, so it is not idempotent. `days` and withdrawals never change.

The same from a terminal:

```bash
curl -s http://localhost:8080/time-deposits
curl -s -i -X POST http://localhost:8080/time-deposits/balance-updates
curl -s http://localhost:8080/time-deposits
```

The OpenAPI contract is served at http://localhost:8080/v3/api-docs.

### Run the tests

```bash
./mvnw verify
```

Docker must be running: the persistence and HTTP tests start PostgreSQL with Testcontainers. CI runs `./mvnw -B verify`.

- **Characterization** – `TimeDepositCalculatorTest` pins legacy `updateBalance` results to the exact `Double` (18 cases: days 30/31, 45/46, 365/366, unknown and case-sensitive plan, rounding). Written before the refactor.
- **Domain / application** – calculator extensibility in `TimeDepositCalculatorTest` (custom policy, unregistered plan, duplicate plan type), added with the refactor; `UpdateAllBalancesServiceTest` runs the real calculator over an in-memory repository with several batch sizes; `InterestPolicyConfigurationTest` pins the scanned policies.
- **Repository (Testcontainers)** – `JdbcTimeDepositRepositoryTest`: keyset paging, row locks, only `balance` written (stored with 2 dp), withdrawals grouped; `UpdateAllBalancesServiceTransactionTest`: a batch stays locked against overlapping runs while its interest is calculated; `SampleDataBalanceUpdateTest`: the seed plus one update with batch size 3.
- **HTTP end-to-end** – `TimeDepositApiTest`: real HTTP on a random port; README schema, two-decimal money, ISO dates, POST → 204, one and two POSTs.
- **Contract** – `OpenApiContractTest`: `/v3/api-docs` has exactly the two business paths; POST documents only 204.
- **Smoke** – `TimeDepositApplicationTest`: the application context starts against a Testcontainers database.

**The refactor did not change the calculator's results.** `TimeDepositCalculatorTest`, `UpdateAllBalancesServiceTest`, `SampleDataBalanceUpdateTest` and `TimeDepositApiTest` assert literal expected values (e.g. `18.01`, `1001.6600000000001`) and never re-implement the calculation. The characterization tests pass on the pre-refactor commit too: [AI_USAGE.md → section 5](AI_USAGE.md#5-how-we-proved-updatebalance-behaves-the-same) has the commands.

### Design in brief

Hexagonal: `adapter → application → domain`. The domain imports nothing from Spring, JDBC or web.

```
org.ikigaidigital
├── TimeDeposit, TimeDepositCalculator   legacy public API; the calculator delegates to interest policies
├── domain                               read model for "list all" (TimeDepositWithWithdrawals, Withdrawal)
│   └── interest                         InterestPolicy, one class per plan, NoInterestPeriod (30-day rule)
├── application                          use-case services + TimeDepositRepository (outbound port)
├── adapter.web                          TimeDepositController, response DTOs, OpenAPI annotations
├── adapter.persistence                  JdbcTimeDepositRepository (SQL, Double ↔ BigDecimal)
└── config                               InterestPolicyConfiguration (policy scan, calculator bean)
```

- **POST** `/time-deposits/balance-updates`: the controller calls `UpdateAllBalancesService`, which reads deposits in keyset batches, runs `TimeDepositCalculator.updateBalance` on each batch and writes the balances back.
- **GET** `/time-deposits`: the controller calls `ListTimeDepositsService`, which loads all deposits and their withdrawals with two queries; the controller maps them to response DTOs.

Details, sequence diagrams and rejected alternatives: [PLAN.md](PLAN.md) §3–§8.

### Scalability

Two meanings are addressed. Interest rules: each plan is one `InterestPolicy` class, registered by a filtered component scan and injected into the calculator, so a new plan needs no change to existing production code. Volume: update-all reads batches with `WHERE id > ? ORDER BY id LIMIT ?` (500 rows by default, `time-deposit.balance-update.batch-size`), with one transaction and one JDBC batch update per batch, so the table is never loaded into memory at once. GET uses two queries (deposits, withdrawals) grouped in memory, so there is no N+1.

Known limitations:
- Partial failure: batches already committed keep their interest; a re-run applies it again.
- A single trigger (e.g. a monthly scheduler) is assumed. Overlapping POSTs are not rejected; each waits on the batch row locks (`FOR UPDATE`) and applies its own month.
- No pagination on GET: the README asks for all deposits, so a very large table comes back in one response.

### Adding a new interest plan

1. Add `src/main/kotlin/org/ikigaidigital/domain/interest/<Name>InterestPolicy.kt` implementing `InterestPolicy` (`planType` and `monthlyInterest`). Call `NoInterestPeriod.isOver` if the 30-day rule should apply.
2. Test its boundaries through `TimeDepositCalculator(listOf(<Name>InterestPolicy()))`. Test doubles of `InterestPolicy` must be anonymous objects: a named class in that package would be picked up by the scan.
3. Add the plan type to the expected set in `InterestPolicyConfigurationTest`, which pins exactly the registered plans.

No production file changes: the scan registers the policy, Spring injects it into the calculator, and `plan_type` has no DB `CHECK`. Rounding stays in the calculator.

### Assumptions

All 24 assumptions are in [ASSUMPTIONS.md](ASSUMPTIONS.md): what was unclear, what we assumed and why, and which test pins it. The README asks for code comments; the Kotlin production code deliberately has none, and ASSUMPTIONS.md justifies each assumption instead. Only the already applied `V1` migration keeps its two column comments, because editing it would change its Flyway checksum. Where the README wording and the legacy code differ, the code wins. The main ones:
- One POST = one `updateBalance` call = one month of interest at the annual rate ÷ 12, compounding on the current balance. The POST is not idempotent, and the caller sets the monthly cadence.
- `days` is the deposit's age, maintained outside this service, so updates never move a deposit across a threshold. Thresholds come from the code: interest from day 31, premium from day 46, student up to day 365, with no pro-rating. Unknown or differently cased plans earn 0%.
- Legacy `Double` rounding is kept to the cent (18.00 → 18.01). Money is stored as `NUMERIC(15,2)` and returned with two decimals.

### Out of scope

- Input validation and error mapping – the README says not required.
- Idempotent update-all – each POST is one month by design; a "last interest month" guard would be the extension.
- Recovery from a partial failure – per-batch commits, see Scalability.
- Rejecting concurrent runs – overlapping runs are serialized per batch, not refused (refusing needs error mapping).
- Incrementing `days` – the legacy code never does it and the requirements do not ask for it.
- Authentication and authorization – not in the requirements.
- Creating deposits or withdrawals – only two endpoints are allowed; data comes from the seed.
- Pagination on GET – the README asks for all deposits; keyset query parameters would be the extension.
- Rejecting negative balances – legacy behaviour kept (negative interest).

### AI-assisted development

Claude Code, an agent working in this repository, did the implementation under the rules in [AGENTS.md](AGENTS.md), which it loads through [CLAUDE.md](CLAUDE.md). From the AI setup (PR #3) onwards, each step started with a prompt drafted with Claude in the claude.ai app and reviewed and edited by the human; those prompts are stored verbatim in [docs/ai/prompts/](docs/ai/prompts/README.md), with follow-ups (prompts for the first two PRs are not saved in the repo). From then on the agent worked tests-first in small steps, kept [HANDOFF.md](HANDOFF.md) up to date and ran a read-only `change-reviewer` subagent ([.claude/agents/change-reviewer.md](.claude/agents/change-reviewer.md)) before proposing commits. The human created the branches, made the design decisions, reviewed every diff, committed and merged; the agent never pushed, and it committed only the last three reviewed step 9 commits, at the human's explicit request. Tools, the brief, key prompts, agent corrections, the proof that `updateBalance` is unchanged and per-step contributions: [AI_USAGE.md](AI_USAGE.md).
