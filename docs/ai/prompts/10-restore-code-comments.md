Task: restore code comments – supersede HANDOFF decision 32. Short task, hard deadline: finish within 45 minutes. 

Why: README says "make logical assumptions and justify them in code comments". ASSUMPTIONS.md stays the full list; the code gets short pointers to it.

Do:
1. Keep the restored comments. Fix stale references in them: "HANDOFF assumption 15" → "ASSUMPTIONS.md A18". Check every restored comment against the current code.
2. Add one-line comments that cite an assumption ID only where that assumption is applied, for example `// ASSUMPTIONS.md A7: no interest up to day 30`:
   - NoInterestPeriod (A7)
   - PremiumInterestPolicy threshold (A8)
   - StudentInterestPolicy threshold (A9, A6)
   - the unknown-plan fallback in TimeDepositCalculator (A11)
   - the rounding line in TimeDepositCalculator (A13)
   - the write rounding in JdbcTimeDepositRepository (A14), next to the restored valueOf comment
   Before writing each one, check the ID and title in ASSUMPTIONS.md. Nothing else in src.
3. Docs: replace every "no comments in production code" statement with the new rule – "comments only for non-obvious decisions; assumptions are commented with their ASSUMPTIONS.md ID". Files: AGENTS.md (Workflow and Code style), README.md (Solution → Assumptions sentence), ASSUMPTIONS.md (intro), PLAN.md (traceability row), the step 9 row in AI_USAGE.md (do not edit the verbatim prompt blocks), and HANDOFF.md as new decision 34, superseding 32. Do not edit decision 32 itself; update its supersede note only if one exists.
4. Verify:
   - `git diff main -- src` changes only comment lines. Prove it with a grep that prints every added or removed line that is not a comment; the output must be empty.
   - `./mvnw -B verify` green; report the test count.
   - The link and anchor check passes.
   - `grep -rn "no comments" --exclude-dir=.git --exclude-dir=prompts .` returns nothing that contradicts the new rule.
   - Run change-reviewer.
5. Save this prompt verbatim as docs/ai/prompts/10-restore-code-comments.md with Follow-ups, and add it to the prompts index.

Propose commits, and do not commit or push:
- revert: restore explanatory comments in production code
- docs: reference assumption ids next to the rules they apply
- docs: record decision to keep code comments
- docs(ai): add restore code comments prompt
Also propose a PR description following the template.

## Follow-ups

Before this prompt the human ran `git revert --no-commit 22acd95` (via the agent), which restored the comments removed under decision 32.

- **Out-of-list file:** `.claude/agents/change-reviewer.md` also said "production code carries no comments (HANDOFF decision 32)". It was updated to the new rule, because the reviewer would otherwise flag the restored comments as blockers and the `no comments` grep would still show a contradiction.
- **Decision 32:** it has no supersede note, so it was left untouched. The "superseded by decision 32" notes in decisions 21 and 27 now add "restored by decision 34".
- **change-reviewer:** no blockers, `./mvnw -B verify` green (45 tests). Applied: status notes on decisions 14 ("then 34") and 28 ("restored by decision 34"), 34 says it restores 28, task-log row gained the verify result. Left: the restored `UpdateAllBalancesService` KDoc and `FOR UPDATE` comment explain A19 without citing it, and the seed row notes explain A7–A13 without IDs, because the brief allows only the six listed pointers in `src`. Noted for the PR: the repeatable seed gets a new Flyway checksum, so an existing local database re-runs it once (harmless: `ON CONFLICT DO NOTHING`).
