# AI usage

How AI was used to build this solution. This file covers the README's "AI-Assisted Development" requirement and the `AI_USAGE.md` submission checklist. Sections follow the checklist order.

1. [Tools and setup, and why](#1-tools-and-setup-and-why)
2. [The brief](#2-the-brief)
3. [Key prompts](#3-key-prompts)
4. [Agent corrections](#4-agent-corrections)
5. [How we proved `updateBalance` behaves the same](#5-how-we-proved-updatebalance-behaves-the-same)
6. [AI contribution summary](#6-ai-contribution-summary)
7. [How to reproduce the setup](#7-how-to-reproduce-the-setup)
8. [Cost and model recommendation](#8-cost-and-model-recommendation)
9. [Appendix: every recorded correction](#appendix-every-recorded-correction)

## 1. Tools and setup, and why

AI was used at two levels:

- **Agent in the repo: Claude Code.** It did the implementation under [`AGENTS.md`](AGENTS.md): code, tests, docs, local runs, `./mvnw -B verify` and self-review. An agent that runs the build and the tests itself can prove its own changes instead of only suggesting code.
- **Prompt drafting and discussion: Claude in the claude.ai app.** A claude.ai project held a context document (requirements, recruiter hints, conventions, step plan). The human used it to draft the starting prompt for each step and to discuss decisions, then reviewed and edited every prompt before giving it to the agent. Keeping planning separate from the repository kept each agent session focused on one step. The prompts in [`docs/ai/prompts/`](docs/ai/prompts/README.md) are the ones the agent received.

Models and environment:

- **Claude Code model:** Claude Opus 5.5 (`claude-opus-5-5`) for every step, 1–9.
- **claude.ai model:** Claude Opus 5.5.
- **IDE:** IntelliJ IDEA.
- **Claude Code surface and permission mode:** the Claude Code CLI, run in the IntelliJ terminal. Steps 1–7 ran in the default permission mode, which asks before edits and commands. Steps 8 and 9 ran in auto mode. The repository has no `.claude/settings.json`, so no permissions are pinned in the project.

Configuration, all in the repository:

- [`AGENTS.md`](AGENTS.md) — tool-agnostic rules for any AI agent: constraints, scope, architecture, workflow, git and testing rules, definition of done. It is the standing brief: the agent loads it in every session.
- [`CLAUDE.md`](CLAUDE.md) — one line, `@AGENTS.md`. Claude Code reads `CLAUDE.md` natively and imports `AGENTS.md` through it.
- [`HANDOFF.md`](HANDOFF.md) — working log: current state, decisions, open questions, task log. The agent reads it at the start of each task.
- [`PLAN.md`](PLAN.md) — implementation plan, written by the agent in step 3 and approved by the human. Later steps follow it.
- [`ASSUMPTIONS.md`](ASSUMPTIONS.md) — the assumptions with stable IDs, each pinned by a named test where possible.
- [`docs/ai/prompts/`](docs/ai/prompts/README.md) — every prompt given to the agent from step 2 (PR #3) on, verbatim and in order. From 02 on, each ends with a "Follow-ups" section recording what happened after it.
- [`.claude/agents/change-reviewer.md`](.claude/agents/change-reviewer.md) — read-only Claude Code reviewer subagent. It checks the pending change against the kata constraints and `AGENTS.md` (hexagonal boundaries, money handling, scalability, tests, scope, docs), runs `./mvnw -B verify`, and reports findings ranked blocker / should fix / nit. It has no Edit or Write tools, so it reports problems instead of quietly "fixing" them. It runs at the end of each task, before commits are proposed.
- The `/code-review` command in Claude Code, run by the human after the change-reviewer in steps 4–7. It is a second, independent review.
- CI as a safety net for AI-generated changes: build and tests, CodeQL and dependency review on every PR ([`.github/workflows/`](.github/workflows/)).

Workflow per step:

1. The human drafts the step prompt with Claude in claude.ai, then reviews and edits it.
2. The human creates the task branch.
3. The agent reads `AGENTS.md`, `HANDOFF.md`, `PLAN.md` and the code. It implements tests first, in small steps, running `./mvnw -B verify`.
4. The agent runs `change-reviewer`, fixes blockers, updates `HANDOFF.md`, saves the prompt and proposes atomic commits and a PR description.
5. The human reviews the diff, optionally runs `/code-review`, and decides which findings to apply.
6. The human commits, opens the PR (CI runs) and merges into `main`. The agent never pushed, and it committed only at the very end of step 9: `AGENTS.md` forbids history- and branch-changing git commands, and the human explicitly allowed the agent to make the last three commits of step 9 after reviewing them.

## 2. The brief

The brief for the agent was prompt 01, the AI agent setup. Since then, [`AGENTS.md`](AGENTS.md), which that prompt created, has been the standing brief the agent loads in every session. Each later step adds its own prompt (section 3).

<details>
<summary>Prompt 01 — AI agent setup (<a href="docs/ai/prompts/01-ai-agent-setup.md">file</a>), verbatim</summary>

```text
Task: set up the AI-assisted development infrastructure for this repository.
Documentation-only task. Create only the files listed below.

## Context
- Take-home recruitment kata "Time Deposit Refactoring Kata". README.md is the
  source of requirements — read it fully; do NOT modify it.
- Read also: pom.xml, src/**, .github/** to understand the current setup.
- Stack: Kotlin 2.4 (managed by Spring Boot parent), Spring Boot 4.2,
  springdoc-openapi 3.2, Maven Wrapper 3.9.11 (`./mvnw`), Java 17
  (the hiring company requires Java >= 17).
- Current code: org.ikigaidigital.{TimeDeposit, TimeDepositCalculator}
  (original kata code), TimeDepositApplication (Spring Boot entry point),
  a context smoke test and one placeholder calculator test (asserts 1 == 1).
- CI: GitHub Actions runs `./mvnw -B -ntp verify` on every PR and on main;
  CodeQL, dependency review, Dependabot; PR template in .github/.
- Done so far (record as decisions in HANDOFF.md, one line + reason each):
  1. Kotlin chosen; other language variants removed to keep the repo focused.
  2. Kotlin project moved from kotlin/ to repo root (no package change).
  3. pom.xml upgraded and cleaned up (Kotlin, JUnit, AssertJ, Surefire;
     removed unused exec plugin and deprecated stdlib-jdk8).
  4. Spring Boot 4.2 skeleton with web + springdoc-openapi; groupId changed
     to org.ikigaidigital; application entry point in org.ikigaidigital.
  5. Transitive dependencies with known CVEs overridden in pom.xml.
  6. Maven Wrapper with pinned, checksum-verified Maven; enforcer rules for
     minimum Maven and Java versions.
  7. CI pipeline, CodeQL, dependency review, Dependabot, CODEOWNERS,
     PR template.
- Still to do (do NOT do now): implementation plan, characterization tests,
  interest calculation refactoring, database + Flyway + Testcontainers,
  the two REST endpoints with OpenAPI contract, submission docs.
- Reviewer guidance from the hiring company (quality bar):
  requirements → code analysis → identify issues → tests → coverage review →
  refactoring → architecture/dependency review → dead code removal →
  final review → full test run. Tests first, behaviour over mocks, small
  steps, no over-engineering, every line must be explainable by the human.
- Make the solution scalable —
  (a) new interest plans can be added without modifying existing code
  (Open/Closed), (b) "update all balances" works for a large number of
  deposits (batch processing, no loading the whole table into memory,
  no N+1 queries). Balance this against "don't over-engineer".

## Files to create

### 1. AGENTS.md (repo root) — rules for any AI coding agent. Sections:
- **Project context** — 5–8 lines; link README.md for requirements and
  HANDOFF.md / PLAN.md for current state.
- **Commands** — build & test: `./mvnw -B verify`; run app:
  `./mvnw spring-boot:run`; Swagger UI: /swagger-ui/index.html,
  API docs: /v3/api-docs.
- **Hard constraints** (from README):
  - no breaking changes to `TimeDeposit` (including its package) and no
    change to the `updateBalance` signature,
  - `updateBalance` behaviour must stay exactly the same,
  - exactly two business REST endpoints (Swagger/OpenAPI docs paths are
    tooling, not business endpoints),
  - invalid input / exception handling is not required,
  - never open PRs or push to the upstream ikigai-digital repository.
- **Scope**: work only in `src/`, `pom.xml` and the files explicitly named
  in the task. Never modify the original task text in README.md; only
  append to the dedicated sections at the end, when asked. Do not change
  `.github/`, `mvnw*`, `.mvn/` unless the task says so.
- **Architecture**: hexagonal (ports & adapters); the domain has no
  dependencies on Spring, persistence or web; dependencies point inward;
  one clear responsibility per class; no abstraction without a clear
  benefit. Concrete package layout will be defined in PLAN.md — follow it.
- **Workflow**:
  - before coding read AGENTS.md, HANDOFF.md and PLAN.md (if present),
  - one task = one branch, created by the human. Branch naming:
    `feat/<short-name>` for planned tasks, `fix/<short-name>` for bugs found
    in merged work, `hotfix/<short-name>` for urgent fixes unblocking `main`.
    Commit messages use Conventional Commits types (feat, fix, test,
    refactor, build, ci, docs, chore),
  - small steps; run relevant tests after every change and
    `./mvnw -B verify` at the end of each task (CI runs the same command),
  - if something is ambiguous, STOP and ask the human instead of assuming;
    agreed assumptions go to HANDOFF.md and, where relevant, to a short
    code comment (README asks to justify assumptions in code comments),
  - do not add dependencies without stating why; prefer versions managed
    by the Spring Boot parent.
- **Git rules**:
  - NEVER run `git commit`, `git push`, `git merge`, `git rebase`,
    `git reset`, `git checkout -- <file>`, `git switch`, or anything that
    changes history, branches or remote state. Read-only commands
    (`git status`, `git diff`, `git log`) are allowed.
  - At the end of each task, propose atomic commits (files + Conventional
    Commits message each) and a PR description following
    .github/pull_request_template.md. The human reviews, commits and
    opens the PR.
- **Testing rules**:
  - tests before refactoring; start with characterization tests pinning
    the current `updateBalance` behaviour,
  - test behaviour and outcomes (balances, DB state, HTTP responses),
    never interactions — no `verify()` / "was called" assertions,
  - avoid mocks; prefer: pure unit tests for domain → real domain +
    in-memory fake for application → Testcontainers for persistence →
    HTTP end-to-end tests for the API,
  - cover boundaries: day 30 vs 31 (all plans), premium 45 vs 46,
    student 365 vs 366, rounding to 2 decimal places, unknown plan type,
  - descriptive test names stating the business rule; every test must be
    able to fail on a real defect; no duplicates; coverage is a guide only.
- **Code style**: idiomatic Kotlin, official code style, no dead code,
  comments only for non-obvious decisions and assumptions.
- **Definition of done**: task requirements met, `./mvnw -B verify` green,
  no unused code, HANDOFF.md updated, commit + PR proposal ready.
- **Handoff protocol**: at the end of every task update HANDOFF.md;
  keep it concise.

### 2. HANDOFF.md (repo root) — concise working log read by the agent at the
start of each task and by reviewers. Structure:
- **Current state** — done / next task / blockers.
- **Decisions** — numbered list from Context, one line + reason each.
- **Assumptions** — numbered, each marked `(to confirm)`; start with
  candidates found while reading the code and README, e.g.: one
  `updateBalance` call = one month of interest; `days` is not incremented
  by the calculator; withdrawals do not affect interest; unknown plan type
  gets 0%; student gets no interest from day 366 (as in current code);
  premium interest starts on day 46 (as in current code); money is `Double`
  in `TimeDeposit` but Decimal in DB → convert at the adapter boundary;
  Swagger/OpenAPI paths are not counted as business endpoints.
  Add any further candidates you find, with the file/line that raised them.
- **Open questions** — anything you could not resolve.
- **Task log** — table: date | branch | PR | summary. Add rows for the
  already merged PRs #1 (feat/spring-boot-setup) and
  #2 (chore/ci-and-repo-safeguards), and one for this task.
Not a diary — no step-by-step narration; git history covers that.

### 3. docs/ai/AI_WORKFLOW.md — skeleton for README requirement
"AI-Assisted Development". Sections with short placeholders the human
will fill in:
- Tools and models (placeholders: IDE, agent, model),
- Setup and configuration (AGENTS.md, HANDOFF.md, prompts folder,
  tool-specific pointer file, CI as a safety net for AI-generated changes),
- Workflow (plan → human review → task branch → agent implements →
  human reviews diff → human commits → PR with CI → merge commit),
- How to reproduce the setup,
- AI contribution summary — table: task | AI-assisted part | human part |
  why. Pre-fill rows for tasks done so far with "(to fill in)".

### 4. docs/ai/prompts/README.md — one paragraph: every prompt given to the
agent is stored here verbatim as NN-short-name.md, in chronological order.
Save THIS prompt verbatim as docs/ai/prompts/04-ai-agent-setup.md.

### 5. Tool-specific pointer file — only if the agent/IDE you run in does not
read AGENTS.md natively. Create the minimal file it reads (e.g. CLAUDE.md
containing `@AGENTS.md`, or .github/copilot-instructions.md pointing to
AGENTS.md). Tell me which one and why.

## Rules for this task
- English, concise Markdown. Prefer short bullet points over prose.
- Do not touch src/, pom.xml, README.md, .gitignore, .github/ workflows,
  mvnw*, .mvn/.
- Do not create PLAN.md — that is the next task.
- Git: read-only commands only.
- Run `./mvnw -B verify` at the end to confirm nothing broke.

## When finished, report
- list of created files,
- assumption candidates and open questions you found,
- proposed atomic commits (files + Conventional Commits message each),
  e.g. `docs: add AGENTS.md with rules for AI agents`,
  `docs: add HANDOFF.md working log`,
  `docs: add AI workflow documentation and prompts log`,
- PR description following .github/pull_request_template.md.
```

</details>

The prompt file was edited once after it was used (commit `dcf77ac`). As given to the agent, the line now reading `- Make the solution scalable —` read `- Recruiter's main hint: make the solution scalable —`. Everything else is as given.

## 3. Key prompts

Four of the step prompts shaped the solution most. All prompts (01–09) are in [`docs/ai/prompts/`](docs/ai/prompts/README.md), with their follow-ups.

**03 — Implementation plan.** It made the agent analyse the legacy code and propose options before writing any code. It also split the work into two phases: decisions by the human, then `PLAN.md`. The architecture, the scalability approach and the characterization cases all come from this step.

<details>
<summary>Prompt 03 (<a href="docs/ai/prompts/03-implementation-plan.md">file</a>), verbatim</summary>

```text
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
```

</details>

**04 — Characterization tests.** It pinned the legacy behaviour to the exact `Double` before any refactoring. Its mandatory mutation check found the missing rounding case 18.

<details>
<summary>Prompt 04 (<a href="docs/ai/prompts/04-characterization-tests.md">file</a>), verbatim</summary>

```text
Task: implement step 4 of PLAN.md – characterization tests that pin the current behaviour of TimeDepositCalculator.updateBalance before any refactoring. Production code must not change in this step: git diff main -- src/main must be empty at the end. The only files you change are: the calculator test class, PLAN.md (only if a documented expected value turns out to be wrong), HANDOFF.md, and docs/ai/prompts/04-characterization-tests.md (this prompt, verbatim).

Read before you start
AGENTS.md, HANDOFF.md, and in PLAN.md: "Legacy behaviour" (the case table and additional cases), "Test strategy", "Delivery plan" (step 4), and the decision on the role of TimeDepositCalculator.
TimeDeposit, TimeDepositCalculator, and the existing placeholder test.
What to build
Replace the placeholder test with TimeDepositCalculatorTest in the root package org.ikigaidigital (same location as the current test). It is a pure unit test: the no-arg TimeDepositCalculator() constructor, no Spring context, no mocks.
Cover every case in the PLAN.md table (#1–#17) with parameterised tests grouped by rule, not one giant table and not 17 copy-pasted methods. Suggested grouping (adjust if a clearer one emerges):
no interest in the first 30 days (all plans, day 30),
basic from day 31,
student from day 31 up to and including day 365, none from day 366,
premium none on days 31 and 45, interest from day 46,
unknown plan and case-sensitive plan type get 0%,
legacy Double rounding and the unrounded balance (#13–#16),
the original placeholder case (#17).
Add the additional cases from PLAN.md as separate, plainly named tests:
a list with several plans is updated element by element in one call,
calling the method twice applies interest twice (1000.83, then 1001.6600000000001),
days is unchanged after the call.
Readability – the tests are documentation of the legacy rules and I will walk through them in the live coding session:
Use JUnit 5 @ParameterizedTest with @CsvSource (text block) so each group reads like a table; give each invocation a display name with plan, day and the rule it pins.
Use what spring-boot-starter-test already provides (JUnit 5, AssertJ). Do not add dependencies.
Test names describe behaviour ("student earns no interest from day 366"), not implementation.
A tiny private helper (e.g. build a one-element list, call updateBalance, return the balance) is fine; no test base classes or builders.
Assertion rules
Assert exact Double values with assertEquals/isEqualTo, no delta/offset. The point of these tests is to pin the legacy arithmetic to the last bit (e.g. 10.139999999999999). Add a one-line comment explaining why there is no tolerance.
Characterization means the current code is the truth. If a case from PLAN.md fails: do not change production code and do not silently change the expected value. Recompute the case by hand (Double expression → BigDecimal(double).setScale(2, HALF_UP) → add to balance), and if the table was wrong, fix the value in both the test and PLAN.md, then report each discrepancy to me with the explanation.
Pin observable behaviour only: resulting balance, unchanged days, unchanged id and planType. No assertions on internals.
Sanity check that the tests actually pin the rules

Before finishing, prove the boundary tests can fail: temporarily change one boundary in the legacy code (e.g. days > 30 → days >= 30, then the student upper bound), run the tests, confirm the expected tests fail, then restore the original line by hand. Do not use git checkout/restore (forbidden by AGENTS.md). Confirm git diff main -- src/main is empty afterwards and report which tests failed for each mutation.

Finishing the task

Follow the end-of-task checklist in AGENTS.md:

Run ./mvnw -B verify – green.
Branch coverage of updateBalance should be 100% (IDE runner, guide only – no coverage plugin in the build). If you cannot measure it, list which test covers each branch of each plan's condition instead.
HANDOFF.md: update current state and next step (feat/interest-strategies), mark the assumptions now confirmed by tests (interest formula, day boundaries 31/46/366, unknown plan 0%, case-sensitive plan types, legacy rounding, non-idempotent repeated calls) as "confirmed by TimeDepositCalculatorTest", add a task log row.
Save this prompt verbatim in docs/ai/prompts/04-characterization-tests.md (same format as 03), with a "Follow-ups" section for significant corrections made during the conversation.
Run the change-reviewer subagent; report its findings, what you fixed and what you deliberately left.
Propose atomic commits (Conventional Commits), e.g.:
test: pin legacy updateBalance behaviour with characterization tests
docs: record confirmed assumptions in handoff
docs(ai): add characterization tests prompt
plus a PR description following .github/pull_request_template.md. Do not commit or push.
```

</details>

**05 — Interest strategies.** This is the behaviour-preserving refactor. Its "floating-point trap" section told the agent to move each expression verbatim, because a reordered expression changes the cents.

<details>
<summary>Prompt 05 (<a href="docs/ai/prompts/05-interest-strategies.md">file</a>), verbatim</summary>

```text
Task: implement step 5 of PLAN.md – refactor TimeDepositCalculator so that each plan's interest rule lives in its own InterestPolicy, and a new plan can be added without changing existing code. This is a behaviour-preserving refactor: the characterization tests from step 4 are the safety net and must pass without any change to their existing cases.

This step is pure domain work. No Spring annotations, no config package, no InterestPolicyConfiguration – per the delivery plan the Spring wiring arrives with step 6.

Files you may change: TimeDepositCalculator.kt, new files in org.ikigaidigital.domain.interest, TimeDepositCalculatorTest.kt (append new tests only), HANDOFF.md, docs/ai/prompts/05-interest-strategies.md (this prompt, verbatim). TimeDeposit.kt must have an empty diff.

Read before you start
AGENTS.md, HANDOFF.md, and in PLAN.md: the step 5 section (interface, package layout, registration, shared 30-day rule, unknown plan, rounding, policy expressions, extensibility), the related decisions, and the test strategy.
TimeDepositCalculator, TimeDeposit, TimeDepositCalculatorTest.
Run ./mvnw -B verify first and confirm the characterization tests are green on this branch before touching anything.
Design (as agreed in PLAN.md)
InterestPolicy with val planType: String and fun monthlyInterest(deposit: TimeDeposit): Double – returns the raw, unrounded interest.
BasicInterestPolicy, StudentInterestPolicy, PremiumInterestPolicy in org.ikigaidigital.domain.interest.
NoInterestPeriod – the shared "no interest for the first 30 days" rule. It is a small helper (e.g. an object with one function), not an InterestPolicy implementation – otherwise the filtered component scan in step 6 would register it as a policy.
TimeDepositCalculator(policies: List<InterestPolicy> = legacyPolicies()):
builds a planType → policy map; duplicate plan types are rejected with require and a clear message (not associateBy, which silently drops duplicates),
unknown plan type → 0.0 interest; matching stays exact and case-sensitive,
rounding stays in the calculator, shared by all plans: BigDecimal(x).setScale(2, RoundingMode.HALF_UP).toDouble() – the BigDecimal(Double) constructor, not BigDecimal.valueOf,
updateBalance keeps its exact signature and still mutates balance in place; days is never touched,
the public no-arg constructor must keep working (Kotlin emits it because the only parameter has a default) – no @JvmOverloads.
legacyPolicies() returns the three existing policies; the root → domain.interest dependency it introduces is the accepted cycle documented in PLAN.md.
Decision on the open premium observation

PLAN.md leaves open how NoInterestPeriod applies to premium, whose own threshold days > 45 already excludes days 1–45. Decision: all three existing policies call NoInterestPeriod, and premium additionally keeps its own days > 45 condition. Reason: the README states the 30-day rule for all existing plans, so each policy states it explicitly instead of relying on premium's threshold happening to cover it. Add a one-line comment in PremiumInterestPolicy saying the 30-day rule is redundant for premium today and kept deliberately. Record this as a decision in HANDOFF.md and update the observation in PLAN.md.

Floating-point trap – read carefully

The legacy results depend on the exact order of Double operations. Move each expression verbatim: balance * 0.01 / 12, balance * 0.03 / 12, balance * 0.05 / 12. Do not precompute a monthly rate (0.01 / 12), do not reorder to balance / 12 * 0.01, do not switch to BigDecimal arithmetic. Named constants are fine only if the evaluation order stays identical (e.g. balance * ANNUAL_RATE / MONTHS_PER_YEAR). Cases #13–#16 in the characterization tests will catch a mistake here – if one fails, fix the expression, never the test.

How to work

Small, reversible steps, running TimeDepositCalculatorTest after each:

Introduce InterestPolicy, NoInterestPeriod and the calculator constructor with the map, still delegating nothing.
Move one plan at a time into its policy and route the calculator to it; run the tests after each plan.
Remove the old branching from the calculator once all three are moved – no dead code, no commented-out code.

Put the assumptions as short code comments where they live (per README): 30-day rule (day 31 is the first earning day) in NoInterestPeriod, student year = 365 days in StudentInterestPolicy, unknown plan = 0% in the calculator. One line each, no essays.

New tests (append to TimeDepositCalculatorTest, pure unit, no Spring)

Test doubles are anonymous object : InterestPolicy expressions inside the test method – no named test classes (see PLAN.md on the component scan).

A custom policy passed to the constructor is applied to its plan type (e.g. a corporate plan earning a fixed amount).
The calculator rounds the custom policy's raw interest with the legacy rounding (e.g. raw 0.005 → 0.01 added to the balance) – this pins that rounding is central, not per policy.
A plan type with no registered policy still earns 0% when a custom list is passed.
Duplicate plan types in the list are rejected (assert the exception type and that the message names the duplicated plan type).

Do not add separate per-policy test classes for basic/student/premium – their boundaries are already pinned through the calculator by the characterization tests; duplicating them adds nothing.

Definition of done
Existing characterization test methods and their cases are unchanged (git diff main -- src/test shows only added tests) and green.
git diff main -- src/main/kotlin/org/ikigaidigital/TimeDeposit.kt is empty; updateBalance signature unchanged.
domain.interest has no Spring, JDBC or web imports.
Adding a new plan requires only a new policy file (plus its test) – confirm by reading the extensibility section of PLAN.md against the final code and adjust PLAN.md if anything differs.
Finishing the task

Follow the end-of-task checklist in AGENTS.md:

./mvnw -B verify – green.
HANDOFF.md: current state, next step (feat/persistence), the premium/NoInterestPeriod decision, any new assumptions, task log row. If the step 4 results (confirmed assumptions, discrepancies, mutation check) are missing from HANDOFF.md, tell me before you start rather than reconstructing them.
Save this prompt verbatim in docs/ai/prompts/05-interest-strategies.md (same format as 03 and 04), with a "Follow-ups" section.
Run the change-reviewer subagent; report its findings, what you fixed and what you deliberately left.
Propose atomic commits (Conventional Commits), following PLAN.md:
refactor: extract interest policy per plan type
test: cover registering a custom interest policy
docs: record interest policy decisions in plan and handoff
docs(ai): add interest strategies prompt
plus a PR description following .github/pull_request_template.md. Do not commit or push.
```

</details>

**06 — Persistence.** It turned the plan into the scalable update-all (keyset batches, a transaction per batch, no N+1). It also set the test rules for the in-memory fake, so a service that forgets to save cannot pass.

<details>
<summary>Prompt 06 (<a href="docs/ai/prompts/06-persistence.md">file</a>), verbatim</summary>

```text
Task: implement step 6 of PLAN.md – PostgreSQL persistence with Flyway, the JDBC adapter behind TimeDepositRepository, the read model for "list all", UpdateAllBalancesService with keyset batches, and the Spring wiring of the interest policies. No HTTP endpoints in this step – the controller, ListTimeDepositsService and the OpenAPI contract belong to step 7.

Scope (from PLAN.md): dependencies, compose.yaml, V1 migration and seed, TimeDepositRepository, Withdrawal, TimeDepositWithWithdrawals, JdbcTimeDepositRepository, UpdateAllBalancesService, InterestPolicyConfiguration, plus their tests. TimeDeposit.kt must keep an empty diff, TimeDepositCalculatorTest must stay unchanged and green.

Read before you start
AGENTS.md, HANDOFF.md, and in PLAN.md: Persistence, Scalability, Application layer, Domain model for the list response, Config, Testcontainers setup, Conversion and rounding, Dependencies, Running locally, step 6 delivery entry, decisions 4, 6–11, 13, 14.
The current code after step 5 (TimeDepositCalculator, domain.interest) and the existing Spring context smoke test.
Run ./mvnw -B verify first and confirm it is green. Confirm Docker is available (docker info); if it is not, stop and tell me – do not skip or disable Testcontainers tests.
Gaps in PLAN.md – resolved here
Repository port (org.ikigaidigital.application):
fun findBatchAfter(lastId: Int, limit: Int): List<TimeDeposit> – WHERE id > ? ORDER BY id LIMIT ?
fun updateBalances(deposits: List<TimeDeposit>) – writes balance only; days, plan_type and withdrawals are never written.
fun findAllWithWithdrawals(): List<TimeDepositWithWithdrawals> – ordered by deposit id.
Read model (org.ikigaidigital.domain): TimeDepositWithWithdrawals(id: Int, planType: String, balance: BigDecimal, days: Int, withdrawals: List<Withdrawal>) and Withdrawal(id: Int, amount: BigDecimal, date: LocalDate). Money in the read model is BigDecimal read straight from NUMERIC, so the GET response will never show Double noise. Double exists only on the legacy TimeDeposit used for the calculation; conversion stays in the adapter (decision 13).
Identity columns: INTEGER GENERATED BY DEFAULT AS IDENTITY (not ALWAYS), so the seed can insert explicit ids and then move the sequences with setval. All columns NOT NULL; withdrawals.time_deposit_id is a FK to time_deposits(id), plus idx_withdrawals_time_deposit_id. No CHECK on plan_type.
Batch size: property time-deposit.balance-update.batch-size, default 500 in application.yaml, injected into the service constructor. Keep it simple – no @Validated properties class unless you have a concrete reason.
Spring annotations: domain and domain.interest stay annotation-free. @Service on application services and @Repository on the JDBC adapter are fine.
Implementation notes
Dependencies: as listed in PLAN.md, versions from the Spring Boot parent, no explicit versions. Spring Boot 4 split auto-configuration into modules and Testcontainers 2.x renamed its artifacts and packages – verify the exact artifact names against the managed BOM (e.g. ./mvnw help:effective-pom or dependency:tree) instead of guessing, and state why each dependency is added.
compose.yaml: PostgreSQL with a pinned image tag; use the same tag for the Testcontainers container.
Flyway: db/migration/V1__create_time_deposit_tables.sql; seed in db/seed/R__seed_sample_data.sql exactly as in the PLAN.md table (8 deposits, 3 withdrawals), ON CONFLICT (id) DO NOTHING, setval at the end. Main config: spring.flyway.locations=classpath:db/migration,classpath:db/seed. A short SQL comment per seed row with the boundary it demonstrates.
Conversion: reading NUMERIC → getBigDecimal(...).toDouble() for TimeDeposit; writing BigDecimal.valueOf(balance).setScale(2, RoundingMode.HALF_UP). Put a one-line comment on why the write side uses valueOf while the domain uses BigDecimal(double).
Update all (UpdateAllBalancesService): implement the PLAN.md algorithm – lastId = Int.MIN_VALUE, one transaction per batch via TransactionOperations (findBatchAfter → calculator.updateBalance → updateBalances with JdbcTemplate.batchUpdate), loop while the batch is full. Never load the whole table. Document the known limitations (partial failure leaves earlier batches updated; one trigger at a time assumed) as a short comment on the class – no advisory locks or "last interest month" column in this step.
List all (JdbcTimeDepositRepository.findAllWithWithdrawals): exactly two queries (deposits ordered by id, withdrawals ordered by time_deposit_id, id), grouped in memory with groupBy; deposits without withdrawals get emptyList(). No query inside a loop.
InterestPolicyConfiguration (org.ikigaidigital.config): filtered @ComponentScan (basePackageClasses = [InterestPolicy::class], useDefaultFilters = false, ASSIGNABLE_TYPE include filter for InterestPolicy) and @Bean fun timeDepositCalculator(policies: List<InterestPolicy>). Make sure NoInterestPeriod is not picked up and nothing is registered twice.
Tests

Follow the test strategy in AGENTS.md/PLAN.md: assert outcomes (balances, DB state), no mocks, no verify().

UpdateAllBalancesServiceTest – application test with the real TimeDepositCalculator, an in-memory fake repository (in src/test) and TransactionOperations.withoutTransaction():
4 deposits with batch size 2 and 5, 0 deposits, and an exact multiple of the batch size,
assert final balances: every deposit has exactly one month of interest (a deposit processed twice or skipped shows up in the balance – no write counters needed),
fake trap: updateBalance mutates objects in place, so the fake must return copies from findBatchAfter and persist only via updateBalances. Otherwise a service that forgets to save would still pass. Add one test that would catch exactly that.
The fake implements keyset semantics faithfully (sorted by id, id > lastId, take(limit)), with ids that are not contiguous (e.g. 3, 7, 8, 20).
JdbcTimeDepositRepositoryTest – Testcontainers (shared container, @ServiceConnection, TestcontainersConfiguration in src/test), seed location disabled, TRUNCATE withdrawals, time_deposits RESTART IDENTITY before each test, each test inserts its own rows:
findBatchAfter respects order, lastId and limit,
updateBalances writes 2 dp (10.139999999999999 → 10.14) and leaves days, plan_type and withdrawals untouched,
findAllWithWithdrawals groups withdrawals per deposit in id order, [] when none.
Seed + update integration test (one test, Spring context with Testcontainers and the seed location enabled): the seed loads 8 deposits and 3 withdrawals; after running UpdateAllBalancesService with batch size 3 the balances match the "after one POST" column of the PLAN.md seed table. This also proves the policy wiring works in the real context.
Existing context smoke test: it now needs a database – import the Testcontainers configuration rather than excluding auto-configuration.
Definition of done
All tests green with ./mvnw -B verify, including in CI (GitHub runners have Docker).
./mvnw spring-boot:run starts PostgreSQL via compose.yaml, applies V1 and the seed, and the app starts. Check it and report what you saw.
TimeDeposit.kt diff empty, TimeDepositCalculatorTest unchanged, domain packages free of Spring/JDBC imports.
No unused code, no commented-out code, no placeholder classes for step 7.
Finishing the task

Follow the end-of-task checklist in AGENTS.md:

HANDOFF.md: current state, next step (feat/time-deposit-api), the decisions resolved above (port signatures, read model types, BY DEFAULT identity, batch size property), any new assumptions or open questions, how to run locally, task log row.
Update PLAN.md where the implementation now fills a gap or differs (signatures, read model types, artifact names).
Save this prompt verbatim in docs/ai/prompts/06-persistence.md (same format as previous prompts), with a "Follow-ups" section.
Run the change-reviewer subagent; report its findings, what you fixed and what you deliberately left.
Propose atomic commits (Conventional Commits), each with its own tests, following PLAN.md:
build: add jdbc, flyway, postgresql and testcontainers dependencies
feat: add time deposit schema and sample data
feat: add jdbc time deposit repository
feat: wire interest policies into spring context
feat: update all balances in keyset batches
docs: record persistence decisions in plan and handoff
docs(ai): add persistence prompt
plus a PR description following .github/pull_request_template.md. Do not commit or push.
```

</details>

## 4. Agent corrections

These are genuine agent mistakes, as recorded in the prompts' follow-ups. Mistakes in the prompts themselves are listed only in the [appendix](#appendix-every-recorded-correction). Until step 9, `AGENTS.md` and the change-reviewer were unchanged since PR #3. The rules that now stop each mistake from recurring were added in step 9, after reviewing these corrections.

### 4.1 Incomplete characterization plan (steps 3–4)
- **What went wrong:** the agent computed 17 characterization cases for `PLAN.md`. None of them landed on an exact binary tie, so a `HALF_UP` → `HALF_EVEN` mutant passed all 17. The tests would not have noticed a change of rounding mode.
- **How it was caught:** by the agent's own mutation check in step 4. The prompt required it; no standing rule did.
- **What changed:** case 18 was added (basic 150.00: interest exactly 0.125 → 150.13). Added in step 9 after reviewing the corrections: `AGENTS.md` → Testing rules now require proving every new test against a hand-made mutant and reporting it, and the change-reviewer checks that the report is there.

### 4.2 Money column too wide for the legacy `Double` (step 6)
- **What went wrong:** the agent's plan chose `NUMERIC(19,2)`. Prompt 03 had only asked "NUMERIC(19,2)?". Balances above about 9e13 would lose cents on the round trip through `TimeDeposit.balance: Double`.
- **How it was caught:** by the human's `/code-review`. The change-reviewer had not flagged it.
- **What changed:** the columns became `NUMERIC(15,2)`, so an overflow fails the write instead of silently losing cents ([A14](ASSUMPTIONS.md#a14--money-is-stored-with-exactly-two-decimals)). Added in step 9 after reviewing the corrections: an `AGENTS.md` rule and a change-reviewer check that every money round trip `Double` ↔ DB keeps its cents.

### 4.3 Lost update on overlapping POSTs (step 7)
- **What went wrong:** the agent shipped a public, non-idempotent POST whose batch read did not lock its rows. Two overlapping runs (e.g. a double click in Swagger UI) could read the same old balance, and one month of interest would be lost. Prompt 06 had told the agent to assume one trigger at a time. The agent's mistake was not re-examining that assumption when step 7 made update-all a public endpoint.
- **How it was caught:** by the human's `/code-review`. The change-reviewer had passed the change.
- **What changed:** `findBatchAfter` reads with `FOR UPDATE`, and a repository test fails without it. The first version of that test expected the wrong exception type; running the test caught it. Added in step 9 after reviewing the corrections: an `AGENTS.md` rule and a change-reviewer check that every non-idempotent write path is examined for overlapping calls.

### 4.4 Docs that did not match the code (steps 5, 7 and 8)
- **What went wrong:** the docs contained several claims that were not true:
  - HANDOFF pointed at calculator line numbers that the refactor had removed (step 5).
  - HANDOFF proposed `REPEATABLE_READ` on GET, which would not have helped (step 7).
  - Decision 27 was inserted mid-list, so Markdown renumbered it and every reference pointed at the wrong item (step 7).
  - `PLAN.md` §4 said adding a plan changes no existing file, but `InterestPolicyConfigurationTest` must be extended too (step 8).
- **How it was caught:** the change-reviewer caught the step 7 cases; the agent caught the others while re-reading docs against code.
- **What changed:** each claim was fixed, and the `PLAN.md` §4 one was fixed in step 9. Added in step 9 after reviewing the corrections: an `AGENTS.md` rule and a change-reviewer check to verify every docs claim against the code and every relative link and anchor with a script. Step 9 ran that check.

## 5. How we proved `updateBalance` behaves the same

1. **Characterization tests came first, against the untouched legacy code.** `TimeDepositCalculatorTest` was merged in PR #5 (merge `727db79`) before the refactor in PR #6 (merge `f4e404b`). At `727db79` the calculator is byte-identical to upstream's original.
2. **Literal expected values, exact equality.** Every expected balance is a literal: `1000.83`, `18.01`, `10.139999999999999`, `1001.6600000000001`. Assertions use `isEqualTo` on the `Double`, with no tolerance, and no test re-implements the formula. Running `grep -rnE '0\.01|0\.03|0\.05|/ ?12|setScale' src/test` finds only the literal `isEqualTo(100.01)`. The 18 cases cover days 30/31, 45/46 and 365/366, an unknown plan, a differently cased plan, rounding (including the 0.125 tie) and a large balance. Further tests cover a mixed list and two calls in a row.
3. **The tests can fail.** Hand-made mutants were applied to a copy of the current code and `TimeDepositCalculatorTest` was run against each (re-run in step 9):

   | Mutant | Failing tests |
   |---|---|
   | `HALF_UP` → `HALF_EVEN` in the calculator | the 0.125 tie (case 18) |
   | `days > 30` → `days >= 30` | basic and student on day 30 |
   | premium `days > 45` → `days >= 45` | premium on day 45 |
   | student `days < 366` → `days <= 366` | student on day 366; the mixed-list test |
   | `balance * 0.01 / 12` → `balance * (0.01 / 12)` | basic 18.00 → 18.01 (case 13); the mixed-list test |

4. **The refactor added tests and deleted none.** The PR #6 diff of `TimeDepositCalculatorTest.kt` is 40 lines added, 0 removed: three extensibility tests. The file has not changed since.
5. **`TimeDeposit` is identical to upstream.** Its diff against the upstream file is empty.
6. **The same values are pinned end to end.** `TimeDepositApiTest` and `SampleDataBalanceUpdateTest` check the seed rows through HTTP and the real database after one POST: 1000.83, 1004.17, 1002.50, and 18.01 for the rounding case.

Test classes that assert literal results: `TimeDepositCalculatorTest` (calculator), `UpdateAllBalancesServiceTest` (service), `SampleDataBalanceUpdateTest` (seed plus update), `TimeDepositApiTest` (HTTP).

Reproduce (bash, from the repository root, Docker not needed):

```bash
git remote add upstream https://github.com/ikigai-digital/time-deposit-take-home-kata.git   # once
git fetch upstream
T=src/test/kotlin/org/ikigaidigital/TimeDepositCalculatorTest.kt

# 1. The calculator at the pre-refactor commit is upstream's original (prints nothing)
git diff upstream/main:kotlin/src/main/kotlin/org/ikigaidigital/TimeDepositCalculator.kt \
         727db79:src/main/kotlin/org/ikigaidigital/TimeDepositCalculator.kt

# 2. The characterization tests pass on it: "Tests run: 20, Failures: 0" (18 cases + 2 tests)
mkdir -p /tmp/pre-refactor && git archive 727db79 | tar -x -C /tmp/pre-refactor
(cd /tmp/pre-refactor && ./mvnw -B test -Dtest=TimeDepositCalculatorTest)

# 3. The refactor only added test lines ("40  0"); nothing changed since (prints nothing)
git diff --numstat 727db79 f4e404b -- $T
git diff --numstat f4e404b HEAD -- $T

# 4. TimeDeposit is unchanged from upstream (prints nothing)
git diff upstream/main:kotlin/src/main/kotlin/org/ikigaidigital/TimeDeposit.kt \
         HEAD:src/main/kotlin/org/ikigaidigital/TimeDeposit.kt

# 5. The same tests on today's code: "Tests run: 23, Failures: 0"
./mvnw -B test -Dtest=TimeDepositCalculatorTest
```

## 6. AI contribution summary

| Task | AI-assisted part | Human part | Why |
|---|---|---|---|
| Repo clean-up (before PR #1) | Claude in claude.ai suggested the commands. | Removed the other language variants, moved `kotlin/` to the root, fixed `.gitignore`, removed the `.iml` file. | Small, one-off changes, easiest to do by hand. |
| 1. Spring Boot setup (PR #1) | Claude Code did the `pom.xml` upgrade, the Spring Boot skeleton, springdoc, the CVE overrides and the smoke test, from prompts drafted in claude.ai. Those prompts are not saved in the repo. | Drafted and edited the prompts, reviewed the diffs, committed, opened and merged the PR. | A standard skeleton is low-risk boilerplate. |
| CI and repo safeguards (PR #2) | Claude Code added the Maven Wrapper, enforcer, CI, CodeQL, dependency review, Dependabot, CODEOWNERS and the PR template, from prompts drafted in claude.ai (not saved in the repo). | Drafted and edited the prompts, reviewed the diffs, committed, opened and merged the PR. | A safety net had to exist before AI wrote production code. |
| 2. AI agent setup (PR #3) | The agent wrote `AGENTS.md`, `HANDOFF.md`, `CLAUDE.md`, the AI docs and the change-reviewer subagent from prompts 01–02. | Set the rules and corrected the prompt numbering. | Rules and a reviewer make later agent output predictable and checkable. |
| 3. Implementation plan (PR #4) | The agent analysed the legacy code, computed the characterization cases and wrote `PLAN.md` with recommendations. | Answered the open questions and approved the plan. | Design decisions belong to the human; AI is fast at analysis and options. |
| 4. Characterization tests (PR #5) | The agent wrote the tests and ran mutation checks, which exposed a missing rounding case (case 18). | Approved case 18 and the `/code-review` fixes. | Pinning legacy behaviour exhaustively is repetitive work AI does well, and mutants check it. |
| 5. Interest strategies (PR #6) | The agent refactored the calculator into one policy per plan, keeping the characterization tests green after each step. | Reviewed the design and removed all explanatory comments after the PR was opened. | A behaviour-preserving refactor is safe to delegate when tests guard it. |
| 6. Persistence (PR #7) | The agent added Flyway, the JDBC adapter, keyset batching, the policy wiring and the Testcontainers tests. | Chose the review fixes (`NUMERIC(15,2)`, test isolation) and kept the seed on by default. | Boilerplate-heavy integration code, with tests on a real database. |
| 7. Time deposit API (PR #8) | The agent built the endpoints, DTOs, OpenAPI docs, E2E and contract tests, and ran the manual walkthrough. | Chose the `FOR UPDATE` fix from `/code-review`, merged two commits, checked Swagger. | Thin adapter code with contract tests; the concurrency decision needed a human. |
| 8. Submission docs (PR #9) | The agent wrote the README Solution section and the AI docs, and verified every documented command on a fresh database. | Supplied the facts about the AI setup and the human decisions; reviewed the wording. | Docs must match the code, and the agent can check them against it. |
| 9. Final review (`fix/final-review`) | The agent wrote `ASSUMPTIONS.md` and this file, removed the comments from the Kotlin production code (human decision; restored on `fix/final-review-part2`, decision 34) and added the recurrence rules, re-ran the proofs and mutants, and did a full review, which added a test pinning one transaction per update batch. | Merged the updated upstream README, decided how `days` is handled, the comment rule (finally: comments only for non-obvious decisions; assumptions are commented with their `ASSUMPTIONS.md` ID) and that the applied `V1` migration keeps its two, chose the key prompts, supplied the setup facts. | The submission checklist changed on the last day; the agent can check every claim against the code quickly. |

## 7. How to reproduce the setup

1. Install Claude Code (https://claude.com/claude-code), plus Java 17+ and Docker.
2. Fork and clone the repository, and start `claude` in the repository root. Claude Code loads `CLAUDE.md`, which imports `AGENTS.md`. No other configuration is needed.
3. For each step, create the branch named in the prompt, then give the agent the prompt from [`docs/ai/prompts/`](docs/ai/prompts/README.md), in order. The text above "Follow-ups" is the prompt; the "Follow-ups" section records later messages and outcomes. To replay a step on its original code, check out `main` as it was before that step's PR was merged.
4. At the end of each task, ask: "use the change-reviewer subagent to review the pending change". Claude Code loads `.claude/agents/` at startup, so a newly added agent needs a new session.
5. Review the diff, then commit and open the PR yourself.

## 8. Cost and model recommendation

- **Cost:** a Claude Pro subscription (flat monthly fee). No separate API spend. Token usage was not tracked.
- **Recommendation:** use an Opus-class model for planning, refactoring and review. These tasks have to keep the whole repository, the kata constraints and the legacy `Double` rounding in view at once. A faster model is enough for mechanical edits and docs. The reviewer subagent should stay on the strongest available model.

## Appendix: every recorded correction

All cases recorded in the repo (prompt "Follow-ups", `HANDOFF.md`), with how each was caught. Cases marked *prompt* were mistakes in the prompt, not the agent's.

- **Step 2 — prompt numbering (prompt).** The prompt asked to renumber 01 and save the reviewer prompt as `05`. The human corrected this in the step 2 follow-up.
- **Steps 3–4 — incomplete test plan.** A `HALF_UP` → `HALF_EVEN` mutant survived the 17 planned cases. Caught by the agent's mutation check; case 18 added (4.1).
- **Step 4 — test design.** There was a duplicate "unchanged fields" test, and a list test with equal balances that could hide interest leaking between elements. Caught by `/code-review`.
- **Step 5 — inaccurate names and references.** A test name claimed "half-up" for a case that is not a tie, and HANDOFF pointed to line numbers the refactor had removed. Caught by the change-reviewer and by the agent (4.4).
- **Step 6 — deprecated API (prompt).** The prompt asked for `JdbcTemplate.batchUpdate(...)`, which is deprecated in Spring Framework 7.1. Caught by a compiler warning during the local run; replaced with `JdbcClient.batch()`.
- **Step 6 — money precision.** `NUMERIC(19,2)` could hold balances that lose cents on the round trip through `Double`. Caught by `/code-review` (4.2).
- **Step 6 — test isolation.** The seed test left updated balances in a shared Spring context, and there was no real-DB test for an empty batch write. Caught by the change-reviewer and `/code-review`.
- **Step 7 — Swagger output.** GET was documented as `*/*`, and the example `100.00` rendered as `100.0`. Caught by the agent's manual run.
- **Step 7 — wrong reasoning.** HANDOFF proposed `REPEATABLE_READ` on GET, which would not have helped. Caught by the change-reviewer (4.4).
- **Step 7 — lost update.** Two overlapping POSTs could read the same balance and lose a month. Caught by `/code-review`; fixed with `FOR UPDATE` and a lock test (4.3).
- **Step 7 — broken references.** Decision 27 was inserted mid-list, so Markdown renumbered it. Caught by the second change-reviewer pass (4.4).
- **Step 8 — plan claim against the code.** `PLAN.md` §4 said adding a plan changes no existing file. Caught while checking the README against the code; `PLAN.md` was fixed in step 9 (4.4).
