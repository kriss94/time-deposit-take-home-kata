# HANDOFF

Concise working log. Read at the start of every task (see [AGENTS.md](AGENTS.md)).

## Current state

- **Done:** Kotlin-only repo at root, Spring Boot 4.2 skeleton with springdoc-openapi, Maven Wrapper + enforcer, CI/CodeQL/dependency review/Dependabot, AI agent setup (this task).
- **Next task:** implementation plan (`PLAN.md`).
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

## Assumptions

1. One `updateBalance` call = one month of interest (monthly rate = annual / 12, `TimeDepositCalculator.kt:13`). (to confirm)
2. `days` is not incremented by the calculator or the update endpoint (`TimeDepositCalculator.kt` only mutates `balance`). (to confirm)
3. Withdrawals do not affect interest; stored `balance` is already net of withdrawals. (to confirm)
4. Unknown plan type gets 0% interest, balance unchanged (`TimeDepositCalculator.kt:11-21`, no `else`). (to confirm)
5. Student gets no interest from day 366 — "1 year" = 365 days (`days < 366`, `TimeDepositCalculator.kt:12`). (to confirm)
6. Premium interest starts on day 46 (`days > 45`, `TimeDepositCalculator.kt:16`). (to confirm)
7. "No interest for the first 30 days" = interest from day 31 (`days > 30`, `TimeDepositCalculator.kt:10`). (to confirm)
8. Money is `Double` in `TimeDeposit` but Decimal in the DB → convert at the adapter boundary. (to confirm)
9. Swagger/OpenAPI paths are not counted as business endpoints (README "exactly two API endpoints"). (to confirm)
10. Plan types are case-sensitive lowercase strings `basic` / `student` / `premium`, stored as-is in `planType` (`TimeDepositCalculator.kt:11,15,19`). (to confirm)
11. Rounding must reproduce the legacy arithmetic exactly: interest computed in `Double`, then `BigDecimal(double).setScale(2, HALF_UP)` (`TimeDepositCalculator.kt:23`) — not a "pure" BigDecimal calculation, which could differ by a cent on edge values. (to confirm)
12. GET response includes `withdrawals`, but `TimeDeposit` has no such field (`TimeDeposit.kt`, README GET schema) → use a separate response model; do not add fields to `TimeDeposit` (would break its data-class constructor/`copy`/`componentN`). (to confirm)
13. DB is seeded with sample deposits and withdrawals via Flyway — there is no create endpoint and only two endpoints are allowed. (to confirm)
14. README table/column names (`timeDeposits`, `planType`, `timeDepositId`) are logical names; physical naming (quoted camelCase vs snake_case) is an implementation choice. (to confirm)
15. Calling the update endpoint twice applies two months of interest — no idempotency guard (not in requirements). (to confirm)

## Open questions

1. HTTP method and path for "update all balances" (e.g. `POST /time-deposits/balance-updates` vs `PUT`/`PATCH`) — decide in `PLAN.md`.
2. Shape of `withdrawals` in the GET response: full list (`id`, `amount`, `date`) or a count/sum? README lists only the field name.
3. Should `TimeDepositCalculator` remain the entry point used by the new code (delegating to the extensible design), or stay as a legacy facade only exercised by tests?

## Task log

| Date | Branch | PR | Summary |
|---|---|---|---|
| 2026-12-01 | `feat/spring-boot-setup` | #1 | Kotlin-only repo at root, pom cleanup, Spring Boot 4.2 + springdoc skeleton, CVE overrides, context smoke test. |
| 2026-12-01 | `chore/ci-and-repo-safeguards` | #2 | Maven Wrapper + enforcer, CI build & test, CodeQL, dependency review, Dependabot, CODEOWNERS, PR template. |
| 2026-12-01 | `feat/ai-agent-setup` | #3 | `AGENTS.md`, `HANDOFF.md`, `CLAUDE.md`, AI workflow docs skeleton, prompts log; read-only `change-reviewer` subagent wired into workflow and definition of done. |
