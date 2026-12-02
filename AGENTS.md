# AGENTS.md

Rules for any AI coding agent working in this repository.

## Project context

- Take-home recruitment kata: "XA Bank Time Deposit" refactoring.
- Requirements: [README.md](README.md) — the single source of truth; read it fully.
- Current state, decisions: [HANDOFF.md](HANDOFF.md). Assumptions: [ASSUMPTIONS.md](ASSUMPTIONS.md). Implementation plan: [PLAN.md](PLAN.md). AI setup: [AI_USAGE.md](AI_USAGE.md).
- Stack: Kotlin (managed by the Spring Boot parent), Spring Boot 4.2, springdoc-openapi, Maven Wrapper, Java 17+.
- Legacy code to preserve: `org.ikigaidigital.TimeDeposit` and `org.ikigaidigital.TimeDepositCalculator`.
- Goal: two REST endpoints over a database, extensible interest calculation, no behaviour change.

## Commands

| Purpose | Command / URL |
|---|---|
| Build & test (same as CI) | `./mvnw -B verify` |
| Run the app | `./mvnw spring-boot:run` |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| OpenAPI docs | http://localhost:8080/v3/api-docs |

## Hard constraints (from README)

- No breaking changes to `TimeDeposit` — including its package, constructor, properties and data-class semantics.
- No change to the `TimeDepositCalculator.updateBalance` signature.
- `updateBalance` behaviour must stay exactly the same (results identical to the cent, including rounding).
- Exactly **two** business REST endpoints: update all balances, list all deposits.
  Swagger/OpenAPI paths are tooling, not business endpoints.
- Invalid input / exception handling is not required — do not build it.
- Never open PRs or push to the upstream `ikigai-digital` repository.

## Scope

- Work only in `src/`, `pom.xml` and files explicitly named in the task.
- Never modify the original task text in `README.md`; only append to the dedicated sections at its end, and only when asked.
- Do not change `.github/`, `mvnw*`, `.mvn/` unless the task says so.

## Architecture

- Hexagonal (ports & adapters).
- Domain has no dependencies on Spring, persistence or web.
- Dependencies point inward (adapters → application → domain).
- One clear responsibility per class.
- No abstraction without a clear benefit (no interface with a single implementation "just in case").
- Concrete package layout is defined in `PLAN.md` — follow it.
- Scalability, balanced against "don't over-engineer":
  - new interest plans can be added without modifying existing code (Open/Closed),
  - "update all balances" scales to many deposits: batch processing, no loading the whole table into memory, no N+1 queries.
- For every non-idempotent write path, check what two overlapping calls do (lost update) and pin the answer in a test.
- For every money round trip `Double` ↔ DB, check that the column precision keeps every cent.

## Workflow

- Before coding read `AGENTS.md`, `HANDOFF.md`, `PLAN.md` and `ASSUMPTIONS.md`.
- One task = one branch, created by the human:
  - `feat/<short-name>` — planned tasks,
  - `fix/<short-name>` — bugs found in merged work,
  - `hotfix/<short-name>` — urgent fixes unblocking `main`.
- Commit messages: Conventional Commits (`feat`, `fix`, `test`, `refactor`, `build`, `ci`, `docs`, `chore`).
- Small steps; run relevant tests after every change and `./mvnw -B verify` at the end of each task (CI runs the same command).
- If something is ambiguous, **STOP and ask** the human instead of assuming.
  Agreed assumptions go to `ASSUMPTIONS.md` (stable ID, Unclear / Assumed / Why, Pinned by). No comments in production code (`src/main`), human decision (HANDOFF decision 32), except the two column comments in the already applied `V1` migration (decision 33): `ASSUMPTIONS.md` is where assumptions are justified.
- Do not add dependencies without stating why; prefer versions managed by the Spring Boot parent.
- Treat compiler and deprecation warnings in the `./mvnw -B verify` output as findings. If a prompt asks for a deprecated API, stop and report it instead of following the prompt.
- Before reporting, verify every claim you wrote in the docs against the code, and every relative link and anchor with a script.
- At the end of each task run the `change-reviewer` subagent ([.claude/agents/change-reviewer.md](.claude/agents/change-reviewer.md)), fix all blockers, and include its findings — and what you fixed or deliberately left — in the final report.

## Git rules

- **NEVER** run `git commit`, `git push`, `git merge`, `git rebase`, `git reset`, `git checkout -- <file>`, `git switch`, or anything that changes history, branches or remote state.
- Allowed: read-only commands (`git status`, `git diff`, `git diff --staged`, `git log`, `git show`, `git ls-files`).
- At the end of each task propose:
  - atomic commits — files + Conventional Commits message for each,
  - a PR description following [.github/pull_request_template.md](.github/pull_request_template.md).
- The human reviews, commits and opens the PR.

## Testing rules

- Tests before refactoring. Start with characterization tests pinning the current `updateBalance` behaviour.
- Test behaviour and outcomes (balances, DB state, HTTP responses), never interactions — no `verify()` / "was called" assertions.
- Avoid mocks. Preferred levels:
  1. pure unit tests for the domain,
  2. real domain + in-memory fake for the application layer,
  3. Testcontainers for persistence,
  4. HTTP end-to-end tests for the API.
- Cover boundaries:
  - day 30 vs 31 (all plans),
  - premium day 45 vs 46,
  - student day 365 vs 366,
  - rounding to 2 decimal places,
  - unknown plan type.
- Descriptive test names stating the business rule.
- Every test must be able to fail on a real defect; no duplicates.
- Prove it for each new test: apply a hand-made mutant, see the test fail, restore by hand, and report the mutant and the failing test.
- Coverage is a guide only, not a goal.

## Code style

- Idiomatic Kotlin, official code style (`kotlin.code.style=official`).
- No dead code, no commented-out code.
- No comments in production code (`src/main`); in tests, comments only for non-obvious decisions. Exception: an already applied Flyway migration is never edited, so the two column comments in `V1` stay (HANDOFF decision 33).

## Definition of done

- Task requirements met.
- `./mvnw -B verify` green.
- No unused code.
- `HANDOFF.md` updated.
- `change-reviewer` run, no open blockers.
- Commit + PR proposal ready.

## Handoff protocol

- At the end of every task update `HANDOFF.md`: current state, new decisions, open questions, task log row. New or changed assumptions go to `ASSUMPTIONS.md`.
- Keep it concise — not a diary; git history covers the details.
