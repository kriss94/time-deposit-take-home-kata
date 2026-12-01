# AI-Assisted Development

Answers the README requirement "AI-Assisted Development".

## Tools and models

AI was used at two levels:

- **Agent in the repo: Claude Code.** It did the implementation under [`AGENTS.md`](../../AGENTS.md): code, tests, docs, local runs, `./mvnw -B verify`, self-review.
- **Prompt drafting and discussion: Claude in the claude.ai app.** A claude.ai project held a context document (requirements, recruiter hints, conventions, step plan). The human used it to draft the starting prompt for each step and to discuss decisions, then reviewed and edited every prompt before giving it to the agent. The prompts in [`prompts/`](prompts/README.md) are the ones the agent received.

Models and environment:

- **Claude Code model:** step 8 (this documentation) ran on Claude Opus 5.5 (`claude-opus-5-5`). **❓ Question for the human:** which model(s) ran steps 1–7?
- **claude.ai model:** **❓ Question for the human:** which model was used in the claude.ai project?
- **IDE:** **❓ Question for the human:** IDE used alongside Claude Code (the project lives in an `IdeaProjects` folder, but this is not confirmed).
- **Claude Code surface and permission mode:** **❓ Question for the human:** CLI or IDE extension, and which permission mode. Step 8 ran in auto mode; the repository contains no `.claude/settings.json`, so no permissions are pinned in the project.

## Setup and configuration

- [`AGENTS.md`](../../AGENTS.md) — tool-agnostic rules for any AI agent: constraints, scope, architecture, workflow, git and testing rules, definition of done.
- [`CLAUDE.md`](../../CLAUDE.md) — one line, `@AGENTS.md`: Claude Code reads `CLAUDE.md` natively and imports `AGENTS.md` through it.
- [`HANDOFF.md`](../../HANDOFF.md) — working log: current state, decisions, assumptions, open questions, task log. Read by the agent at the start of each task.
- [`PLAN.md`](../../PLAN.md) — implementation plan written by the agent in step 3 and approved by the human; later steps follow it.
- [`docs/ai/prompts/`](prompts/README.md) — every prompt given to the agent, verbatim, in chronological order; from 02 on, each ends with a "Follow-ups" section recording what happened after it.
- [`.claude/agents/change-reviewer.md`](../../.claude/agents/change-reviewer.md) — read-only Claude Code reviewer subagent. Checks the pending change against the kata constraints and `AGENTS.md` (hexagonal boundaries, money handling, scalability, tests, scope), runs `./mvnw -B verify`, and reports findings ranked blocker / should fix / nit. Runs at the end of each task, before commits are proposed. A second pair of eyes, not a replacement for human review.
- The `/code-review` command in Claude Code, run by the human after the change-reviewer in steps 4–7.
- CI as a safety net for AI-generated changes — build & tests, CodeQL, dependency review on every PR (`.github/workflows/`).

## Workflow

1. Human drafts the step prompt with Claude in claude.ai, then reviews and edits it.
2. Human creates the task branch.
3. Agent reads `AGENTS.md`, `HANDOFF.md`, `PLAN.md` and the code, and implements: tests first, small steps, `./mvnw -B verify`.
4. Agent runs `change-reviewer`, fixes blockers, updates `HANDOFF.md`, saves the prompt and proposes atomic commits + a PR description.
5. Human reviews the diff, optionally runs `/code-review`, and decides which findings to apply.
6. Human commits, opens the PR (CI checks), and merges into `main`.

In practice:

- **Human decisions.** The human made the Phase 1 decisions in step 3 (the agent asked the open questions one at a time with a recommendation each), chose which review findings to apply, checked Swagger manually, committed, opened and merged every PR. The agent never committed or pushed; `AGENTS.md` forbids history- and branch-changing git commands.
- **Plan first.** Step 3 produced `PLAN.md` with no code; steps 4–8 followed it. Where the code and the plan diverged, the code won and `PLAN.md` / `HANDOFF.md` were updated in the same step.
- **Tests as the guard on AI output.** Characterization tests were written before the refactor, and the agent ran mutation checks by hand (changing the code, seeing a test fail, restoring) to show that new tests could fail.
- **Two review passes.** The change-reviewer subagent, then (from step 4) the human's `/code-review`. Their findings and what was applied are in each prompt's "Follow-ups".

## How to reproduce the setup

1. Install Claude Code (https://claude.com/claude-code), plus Java 17+ and Docker.
2. Fork and clone the repository, and start `claude` in the repository root. Claude Code loads `CLAUDE.md`, which imports `AGENTS.md`; no other configuration is needed.
3. For each step, create the branch named in the prompt, then give the agent the prompt from [`prompts/`](prompts/README.md), in order. The text above "Follow-ups" is the prompt; the "Follow-ups" section records later messages and outcomes. To replay a step on its original code, check out `main` as it was before that step's PR was merged.
4. At the end of each task ask: "use the change-reviewer subagent to review the pending change". Claude Code loads `.claude/agents/` at startup, so a newly added agent needs a new session.
5. Review the diff, commit and open the PR yourself.

## AI contribution summary

| Task | AI-assisted part | Human part | Why |
|---|---|---|---|
| 1. Spring Boot setup (PR #1) | AI-assisted; the prompts were not recorded (see [`prompts/README.md`](prompts/README.md)). **❓ Question for the human:** which parts exactly. | **❓ Question for the human:** not recorded in the repo (HANDOFF decisions 1–5 list the outcome, not who decided). | A standard skeleton is low-risk boilerplate. |
| CI and repo safeguards (PR #2) | AI-assisted; the prompts were not recorded. **❓ Question for the human:** which parts exactly. | **❓ Question for the human:** not recorded in the repo (HANDOFF decisions 6–7 list the outcome, not who decided). | A safety net had to exist before AI wrote production code. |
| 2. AI agent setup (PR #3) | Agent wrote `AGENTS.md`, `HANDOFF.md`, `CLAUDE.md`, these docs and the change-reviewer subagent from prompts 01–02. | Set the rules and corrected the prompt numbering. | Rules and a reviewer make later agent output predictable and checkable. |
| 3. Implementation plan (PR #4) | Agent analysed the legacy code, computed the characterization cases and wrote `PLAN.md` with recommendations. | Answered the open questions and approved the plan. | Design decisions belong to the human; AI is fast at analysis and options. |
| 4. Characterization tests (PR #5) | Agent wrote the tests and ran mutation checks, which exposed a missing rounding case (case 18). | Approved case 18 and the `/code-review` fixes. | Pinning legacy behaviour exhaustively is repetitive work AI does well, and it is checked by mutants. |
| 5. Interest strategies (PR #6) | Agent refactored the calculator into one policy per plan, keeping the characterization tests green after each step. | Reviewed the design and removed all explanatory comments after the PR was opened. | A behaviour-preserving refactor is safe to delegate when tests guard it. |
| 6. Persistence (PR #7) | Agent added Flyway, the JDBC adapter, keyset batching, the policy wiring and the Testcontainers tests. | Chose the review fixes (`NUMERIC(15,2)`, test isolation) and kept the seed on by default. | Boilerplate-heavy integration code with tests on a real database. |
| 7. Time deposit API (PR #8) | Agent built the endpoints, DTOs, OpenAPI docs, E2E and contract tests, and ran the manual walkthrough. | Chose the `FOR UPDATE` fix from `/code-review`, merged two commits, checked Swagger. | Thin adapter code with contract tests; the concurrency decision needed a human. |
| 8. Submission docs (this step) | Agent wrote the README Solution section and this document, and verified every documented command on a fresh database. | Supplied the facts about the AI setup and human decisions; reviews the wording. | Docs must match the code; the agent can check them against it. |

## Where AI needed correction

Only cases recorded in the repo (prompt "Follow-ups", HANDOFF.md). Each says how it was caught.

- **Step 2 — prompt numbering.** The agent planned to save the reviewer prompt as `05` and proposed a commit renaming `01`. Caught by human review; corrected in the step 2 follow-up.
- **Step 3 / 4 — incomplete test plan.** The 17 planned characterization cases let a `HALF_UP` → `HALF_EVEN` mutant survive. Caught by the agent's mutation check; case 18 added.
- **Step 4 — test design.** A duplicate "unchanged fields" test, and a list test with equal balances that could hide interest leaking between elements. Caught by `/code-review`.
- **Step 5 — inaccurate names and references.** A test name claimed "half-up" for a case that is not a tie; HANDOFF pointed to line numbers the refactor removed. Caught by change-reviewer and by the agent.
- **Step 6 — deprecated API in the prompt.** The prompt asked for `JdbcTemplate.batchUpdate(...)`, deprecated in Spring Framework 7.1. Caught by a compiler warning during the local run; replaced with `JdbcClient.batch()`.
- **Step 6 — money precision.** `NUMERIC(19,2)` could hold balances that lose cents on the round trip through the legacy `Double`. Caught by `/code-review`; changed to `NUMERIC(15,2)`.
- **Step 6 — test isolation.** The seed test left updated balances in a shared Spring context, and there was no real-DB test for an empty batch write. Caught by change-reviewer and `/code-review`.
- **Step 7 — Swagger output.** GET was documented as `*/*`, and an example `100.00` rendered as `100.0`. Caught by the agent's manual run.
- **Step 7 — wrong reasoning.** HANDOFF proposed `REPEATABLE_READ` on GET, which would not have helped. Caught by change-reviewer; replaced by the correct consequence.
- **Step 7 — lost update.** Two overlapping POSTs could read the same balance and lose a month. Caught by `/code-review`; fixed with `FOR UPDATE` and a lock test. The first version of that test expected the wrong exception type; caught by running it.
- **Step 7 — broken references.** Decision 27 was inserted mid-list, so Markdown renumbered it and its references pointed at the wrong item. Caught by the second change-reviewer pass.
- **Step 8 — plan claim vs code.** PLAN.md §4 says adding a plan changes no existing file, but `InterestPolicyConfigurationTest` pins the registered plan set and must be extended. Caught while checking the README against the code; the README states it correctly.
