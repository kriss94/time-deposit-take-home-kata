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
- Recruiter's main hint: make the solution scalable —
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
