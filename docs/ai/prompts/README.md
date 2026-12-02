# Prompts

Every prompt given to the AI agent is stored here verbatim as `NN-short-name.md` (e.g. `01-ai-agent-setup.md`), numbered in chronological order, so the whole AI-assisted workflow can be reviewed and replayed. Prompts for the steps before the AI setup (pom upgrade, Spring Boot skeleton, CI) were drafted in claude.ai but are not saved in the repo; their outcome is documented in [HANDOFF.md → Decisions](../../../HANDOFF.md#decisions).

From 02 on, each file ends with a "Follow-ups" section: later messages in the same task and what came out of them (deviations, review findings, fixes).

| # | Prompt | Purpose |
|---|---|---|
| 01 | [AI agent setup](01-ai-agent-setup.md) | Create `AGENTS.md`, `HANDOFF.md`, `CLAUDE.md` and the AI workflow docs skeleton. |
| 02 | [Change reviewer](02-change-reviewer.md) | Add the read-only `change-reviewer` subagent and wire it into the workflow. |
| 03 | [Implementation plan](03-implementation-plan.md) | Analyse the legacy code and write `PLAN.md`; no code. |
| 04 | [Characterization tests](04-characterization-tests.md) | Pin legacy `updateBalance` behaviour before any refactoring (step 4). |
| 05 | [Interest strategies](05-interest-strategies.md) | Split interest calculation into one `InterestPolicy` per plan (step 5). |
| 06 | [Persistence](06-persistence.md) | PostgreSQL, Flyway, JDBC adapter, keyset-batched update-all (step 6). |
| 07 | [Time deposit API](07-time-deposit-api.md) | The two REST endpoints, OpenAPI docs, HTTP E2E and contract tests (step 7). |
| 08 | [Submission docs](08-submission-docs.md) | README run/Swagger instructions, design, assumptions, AI workflow summary (step 8). |
| 09 | [Final review](09-final-review.md) | Final review; `ASSUMPTIONS.md`, `AI_USAGE.md` and recurrence rules for the updated submission checklist (step 9). |
| 10 | [Restore code comments](10-restore-code-comments.md) | Restore the code comments and point each applied assumption to its `ASSUMPTIONS.md` ID; decision 34 supersedes 32. |
