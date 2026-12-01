Task: implement step 8 of PLAN.md – the documentation a reviewer needs: how to run the app, how to trigger both endpoints through Swagger, the assumptions, how the requirements are met, and the AI-assisted development summary. No production or test code changes in this step (git diff main -- src pom.xml must be empty).

Definition of done from PLAN.md: a reader can run the app and trigger both endpoints from the README alone. Add to that: a reviewer understands the solution and the AI setup in about 5 minutes, and finds the details one click away.

Files you may change: README.md (append only – see below), docs/ai/AI_WORKFLOW.md, docs/ai/prompts/README.md, PLAN.md (status only), HANDOFF.md, docs/ai/prompts/08-submission-docs.md (this prompt, verbatim).

Read before you start
AGENTS.md, HANDOFF.md, PLAN.md (traceability, out of scope/risks, steps 8–9), the current README.md, docs/ai/AI_WORKFLOW.md, all prompts in docs/ai/prompts/ including their "Follow-ups", and git log --oneline main.
The actual code, compose.yaml, application.yaml and the seed – the docs must describe what the code does, not what the plan intended.
README.md

The task text must stay untouched (AGENTS.md). I explicitly allow two additions:

One line at the very top, above the title: a blockquote pointing to the solution section, e.g. > **Solution:** see [Solution](#solution) – run instructions, Swagger walkthrough, assumptions, AI workflow.
A ## Solution section appended at the end, after "Submission Instructions", with these subsections (concise; link to PLAN.md / HANDOFF.md / docs/ai/ instead of repeating them):
Quick start – prerequisites (Java 17+, Docker running), ./mvnw spring-boot:run (starts PostgreSQL from compose.yaml, applies migrations and sample data), port, how to stop. How to reset the sample data – verify how the Docker Compose lifecycle and the seed (ON CONFLICT DO NOTHING) actually behave between restarts, and document the exact command that gives a fresh database (e.g. docker compose down -v), since a POST permanently changes balances.
Trigger the endpoints with Swagger – numbered steps with the full URL (http://localhost:8080/swagger-ui/index.html): GET → see the sample data, POST "Try it out" → 204, GET again → see the changes. Include a table of the sample deposits (id, plan, days, balance before, balance after one POST, what it demonstrates) and one sentence that each POST applies one more month (not idempotent). Add the equivalent curl commands below the table for reviewers who prefer the terminal. The contract itself: /v3/api-docs.
Run the tests – ./mvnw verify (Docker required for Testcontainers), what the test layers are (characterization, domain/application, repository with Testcontainers, HTTP E2E, contract test) in one line each.
Design in brief – package tree (one line per package), the two request flows in one sentence each, link to PLAN.md.
Scalability – the two meanings we addressed: a new interest plan without modifying existing code, and update-all in keyset batches with a transaction per batch, without loading the table into memory and without N+1 on GET. 3–5 sentences, plus known limitations (partial failure, single trigger assumed, no pagination on GET).
Adding a new interest plan – the 2–3 steps from PLAN.md, verified against the final code.
Assumptions – the reviewer-facing list, one line each, grouped (interest rules, data/money, API, scope). Mark the ones pinned by tests. Keep it consistent with HANDOFF.md; HANDOFF.md stays the detailed log.
Out of scope – from PLAN.md §11, one line each with the reason.
AI-assisted development – 4–6 sentences: tools, how the workflow ran, where the rules/prompts/subagent live, link to docs/ai/AI_WORKFLOW.md.

Style: English, short sentences, no marketing language, no claims the code does not back up. Every command in the README must be one you actually ran in this task.

docs/ai/AI_WORKFLOW.md

Fill in every "(to fill in)" placeholder. Facts from me (the human) to include:

Two levels of AI. Claude Code (agent) did the implementation in the repo under AGENTS.md. Separately, I used Claude in the claude.ai app (a project with a context document: requirements, recruiter hints, conventions, step plan) to draft the starting prompt for each step and to discuss decisions; I reviewed and edited every prompt before giving it to the agent. The prompts in docs/ai/prompts/ are the ones the agent received.
Human decisions: I created branches, made the Phase 1 decisions in step 3 (with AI recommendations), reviewed every diff, committed, opened and merged PRs, and checked Swagger manually. The agent never committed or pushed.
Model names and versions: state what you know about your own session; anything you are not sure of, leave as a clearly marked question for me – do not guess.

Then:

AI contribution summary table – one row per step (1–8, plus CI/safeguards), columns as they are (Task, AI-assisted part, Human part, Why). Base each cell on the git log, HANDOFF.md and the prompts' "Follow-ups". Keep cells to one sentence.
Add a short section "Where AI needed correction" – concrete cases from the "Follow-ups" sections, change-reviewer findings and discrepancies recorded in HANDOFF.md (e.g. wrong expected values, design adjustments), each with how it was caught (test, reviewer subagent, human review). Only real cases from the repo; if there are none for a step, skip it.
How to reproduce the setup – exact steps: install Claude Code, clone, CLAUDE.md → AGENTS.md is loaded automatically, run the prompts in order, invoke change-reviewer at the end of each task. No invented flags or settings.
Other files
docs/ai/prompts/README.md: index of all prompts (01–08) with a one-line purpose each.
PLAN.md: mark steps 4–8 as done (status only, no rewrites).
HANDOFF.md: current state, next step (step 9 – final review), task log row.
Verification (required before finishing)
Follow the README from a clean state exactly as a reviewer would: reset the database with the documented command, ./mvnw spring-boot:run, run the GET → POST → GET sequence with the documented curl commands, confirm the results match the README table, confirm the Swagger UI URL returns 200. Report the outputs.
Check every relative link and anchor in README.md and docs/ai/*.md points to an existing file/heading.
git diff main -- README.md shows only the top line and the appended section; nothing in the original task text changed.
./mvnw -B verify green.
Run the change-reviewer subagent; report its findings, what you fixed and what you deliberately left.
Finishing the task
Save this prompt verbatim in docs/ai/prompts/08-submission-docs.md (same format as previous prompts), with a "Follow-ups" section.
Propose atomic commits (Conventional Commits):
docs: add run and swagger instructions
docs: document design, scalability and assumptions
docs: summarise ai-assisted development
docs: record final state in plan and handoff
docs(ai): add submission docs prompt
plus a PR description following .github/pull_request_template.md. Do not commit or push.
In your final reply only (not in the repo): list the questions/placeholders left for me in AI_WORKFLOW.md, and 6–8 extension requests likely in a live coding session (e.g. new plan type, withdrawals affecting interest, incrementing days, idempotent monthly run, concurrent POST guard, pagination on GET) – for each, the files that would change and the tests to add first.

## Follow-ups

No production or test code changed: `git diff main -- src pom.xml` is empty.

Docker Compose lifecycle (checked, not assumed):
- With the default Spring Boot settings, stopping the app stops the PostgreSQL container but does not remove it. This was emulated with `docker compose stop` after a forced kill, because a forced kill skips the shutdown hook.
- On restart, Flyway logged "Schema is up to date. No migration necessary." The balances from the previous POST were still there (1000.83 … 18.01).
- `docker compose down -v` removed the container, network and volume. The next start applied 2 migrations and loaded the seed again.

Manual walkthrough with the README commands, from a clean DB:
- Port 8080 was still held by the older instance of this app (started 14:10, not by the agent), so the agent used `--server.port=8081`, as in step 7.
- The run was done twice: once before writing the README and once after.
- GET returned the 8 seed rows (all 1000.00, id 8 18.00, withdrawals on 2 and 4). POST returned `HTTP/1.1 204`.
- The second GET returned 1000.00, 1000.83, 1000.00, 1004.17, 1002.50, 1000.00, 1000.00, 18.01, which matches the README table.
- `/swagger-ui/index.html` and `/v3/api-docs` both returned 200.
- Each time, the agent stopped its own instance and ran `docker compose down -v`.

Other checks:
- All relative links and anchors in README.md and `docs/ai/*.md` resolve (checked by a script).
- `git diff main -- README.md` shows only the pointer line and the appended section. The last original line appears as changed only because a trailing newline was added.
- `./mvnw verify` (the README command) is green: 44 tests.

Found while checking the docs against the code: PLAN.md §4 says adding a plan changes no existing file, but `InterestPolicyConfigurationTest` pins the registered plan set and must be extended. The README states this correctly. PLAN.md was not changed (this step allowed status-only changes there); it is recorded in HANDOFF as an item for step 9.

`AI_WORKFLOW.md` leaves facts the agent cannot know as "❓ Question for the human":
- the models for steps 1–7,
- the claude.ai model,
- the IDE,
- the Claude Code surface and permission mode,
- the AI and human share in PRs #1 and #2.

change-reviewer: no blockers; `./mvnw -B verify` is green (44 tests).
- Fixed should-fix 1: the prompts index and `AI_WORKFLOW.md` claimed every prompt has Follow-ups. They now say "from 02 on", and these Follow-ups are filled in.
- Fixed should-fix 2: the README AI paragraph claimed every step used recorded prompts and the reviewer. It now says "from the AI setup (PR #3) onwards".
- Fixed should-fix 3: the "Human part" cells for PRs #1 and #2 were not backed by the repo. They are now marked ❓.
- Fixed should-fix 4: the README said `Double` exists only on `TimeDeposit`, but the policies return `Double`. The bullet now pins only the 2-decimal storage.
- Fixed nit 1: the step 2 correction now says the agent "planned" to save the prompt as 05.
- Fixed nit 2: row 7 now says the human "chose" the `FOR UPDATE` fix.
- Fixed nit 3: "built-in" was dropped from `/code-review`.
- Fixed nit 4: HANDOFF assumption 2 now also cites `TimeDepositApiTest`.
- Fixed nit 5: the extensibility tests are attributed to `TimeDepositCalculatorTest`, and a smoke-test bullet was added.
- Fixed nit 6: the new-plan steps now give the full path and the anonymous test-double rule.
- Left nit 7: the README omits "Docker required" from Out of scope, because it is already a Quick start prerequisite.
- Nit 8 was already done: `./mvnw verify` without `-B` was run by the agent (44 tests).
- Nit 9, done after the PR was opened: PR #9 added to the step 8 cell in PLAN.md §10 and to the HANDOFF task log row.

Commits: by the human's decision, the briefed `docs: add run and swagger instructions` and `docs: document design, scalability and assumptions` were merged into one README commit, because `README.md` changed as one contiguous block. The README's AI-assisted development paragraph went into the same commit, so no `git add -p` is needed; `docs: summarise ai-assisted development` holds only the `docs/ai/` files.
