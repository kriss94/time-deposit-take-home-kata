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
- CI as a safety net for AI-generated changes — build & tests, CodeQL, dependency review on every PR (`.github/workflows/`).
- _(to fill in: anything else, e.g. IDE/agent settings, permission mode)_

## Workflow

1. Plan — agent drafts `PLAN.md`.
2. Human review of the plan.
3. Human creates the task branch.
4. Agent implements (tests first, small steps, `./mvnw -B verify`), updates `HANDOFF.md`, proposes commits + PR description.
5. Human reviews the diff.
6. Human commits.
7. PR with CI checks.
8. Merge commit into `main`.

_(to fill in: notes on how this worked in practice)_

## How to reproduce the setup

1. _(to fill in: install the IDE / agent)_
2. Clone the repo; the agent picks up `AGENTS.md` (or `CLAUDE.md`) automatically.
3. Give the agent the prompts from `docs/ai/prompts/` in order.
4. _(to fill in)_

## AI contribution summary

| Task | AI-assisted part | Human part | Why |
|---|---|---|---|
| Spring Boot setup (PR #1) | (to fill in) | (to fill in) | (to fill in) |
| CI and repo safeguards (PR #2) | (to fill in) | (to fill in) | (to fill in) |
| AI agent setup (this task) | (to fill in) | (to fill in) | (to fill in) |
