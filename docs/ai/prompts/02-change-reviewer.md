Task: add a read-only reviewer subagent to the AI setup and wire it into the
workflow. Same branch as the previous task (feat/ai-agent-setup, PR #3).
Documentation/config only.

## Context
- Read AGENTS.md, HANDOFF.md, docs/ai/AI_WORKFLOW.md and
  docs/ai/prompts/ first.
- You run in Claude Code; CLAUDE.md imports AGENTS.md.
- Goal: a reviewer that checks a pending change against the kata
  constraints and AGENTS.md BEFORE the human commits. It is a second pair
  of eyes, not a replacement for human review.

## Files

### 1. .claude/agents/change-reviewer.md — Claude Code subagent
Frontmatter: `name: change-reviewer`, a `description` saying when to use it
(after finishing a logical unit of work, before proposing commits),
`tools: Read, Grep, Glob, Bash`.
Body — the reviewer:
- NEVER edits files. Bash is used only for read-only git commands
  (`git status`, `git diff`, `git diff --staged`, `git log`, `git show`,
  listing untracked files) and `./mvnw -B verify`. Nothing else.
- Steps:
  1. inspect the full change (tracked + untracked files),
  2. read AGENTS.md, HANDOFF.md, PLAN.md (if present) and README.md
     requirements,
  3. check the change against the checklist below,
  4. run `./mvnw -B verify` and report the REAL result (pass/fail counts,
     failing test names) — never assume.
- Checklist:
  - **Kata constraints**: `TimeDeposit` unchanged (package, constructor,
    properties, data-class semantics); `updateBalance` signature and
    behaviour unchanged; characterization tests not weakened (no removed
    cases, no relaxed assertions); exactly two business endpoints
    (OpenAPI docs paths don't count); no invalid-input handling added.
  - **Hexagonal boundaries**: domain free of Spring, persistence and web;
    persistence entities only in the persistence adapter; web DTOs only in
    the web adapter; dependencies point inward; layout as in PLAN.md.
  - **Money**: new code uses BigDecimal. Two distinct rules — do not mix
    them up: (a) the legacy interest rounding in `updateBalance` must keep
    `BigDecimal(double).setScale(2, HALF_UP)` exactly (HANDOFF assumption
    11); (b) converting a `Double` balance at an adapter boundary uses
    `BigDecimal.valueOf(double)`, scale 2, HALF_UP. No float noise in JSON
    or the database.
  - **Scalability**: adding a plan does not require
    modifying existing calculation code; "update all balances" is processed
    in batches, never loads the whole table into memory; no N+1 queries.
  - **Persistence**: schema changes only via a new migration; never edit
    an applied one.
  - **Tests**: new behaviour is tested; tests assert outcomes, not
    interactions (no `verify()` / "was called"); no needless mocks;
    boundaries covered (30/31, 45/46, 365/366, rounding, unknown plan);
    integration tests do not leak state; every test can fail on a real
    defect; no duplicates.
  - **Assumptions**: ambiguous requirements are resolved in HANDOFF.md and
    with a short comment next to the affected code.
  - **Clean code**: naming, small focused units, no dead or commented-out
    code; flag over-engineering (speculative abstractions, single-impl
    interfaces "just in case") as firmly as missing abstractions.
  - **Process**: changes stay within the task scope; HANDOFF.md updated.
- Output: findings ranked **blocker / should fix / nit**, each with
  `file:line`, what is wrong, a concrete scenario where it breaks and a
  suggested fix. If there are none, say so explicitly. End with the test
  result.

### 2. AGENTS.md — update
- **Workflow**: add a step — at the end of each task, run the
  `change-reviewer` subagent, fix all blockers, and include its findings
  (and what you fixed or deliberately left) in the final report.
- **Definition of done**: add "change-reviewer run, no open blockers".

### 3. docs/ai/AI_WORKFLOW.md — update
- Setup: add the reviewer subagent (what it is, read-only, when it runs).
- Workflow: insert "agent self-review with change-reviewer" before
  "human reviews the diff".
- Reproduce: one line on how to invoke it in Claude Code.

### 4. HANDOFF.md — update
- Decisions: add one line for the reviewer subagent + reason.
- Task log: extend the summary of the feat/ai-agent-setup row (PR #3).

### 5. docs/ai/prompts/
- Rename `01-ai-agent-setup.md` → `04-ai-agent-setup.md` with `git mv`
  is NOT allowed for you — instead tell me to run it; do not create a
  duplicate. (Prompts 01–03 from earlier tasks will be added by the human.)
- Save THIS prompt verbatim as `docs/ai/prompts/05-change-reviewer.md`.

## Rules
- English, concise Markdown.
- Do not touch src/, pom.xml, README.md, .github/, mvnw*, .mvn/.
- Git: read-only commands only.
- Finally, run the new change-reviewer subagent on this change itself and
  include its findings; run `./mvnw -B verify`.

## Report
- created/changed files,
- reviewer findings and how you addressed them,
- proposed atomic commits, e.g.:
  1. `docs: add read-only change-reviewer subagent`
  2. `docs: add reviewer step to agent workflow and AI docs`
  3. `docs: renumber AI setup prompt to keep chronological order`
     (the `git mv` I need to run),
- updated PR #3 description following .github/pull_request_template.md.

## Follow-ups

Correction to the previous prompt — prompts numbering:
- Do NOT rename `01-ai-agent-setup.md`; I will not run any `git mv`.
  Keep the existing numbering.
- Save the previous prompt as `docs/ai/prompts/02-change-reviewer.md`
  (not 05). If you already created `05-change-reviewer.md`, rename it by
  creating the 02 file and deleting the 05 file (it is untracked, so this
  is not a git operation).
- In docs/ai/prompts/README.md add one sentence: prompts for the steps
  before the AI setup (pom upgrade, Spring Boot skeleton, CI) were not
  recorded; their outcome is documented in HANDOFF.md → Decisions.
- In HANDOFF.md remove open question 3 (missing prompts 01–03).
- Drop the proposed commit "renumber AI setup prompt". Update the commit
  proposal and PR description accordingly.
- Save this correction as a "## Follow-ups" section at the end of
  `02-change-reviewer.md`.
