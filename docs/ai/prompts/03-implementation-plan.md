Task: write PLAN.md – the implementation plan for the whole kata. In this step you do not write production code or tests and you do not touch pom.xml. The only files you change are: PLAN.md (new), HANDOFF.md, and docs/ai/prompts/03-implementation-plan.md (this prompt, verbatim).

Read before you start
AGENTS.md (the rules apply in full), HANDOFF.md, README.md (the single source of truth for requirements).
The legacy code: TimeDeposit, TimeDepositCalculator and the existing tests – read them line by line. The plan must follow from what the code actually does, not from what the README suggests.
Recruiter hints the plan must address:
"Make the solution scalable" – the most common reason for rejection. We read it two ways: (a) a new interest plan is added without modifying existing code (OCP), (b) "update all" works in batches: no loading the whole table into memory and no N+1.
Order of work: requirements → analysis → problems → tests → coverage → refactor → architecture review → dead code → review → full test run. Tests first, boundaries (29/30/31 etc.), test behaviour, not mocks. Don't over-engineer – I will have to defend every line during a 1-hour live coding session where the solution will be extended.
Deadline: Wednesday 2026-12-02, morning. Keep the plan concise and achievable in that time – no layers or abstractions "just in case".
Process – two phases

Phase 1 – analysis and decisions (stop after this phase). Present the following in your reply (not in a file):

A short summary of how updateBalance behaves (boundaries, rounding, unknown plan) and every nuance or pitfall you notice, including ones not yet recorded in HANDOFF.md.
For each decision below: 2–3 options, brief pros/cons, and your recommendation:
Open question 1: HTTP method and path for "update all balances" (starting point: POST, because the operation is not idempotent – confirm or refute), response status and body (empty? a summary such as the number of updated deposits?).
Open question 2: shape of withdrawals in the GET response (full list of {id, amount, date} vs count/sum) – refer to the exact wording of the README.
Open question 3: role of TimeDepositCalculator – entry point that delegates to the strategies vs a legacy facade used only by tests. Remember: the signature and behaviour of updateBalance must not change.
Extensibility mechanism: an interest policy interface per plan, how policies are registered (e.g. a collection of beans / a map keyed by planType), what happens with an unknown plan (0%), and where the shared "no interest for the first 30 days" rule lives.
Scalability of "update all": keyset pagination by id vs offset, batch size (configurable), transaction boundaries (per batch vs whole run – consequences of a failure halfway through), batched writes. Reject or justify the "single SQL UPDATE" variant (it bypasses domain logic). Concurrent POST calls – an assumption only, or a simple guard?
GET "list all": how to avoid N+1 for withdrawals (one query/JOIN, grouping in the adapter) and whether a large table calls for response pagination given that the README says "all" – recommendation plus what we leave as a possible live-coding extension.
Persistence: PostgreSQL + Flyway; JdbcClient/JdbcTemplate vs Spring Data JDBC vs JPA – pick the simplest option that handles batching well and doesn't drag in relationships. Money column type (NUMERIC(19,2)?), physical naming convention, index on the FK, seed data covering the boundaries (30/31, 45/46, 365/366, unknown plan).
OpenAPI: contract-first (YAML + generator) vs code-first (springdoc annotations) – choose with time and readability in mind; contract test asserting that /v3/api-docs has exactly 2 paths.
GET response model: a separate DTO instead of extending TimeDeposit; Double ↔ BigDecimal conversion at the adapter boundary (BigDecimal.valueOf), while the domain keeps the legacy rounding BigDecimal(double).setScale(2, HALF_UP).
A review of the 15 assumptions in HANDOFF.md: which ones the code/README confirms, which ones you want to change, which ones need my decision.
Questions for me – only those that cannot be resolved from the README and the code.

Then wait for my answer. Do not create PLAN.md until I approve the decisions.

Phase 2 – PLAN.md (after my decisions). Write PLAN.md in English. Sections:

Requirements traceability – table: README requirement / recruiter hint → design decision → where in the code → which test verifies it.
Legacy behaviour – description of updateBalance and the list of characterization test cases for step 4: plan × day × expected balance, with values computed from the current code, not from the README.
Architecture – minimal hexagonal: packages under org.ikigaidigital (domain, interest policies, application with in/out ports, web adapter, persistence adapter, configuration), the dependency rule (the domain does not know Spring), and where TimeDeposit and TimeDepositCalculator live (package unchanged). Package tree plus 1–2 sentences of justification per package. A flow diagram for both endpoints (Mermaid).
Extensibility – how to add a new plan step by step (which files are created; no existing file changes). This scenario is likely to come up in the live coding session.
Scalability – the "update all" algorithm (pseudo-code of the batch loop), transactions, batch size, the GET query without N+1, deliberate limitations.
API contract – both endpoints: method, path, status codes, example JSON responses, Swagger descriptions; the OpenAPI approach.
Persistence – draft Flyway migration DDL, seed data and the purpose of each row, choice of data access technology.
Decisions – resolved open questions 1–3 and the other decisions (briefly: decision + why + rejected alternatives).
Test strategy – test pyramid per layer as defined in AGENTS.md (domain → application with an in-memory fake → Testcontainers → HTTP end-to-end), no verify(); what each step tests.
Delivery plan – steps 4–9 (feat/characterization-tests, feat/interest-strategies, feat/persistence, feat/time-deposit-api, feat/submission-docs, final review): scope, definition of done, proposed split into atomic commits.
Out of scope / risks – invalid input handling, idempotency, concurrency, authorization etc. – one sentence each, with justification.

Rules for the plan: every decision has a 1–2 sentence justification; no components that no step will use; class names only where they help understand the plan.

Finishing the task

Follow the end-of-task checklist in AGENTS.md:

Save this prompt verbatim in docs/ai/prompts/03-implementation-plan.md (same format as the previous files in that directory), with a "Follow-ups" section for significant corrections made during the conversation.
HANDOFF.md: move open questions 1–3 to decisions (with a reference to PLAN.md), update the assumptions according to Phase 1, add new open questions (if any), add a task log row, and set "next step: feat/characterization-tests".
./mvnw -B verify – must stay green (no code changes).
Run the change-reviewer subagent; report its findings, what you fixed and what you deliberately left.
Propose atomic commits (Conventional Commits, e.g. docs: add implementation plan, docs: record planning decisions in handoff, docs(ai): add implementation plan prompt) and a PR description following .github/pull_request_template.md. Do not commit or push.

## Follow-ups

After Phase 1 the human asked (in Polish) to be asked the open questions one at a time, in Polish. Answers — all as recommended by the agent:
1. Update-all transaction boundary: transaction per batch (partial-failure risk documented).
2. Local run: `compose.yaml` at repo root + `spring-boot-docker-compose`.
3. Seed data: separate Flyway location `db/seed`, disabled in tests.
4. Inbound ports: application services without `UseCase` interfaces (AGENTS rule on single-implementation interfaces).
5. Update-all response: 204 No Content.
The human then approved all remaining Phase 1 decisions and asked to proceed to Phase 2.
