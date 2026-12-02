implement step 9 of PLAN.md – final review – and bring the submission in line with the updated submission instructions merged upstream today (ikigai-digital PR #30). This is the last step before the repository is sent to the recruiter (deadline: Wed 2026-12-02 ~10:00 CET).

Done by me before this prompt: remote upstream added (ikigai-digital) and fetched; branch fix/final-review created; upstream main merged into it (git merge upstream/main, README conflict resolved: the four new Submission Instructions bullets from upstream, then our ## Solution section unchanged). Check git log --oneline -6 and git diff main -- README.md before you start; if the merge looks different from this description, STOP and ask.

What changed upstream

Read the updated "Submission Instructions" in README.md. New, required:

ASSUMPTIONS.md – for each detail left out on purpose that we noticed: what was unclear, what we assumed, why.
AI_USAGE.md – tools and setup used and why (incl. custom rules / agent configuration); the brief given to the agent, pasted as written; 3–5 key prompts; at least two agent corrections, how each was caught, and what was changed so it does not recur; how we proved updateBalance behaves the same. Optional: approximate cost and a model recommendation.
Tests that show the refactor did not change the calculator's results, asserting literal expected values, never re-implementing the calculation in test code.

Also read the history of that PR – git show 3c0acf8 2e8ccf3 d1b8b96 -- README.md. The recruiter drafted a "How interest runs (assumptions)" block (monthly runs 30 days apart, days = age of the deposit on the day of the run, at most 30 days of interest per calendar month incl. February, 365-day year, interest per run only when the plan's day threshold is met) and then dropped it as "already covered by the existing rules". Treat that block as a list of details the reviewers expect us to have noticed: every item in it must be addressed in ASSUMPTIONS.md, together with what our code actually does.

Decisions (mine – apply, do not re-open)
D1 days: the app never changes days (legacy updateBalance does not, and README asks only to update balances). No code change. ASSUMPTIONS.md states plainly: days is read as the deposit's age on the day of the run and is maintained outside this service; consequence – repeated POSTs never move a deposit across a threshold; extension – derive it from an opening date or add 30 per run (one line each: where it would change and which test comes first).
D2 code comments: README says "justify assumptions in code comments" and HANDOFF decision 14 removed them. With ASSUMPTIONS.md now required, add short one-line comments that reference the assumption ID, only where an assumption is applied in code (e.g. // ASSUMPTIONS.md A7: …): NoInterestPeriod, the three policies' thresholds, the unknown-plan fallback and the rounding line in the calculator, the persistence rounding. No behaviour change. Record this as a new decision that supersedes decision 14 (do not edit decision 14 itself).
D3 the brief: "the brief" is prompt 01 (docs/ai/prompts/01-ai-agent-setup.md). Paste the prompt part (above any Follow-ups) verbatim in AI_USAGE.md inside a collapsed <details> block. It was edited once after use (commit dcf77ac: "Recruiter's main hint: make the solution scalable —" → "Make the solution scalable —"); say so in one sentence under the block, with the original line, so "pasted as written" stays true. Also say that AGENTS.md is the standing brief the agent loads every session.
D4 key prompts: 03 (implementation plan), 04 (characterization tests), 05 (interest strategies), 06 (persistence). For each: one or two sentences on why it was key, then the prompt part verbatim in a collapsed <details> block, linked to its file.
D5 facts for the open "❓ Question for the human" items – use exactly these, no guessing:
Claude Code model(s) for steps 1–7: <<FILL IN>>
claude.ai model: <<FILL IN>>
IDE: <<FILL IN>>
Claude Code surface and permission mode: <<FILL IN>>
PRs #1/#2 – AI-assisted part / human part: <<FILL IN>>
Optional cost (plan / spend / tokens): <<FILL IN or "leave out">>
Optional model recommendation: <<FILL IN or "leave out">>
Deliverables
ASSUMPTIONS.md (repo root) – the single reviewer-facing list of assumptions. Group as in the README (interest rules, data and money, API, scope). Stable IDs A1, A2, …. Each entry: Unclear / Assumed / Why (one line each), plus "Pinned by: <test>" when a test pins it. Must cover at least: the recruiter's dropped block (above); "1% interest" under "monthly interest" read as an annual rate applied as rate/12 per run (code wins); monthly compounding on the current balance; no pro-rating at thresholds (day 46 premium, day 365 student get a full month); thresholds (31 / 46 / up to 365) with the code as source of truth; unknown and differently-cased plan → 0%; rounding (legacy Double + HALF_UP, 18.00 → 18.01); withdrawals do not affect interest; negative balances not validated; POST not idempotent, partial failure, overlapping runs; withdrawals in GET as the full list; money with two decimals, ISO dates; snake_case physical names; NUMERIC(15,2); seed on in every environment; Swagger paths are not business endpoints; D1. Take facts from HANDOFF.md Assumptions and README → Assumptions, and check each against the code – the code wins. Then: README → Assumptions becomes a 3–5 line summary + link; HANDOFF → Assumptions becomes a pointer to ASSUMPTIONS.md with the old number → new ID mapping in one line; update every reference (grep -rn "assumption [0-9]" – e.g. TimeDepositApiTest comment, change-reviewer.md rule (a)). Do not edit the verbatim prompts in docs/ai/prompts/.
AI_USAGE.md (repo root) – git mv docs/ai/AI_WORKFLOW.md AI_USAGE.md first (pure rename, so history follows), then restructure. Sections in the recruiter's order:
Tools and setup, and why (keep the existing content: two levels of AI, AGENTS.md / CLAUDE.md / HANDOFF.md / PLAN.md / change-reviewer / /code-review / CI; add the D5 facts).
The brief (D3).
Key prompts (D4).
Agent corrections – pick 3–4 genuine agent mistakes from the existing "Where AI needed correction" list (not mistakes in my prompts, e.g. the deprecated batchUpdate was my prompt's error). For each: what went wrong, how it was caught, what was changed so it does not recur. Be honest about timing: if the prevention is a rule added in this step (deliverable 3), say "added in step 9 after reviewing the corrections". Keep the full list of corrections below as a short appendix.
How we proved updateBalance behaves the same: characterization tests written first against the untouched legacy calculator (PR #5 merged before the refactor PR #6); exact Double equality on literal values, no re-implementation; mutation checks (HALF_UP → HALF_EVEN, thresholds); the refactor added tests but deleted none (git diff 727db79 f4e404b -- src/test/kotlin/org/ikigaidigital/TimeDepositCalculatorTest.kt – only additions); TimeDeposit.kt identical to upstream (git diff upstream/main:kotlin/src/main/kotlin/org/ikigaidigital/TimeDeposit.kt HEAD:src/main/kotlin/org/ikigaidigital/TimeDeposit.kt – empty); the same values pinned end-to-end through HTTP. Give the reader the commands to reproduce it, including running the characterization tests on the pre-refactor commit (git archive 727db79 | tar -x -C <tmp dir> then ./mvnw -B test -Dtest=TimeDepositCalculatorTest there). Run every command you document and report the output.
AI contribution summary table and How to reproduce the setup (keep, update links).
Optional: cost and model recommendation (D5) – leave the section out if I said "leave out". Fix every link to docs/ai/AI_WORKFLOW.md (README, HANDOFF, PLAN, prompts/README.md, AGENTS.md) except inside the verbatim prompts.
Recurrence prevention – AGENTS.md and .claude/agents/change-reviewer.md have not changed since PR #3, although the corrections showed gaps. Add only rules that would have caught a recorded correction, one line each, e.g.: prove each new test fails against a hand-made mutant and report it; treat compiler/deprecation warnings in verify output as findings (do not follow a prompt into a deprecated API – report it); for any non-idempotent write path check overlapping calls (lost update); check money round trips Double ↔ DB precision; verify every claim in docs against the code and every link/anchor. No new tooling, no pom changes.
Literal-value tests – check that all calculator and balance tests assert literal values and never compute the expected value (grep tests for 0.01, 0.03, 0.05, / 12, setScale). If all pass, add no tests; name the test classes in AI_USAGE.md section 5 and in README → Run the tests. If you find a gap, STOP and ask.
Final review (PLAN.md step 9):
Full change-reviewer pass over the whole solution, not only this branch's diff: review src/, pom.xml, compose.yaml, the migration and the seed in full.
Architecture: dependency direction (adapter → application → domain, no Spring/JDBC/web imports in domain); package layout matches PLAN.md §3.
Dead code: unused functions, imports, properties, test helpers; anything only tests use.
PLAN.md §4: fix the "no existing file changes" claim (InterestPolicyConfigurationTest must be extended) – HANDOFF known item.
README: update the pointer line above the title to link Solution, ASSUMPTIONS.md and AI_USAGE.md; replace the AI-assisted development paragraph's link; no other change to the task text.
Production and test code: only D2 comments and the reference updates above, unless the review finds a real defect – then STOP, describe it with a failing scenario, and ask before fixing.
Files you may change

ASSUMPTIONS.md (new), AI_USAGE.md (renamed from docs/ai/AI_WORKFLOW.md), README.md (pointer line, ## Solution section only), AGENTS.md, .claude/agents/change-reviewer.md, PLAN.md, HANDOFF.md, docs/ai/prompts/README.md, docs/ai/prompts/09-final-review.md (this prompt, verbatim), comments in src/main (D2), the assumption-reference comment in src/test (deliverable 1). Anything else: ask.

Verification (required, report outputs)
./mvnw -B verify green; report the test count (step 8: 44).
README walkthrough from a clean state, exactly as a reviewer would: docker compose down -v, ./mvnw spring-boot:run, GET → POST (204) → GET with the documented curl commands, results match the README table, /swagger-ui/index.html and /v3/api-docs return 200. Stop your instance and reset the DB afterwards.
git diff upstream/main -- README.md shows only the pointer line and the ## Solution section.
No placeholders left anywhere outside the verbatim prompts: grep -rn "❓\|FILL IN\|to fill in\|TODO" --exclude-dir=.git --exclude-dir=prompts . returns nothing.
Every relative link and anchor in README.md, ASSUMPTIONS.md, AI_USAGE.md, PLAN.md, HANDOFF.md, AGENTS.md resolves (script).
Every assumption in ASSUMPTIONS.md marked "Pinned by" names a test that exists and asserts it.
change-reviewer run on the final state; report findings, what you fixed, what you deliberately left.
Finishing
Save this prompt verbatim in docs/ai/prompts/09-final-review.md with a "Follow-ups" section; add row 09 to the prompts index.
HANDOFF.md: current state "ready to submit", new decisions (D1, D2 superseding 14, ASSUMPTIONS/AI_USAGE files), task log row. PLAN.md §10: step 9 done.
Propose atomic commits (Conventional Commits), e.g.:
docs: add assumptions file
docs: move ai workflow doc to AI_USAGE.md (rename only)
docs: cover updated submission checklist in AI_USAGE.md
docs(ai): add rules that stop recorded agent mistakes from recurring
docs: justify interest assumptions in code comments
docs: point readme to assumptions and ai usage
docs: correct plan claim about adding an interest plan
docs: record final review in plan and handoff
docs(ai): add final review prompt plus fix: / refactor: commits for anything I approve from the review. And a PR description following .github/pull_request_template.md. Do not commit or push.
In your final reply only (not in the repo): (1) a submission checklist mapping every README requirement and every Submission Instructions bullet to the file/test that satisfies it, with ✅ / ⚠️; (2) anything still needing my input; (3) a short English email to the recruiter (5–8 lines): repo link, where to start (README → Solution), Swagger steps in two lines, links to ASSUMPTIONS.md and AI_USAGE.md.

## Follow-ups

The merge was found missing at the start (`fix/final-review` pointed at `main`, no `upstream` remote), and the D5 facts were still `<<FILL IN>>`. The agent stopped and asked. The human then ran the merge and sent the D5 facts in a later message, which are used as written in `AI_USAGE.md` §1, §6 and §8: Claude Opus 5.5 in Claude Code for every step and in claude.ai; IntelliJ IDEA; the Claude Code CLI in the IntelliJ terminal, default permission mode (step 8 in auto mode); the repo clean-up done by the human with commands suggested in claude.ai; PRs #1/#2 implemented by Claude Code from prompts drafted in claude.ai, which are "not saved in the repo"; a Claude Pro subscription, no API spend, tokens not tracked; an Opus-class model for planning, refactoring and review, a faster one for mechanical edits and docs.

The merge resolution also dropped the step 8 `> **Solution:**` pointer line. It was re-added in the new form, so `git diff upstream/main -- README.md` shows only the pointer line and `## Solution`.

Checks (all run in this step):
- **Literal values:** grepping `0\.01|0\.03|0\.05|/ ?12|setScale` in `src/test` matches only `isEqualTo(100.01)`. No test gap, no tests added.
- **Pre-refactor run:** `git archive 727db79` into a scratch dir, then `./mvnw -B test -Dtest=TimeDepositCalculatorTest` there: 20 tests, 0 failures. The calculator at `727db79` is identical to upstream's.
- **Refactor diff:** `git diff --numstat 727db79 f4e404b` of the calculator test shows `40 0`, and nothing has changed since. `TimeDeposit.kt` is identical to upstream.
- **Mutants** (on a scratch copy of HEAD, never in the repo), each failing the calculator test:
  - `HALF_EVEN`: case 18 fails.
  - `days >= 30`: basic and student on day 30 fail.
  - premium `>= 45`: day 45 fails.
  - student `<= 366`: day 366 and the list test fail.
  - `balance * (0.01 / 12)`: case 13 and the list test fail.
  - The first scripted run of the last mutant did not apply, because the grep pattern was wrong; it was re-run by hand.
- **Embedded prompts:** 01 and 03–06 in `AI_USAGE.md` are byte-identical to the files above "Follow-ups" (checked with `cmp`).
- **Build and walkthrough:**
  - `./mvnw -B verify` is green: 44 tests.
  - Port 8080 was held by the older app instance from 14:10 again, so the walkthrough used `--server.port=8081`.
  - After `docker compose down -v`, GET → POST (`HTTP/1.1 204`) → GET gave 1000.00, 1000.83, 1000.00, 1004.17, 1002.50, 1000.00, 1000.00, 18.01, which matches the README table.
  - `/swagger-ui/index.html` and `/v3/api-docs` both returned 200. The agent's own instance was then stopped and the DB reset.
- **Links:** a Node script checked 83 relative links and anchors in the reviewer-facing docs. All resolve, and a deliberately broken anchor was reported.
- **Placeholder grep:** it matches only `AI_USAGE.md` line 194, the "(to fill in)" inside the embedded verbatim prompt 01 (plus the gitignored `target/` jar).
- **Rules:** a literal-value rule was drafted for `AGENTS.md` and removed again, because it maps to no recorded correction.

Decision 14 was briefly prefixed with "(Superseded by decision 28.)" and reverted right away, because the brief forbids editing it.

change-reviewer (full solution plus pending change): no blockers. `./mvnw -B verify` is green (44 tests), with no compiler or deprecation warnings.
- Fixed should-fix 1: two `AGENTS.md` testing bullets had been merged onto one line.
- Fixed should-fix 2: the `AGENTS.md` handoff protocol still sent assumptions to `HANDOFF.md`. It now points to `ASSUMPTIONS.md`, which was also added to the read-before-coding list.
- Fixed should-fix 3: the step 9 task-log row was missing.
- Fixed should-fix 4: correction 4.3 now says prompt 06 dictated the "one trigger at a time" assumption. The agent's mistake was not re-examining it when POST went public.
- Fixed nits: a blank line in the change-reviewer, the HANDOFF mapping "10 → A11", decision 31 now says "per recorded correction", and the prompt count in `AI_USAGE.md` §3.
- Left: A3 (compounding) is not pinned by a test. A literal test (basic 1,000,000.00, two calls: compound 1001667.36 vs simple 1001666.66) would need a new test, which the brief says to ask about first.
- Left: the Mockito self-attach JVM warning. The fix is a Surefire `argLine` change in `pom.xml`, which is out of scope.
- Left: pre-existing style nits in `JdbcTimeDepositRepositoryTest` (a long line, companion object placement) and a 122-character comment line in `JdbcTimeDepositRepository`.

After this report, the human asked to remove comments from the code. Asked for the scope, they chose "all comments in `src/main`". Tests keep theirs, except two in `TimeDepositApiTest`, which the human removed.
- Removed: the six `// ASSUMPTIONS.md A<n>` lines added in this step; the KDoc on `UpdateAllBalancesService` and on `TimeDepositRepository.findBatchAfter`; the `FOR UPDATE` and `valueOf` explanations in `JdbcTimeDepositRepository`; the transaction note in `UpdateAllBalancesService`; the DTO note in `TimeDepositResponse`; the row notes in the seed. The seed is a repeatable migration, so Flyway simply re-applies it, which is harmless with `ON CONFLICT DO NOTHING`.
- Held back: the two column comments in `V1__create_time_deposit_tables.sql`. Flyway's checksum covers comment lines, so editing that applied migration would fail startup with "Migration checksum mismatch" on any existing database. This was raised with the human (HANDOFF open question 1).
- Docs updated: HANDOFF decision 32 (supersedes 28), and `ASSUMPTIONS.md`, the README Assumptions summary, `AI_USAGE.md`, `AGENTS.md`, the change-reviewer and PLAN §1, which now state that production code has no comments and `ASSUMPTIONS.md` carries the justification.

Second review, after the commits above. The human asked "make final review of whole solution from PLAN.md". The agent reviewed the whole solution and ran the change-reviewer over all of it. There were no blockers. There were 3 should-fix items: no test pinned that a batch's read, calculation and write share one transaction; the docs claimed production code has no comments while the `V1` migration keeps two; and the PLAN §10 step 9 row denied the `refactor:` commit. The human answered: "add the test, option a, apply item 3 and nits". The changes:
- Added `UpdateAllBalancesServiceTransactionTest`. The mutant `run { … }` in place of `transactions.execute { … }` fails it, and the code was restored by hand.
- Kept the `V1` comments, reworded every "no comments" claim with that exception, and closed open question 1 (HANDOFF decision 33).
- Renamed the repository rounding test, marked decisions 14, 21 and 27 as superseded, and fixed the PLAN wording.
- `./mvnw -B verify` is green with 45 tests. A second change-reviewer pass found no blockers. Its should-fix (`AGENTS.md:63`) and its wording nits were applied.
