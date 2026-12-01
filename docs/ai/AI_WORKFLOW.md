# AI-Assisted Development

Answers the README requirement "AI-Assisted Development".

## Tools and models

- **IDE:** _(to fill in)_
- **Agent:** _(to fill in)_
- **Model:** _(to fill in)_

## Setup and configuration

- [`AGENTS.md`](../../AGENTS.md) — tool-agnostic rules for any AI agent: constraints, scope, architecture, workflow, git and testing rules, definition of done.
- [`HANDOFF.md`](../../HANDOFF.md) — working log: current state, decisions, assumptions, open questions, task log. Read by the agent at the start of each task.
- [`docs/ai/prompts/`](prompts/README.md) — every prompt given to the agent, verbatim, in chronological order.
- [`CLAUDE.md`](../../CLAUDE.md) — tool-specific pointer file; imports `AGENTS.md` (Claude Code does not read `AGENTS.md` natively).
- [`.claude/agents/change-reviewer.md`](../../.claude/agents/change-reviewer.md) — read-only Claude Code reviewer subagent. Checks the pending change against the kata constraints and `AGENTS.md` (hexagonal boundaries, money handling, scalability, tests, scope), runs `./mvnw -B verify`, and reports findings ranked blocker / should fix / nit. Runs at the end of each task, before commits are proposed. A second pair of eyes, not a replacement for human review.
- CI as a safety net for AI-generated changes — build & tests, CodeQL, dependency review on every PR (`.github/workflows/`).
- _(to fill in: anything else, e.g. IDE/agent settings, permission mode)_

## Workflow

1. Plan — agent drafts `PLAN.md`.
2. Human review of the plan.
3. Human creates the task branch.
4. Agent implements (tests first, small steps, `./mvnw -B verify`), updates `HANDOFF.md`.
5. Agent self-review with `change-reviewer`; blockers fixed, findings reported; agent proposes commits + PR description.
6. Human reviews the diff.
7. Human commits.
8. PR with CI checks.
9. Merge commit into `main`.

_(to fill in: notes on how this worked in practice)_

## How to reproduce the setup

1. _(to fill in: install the IDE / agent)_
2. Clone the repo; the agent picks up `AGENTS.md` (or `CLAUDE.md`) automatically.
3. Give the agent the prompts from `docs/ai/prompts/` in order.
4. Reviewer: Claude Code loads `.claude/agents/` automatically; invoke it with "use the change-reviewer subagent to review the pending change" (new sessions only — agents are loaded at startup).
5. _(to fill in)_

## AI contribution summary

| Task | AI-assisted part | Human part | Why |
|---|---|---|---|
| Spring Boot setup (PR #1) | (to fill in) | (to fill in) | (to fill in) |
| CI and repo safeguards (PR #2) | (to fill in) | (to fill in) | (to fill in) |
| AI agent setup (this task) | (to fill in) | (to fill in) | (to fill in) |
