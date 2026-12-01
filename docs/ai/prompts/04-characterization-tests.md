Task: implement step 4 of PLAN.md – characterization tests that pin the current behaviour of TimeDepositCalculator.updateBalance before any refactoring. Production code must not change in this step: git diff main -- src/main must be empty at the end. The only files you change are: the calculator test class, PLAN.md (only if a documented expected value turns out to be wrong), HANDOFF.md, and docs/ai/prompts/04-characterization-tests.md (this prompt, verbatim).

Read before you start
AGENTS.md, HANDOFF.md, and in PLAN.md: "Legacy behaviour" (the case table and additional cases), "Test strategy", "Delivery plan" (step 4), and the decision on the role of TimeDepositCalculator.
TimeDeposit, TimeDepositCalculator, and the existing placeholder test.
What to build
Replace the placeholder test with TimeDepositCalculatorTest in the root package org.ikigaidigital (same location as the current test). It is a pure unit test: the no-arg TimeDepositCalculator() constructor, no Spring context, no mocks.
Cover every case in the PLAN.md table (#1–#17) with parameterised tests grouped by rule, not one giant table and not 17 copy-pasted methods. Suggested grouping (adjust if a clearer one emerges):
no interest in the first 30 days (all plans, day 30),
basic from day 31,
student from day 31 up to and including day 365, none from day 366,
premium none on days 31 and 45, interest from day 46,
unknown plan and case-sensitive plan type get 0%,
legacy Double rounding and the unrounded balance (#13–#16),
the original placeholder case (#17).
Add the additional cases from PLAN.md as separate, plainly named tests:
a list with several plans is updated element by element in one call,
calling the method twice applies interest twice (1000.83, then 1001.6600000000001),
days is unchanged after the call.
Readability – the tests are documentation of the legacy rules and I will walk through them in the live coding session:
Use JUnit 5 @ParameterizedTest with @CsvSource (text block) so each group reads like a table; give each invocation a display name with plan, day and the rule it pins.
Use what spring-boot-starter-test already provides (JUnit 5, AssertJ). Do not add dependencies.
Test names describe behaviour ("student earns no interest from day 366"), not implementation.
A tiny private helper (e.g. build a one-element list, call updateBalance, return the balance) is fine; no test base classes or builders.
Assertion rules
Assert exact Double values with assertEquals/isEqualTo, no delta/offset. The point of these tests is to pin the legacy arithmetic to the last bit (e.g. 10.139999999999999). Add a one-line comment explaining why there is no tolerance.
Characterization means the current code is the truth. If a case from PLAN.md fails: do not change production code and do not silently change the expected value. Recompute the case by hand (Double expression → BigDecimal(double).setScale(2, HALF_UP) → add to balance), and if the table was wrong, fix the value in both the test and PLAN.md, then report each discrepancy to me with the explanation.
Pin observable behaviour only: resulting balance, unchanged days, unchanged id and planType. No assertions on internals.
Sanity check that the tests actually pin the rules

Before finishing, prove the boundary tests can fail: temporarily change one boundary in the legacy code (e.g. days > 30 → days >= 30, then the student upper bound), run the tests, confirm the expected tests fail, then restore the original line by hand. Do not use git checkout/restore (forbidden by AGENTS.md). Confirm git diff main -- src/main is empty afterwards and report which tests failed for each mutation.

Finishing the task

Follow the end-of-task checklist in AGENTS.md:

Run ./mvnw -B verify – green.
Branch coverage of updateBalance should be 100% (IDE runner, guide only – no coverage plugin in the build). If you cannot measure it, list which test covers each branch of each plan's condition instead.
HANDOFF.md: update current state and next step (feat/interest-strategies), mark the assumptions now confirmed by tests (interest formula, day boundaries 31/46/366, unknown plan 0%, case-sensitive plan types, legacy rounding, non-idempotent repeated calls) as "confirmed by TimeDepositCalculatorTest", add a task log row.
Save this prompt verbatim in docs/ai/prompts/04-characterization-tests.md (same format as 03), with a "Follow-ups" section for significant corrections made during the conversation.
Run the change-reviewer subagent; report its findings, what you fixed and what you deliberately left.
Propose atomic commits (Conventional Commits), e.g.:
test: pin legacy updateBalance behaviour with characterization tests
docs: record confirmed assumptions in handoff
docs(ai): add characterization tests prompt
plus a PR description following .github/pull_request_template.md. Do not commit or push.

## Follow-ups

All 17 PLAN.md cases passed against the untouched legacy code; no expected value needed correcting.

The mutation check showed that a `RoundingMode.HALF_UP` → `HALF_EVEN` mutant survived cases 1–17, because none of them lands on an exact binary tie. The agent proposed case 18 (basic 150.00, day 31: interest is exactly 0.125, HALF_UP → 150.13, HALF_EVEN/HALF_DOWN → 150.12). The human approved adding it to the rounding test group and to the PLAN.md §2 table, which goes beyond the original "PLAN.md only if a value is wrong" rule.

After a `/code-review` pass the human approved these fixes:
- The separate "id, plan type and days unchanged" test was folded into the multi-element list test, which already compares whole deposits.
- The list test now uses distinct balances (18.00 / 1000.00 / 18.00 / 150.00 / 6.00), so interest leaking between elements fails it.
- Wrapped signatures now have one parameter per line (Kotlin official style).
- The one-line "no tolerance" comment was restored.
