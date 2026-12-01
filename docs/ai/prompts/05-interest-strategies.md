Task: implement step 5 of PLAN.md – refactor TimeDepositCalculator so that each plan's interest rule lives in its own InterestPolicy, and a new plan can be added without changing existing code. This is a behaviour-preserving refactor: the characterization tests from step 4 are the safety net and must pass without any change to their existing cases.

This step is pure domain work. No Spring annotations, no config package, no InterestPolicyConfiguration – per the delivery plan the Spring wiring arrives with step 6.

Files you may change: TimeDepositCalculator.kt, new files in org.ikigaidigital.domain.interest, TimeDepositCalculatorTest.kt (append new tests only), HANDOFF.md, docs/ai/prompts/05-interest-strategies.md (this prompt, verbatim). TimeDeposit.kt must have an empty diff.

Read before you start
AGENTS.md, HANDOFF.md, and in PLAN.md: the step 5 section (interface, package layout, registration, shared 30-day rule, unknown plan, rounding, policy expressions, extensibility), the related decisions, and the test strategy.
TimeDepositCalculator, TimeDeposit, TimeDepositCalculatorTest.
Run ./mvnw -B verify first and confirm the characterization tests are green on this branch before touching anything.
Design (as agreed in PLAN.md)
InterestPolicy with val planType: String and fun monthlyInterest(deposit: TimeDeposit): Double – returns the raw, unrounded interest.
BasicInterestPolicy, StudentInterestPolicy, PremiumInterestPolicy in org.ikigaidigital.domain.interest.
NoInterestPeriod – the shared "no interest for the first 30 days" rule. It is a small helper (e.g. an object with one function), not an InterestPolicy implementation – otherwise the filtered component scan in step 6 would register it as a policy.
TimeDepositCalculator(policies: List<InterestPolicy> = legacyPolicies()):
builds a planType → policy map; duplicate plan types are rejected with require and a clear message (not associateBy, which silently drops duplicates),
unknown plan type → 0.0 interest; matching stays exact and case-sensitive,
rounding stays in the calculator, shared by all plans: BigDecimal(x).setScale(2, RoundingMode.HALF_UP).toDouble() – the BigDecimal(Double) constructor, not BigDecimal.valueOf,
updateBalance keeps its exact signature and still mutates balance in place; days is never touched,
the public no-arg constructor must keep working (Kotlin emits it because the only parameter has a default) – no @JvmOverloads.
legacyPolicies() returns the three existing policies; the root → domain.interest dependency it introduces is the accepted cycle documented in PLAN.md.
Decision on the open premium observation

PLAN.md leaves open how NoInterestPeriod applies to premium, whose own threshold days > 45 already excludes days 1–45. Decision: all three existing policies call NoInterestPeriod, and premium additionally keeps its own days > 45 condition. Reason: the README states the 30-day rule for all existing plans, so each policy states it explicitly instead of relying on premium's threshold happening to cover it. Add a one-line comment in PremiumInterestPolicy saying the 30-day rule is redundant for premium today and kept deliberately. Record this as a decision in HANDOFF.md and update the observation in PLAN.md.

Floating-point trap – read carefully

The legacy results depend on the exact order of Double operations. Move each expression verbatim: balance * 0.01 / 12, balance * 0.03 / 12, balance * 0.05 / 12. Do not precompute a monthly rate (0.01 / 12), do not reorder to balance / 12 * 0.01, do not switch to BigDecimal arithmetic. Named constants are fine only if the evaluation order stays identical (e.g. balance * ANNUAL_RATE / MONTHS_PER_YEAR). Cases #13–#16 in the characterization tests will catch a mistake here – if one fails, fix the expression, never the test.

How to work

Small, reversible steps, running TimeDepositCalculatorTest after each:

Introduce InterestPolicy, NoInterestPeriod and the calculator constructor with the map, still delegating nothing.
Move one plan at a time into its policy and route the calculator to it; run the tests after each plan.
Remove the old branching from the calculator once all three are moved – no dead code, no commented-out code.

Put the assumptions as short code comments where they live (per README): 30-day rule (day 31 is the first earning day) in NoInterestPeriod, student year = 365 days in StudentInterestPolicy, unknown plan = 0% in the calculator. One line each, no essays.

New tests (append to TimeDepositCalculatorTest, pure unit, no Spring)

Test doubles are anonymous object : InterestPolicy expressions inside the test method – no named test classes (see PLAN.md on the component scan).

A custom policy passed to the constructor is applied to its plan type (e.g. a corporate plan earning a fixed amount).
The calculator rounds the custom policy's raw interest with the legacy rounding (e.g. raw 0.005 → 0.01 added to the balance) – this pins that rounding is central, not per policy.
A plan type with no registered policy still earns 0% when a custom list is passed.
Duplicate plan types in the list are rejected (assert the exception type and that the message names the duplicated plan type).

Do not add separate per-policy test classes for basic/student/premium – their boundaries are already pinned through the calculator by the characterization tests; duplicating them adds nothing.

Definition of done
Existing characterization test methods and their cases are unchanged (git diff main -- src/test shows only added tests) and green.
git diff main -- src/main/kotlin/org/ikigaidigital/TimeDeposit.kt is empty; updateBalance signature unchanged.
domain.interest has no Spring, JDBC or web imports.
Adding a new plan requires only a new policy file (plus its test) – confirm by reading the extensibility section of PLAN.md against the final code and adjust PLAN.md if anything differs.
Finishing the task

Follow the end-of-task checklist in AGENTS.md:

./mvnw -B verify – green.
HANDOFF.md: current state, next step (feat/persistence), the premium/NoInterestPeriod decision, any new assumptions, task log row. If the step 4 results (confirmed assumptions, discrepancies, mutation check) are missing from HANDOFF.md, tell me before you start rather than reconstructing them.
Save this prompt verbatim in docs/ai/prompts/05-interest-strategies.md (same format as 03 and 04), with a "Follow-ups" section.
Run the change-reviewer subagent; report its findings, what you fixed and what you deliberately left.
Propose atomic commits (Conventional Commits), following PLAN.md:
refactor: extract interest policy per plan type
test: cover registering a custom interest policy
docs: record interest policy decisions in plan and handoff
docs(ai): add interest strategies prompt
plus a PR description following .github/pull_request_template.md. Do not commit or push.

## Follow-ups

The step 4 results were already in HANDOFF.md: confirmed assumptions, the mutation check (decision 11) and the task log. The "no discrepancies" result is recorded only in the 04 prompt's follow-ups, so nothing was reconstructed.

PLAN.md had no explicit "premium observation" entry. The decision was added to the 30-day-rule bullet in PLAN.md §4. The same section's "Adding a plan" list was reformatted: the test-double note had split the numbered list. A line was added saying a new plan reaches production through the scanned list (step 6), while `legacyPolicies()` stays the fixed legacy set.

The calculator was refactored in the order the prompt asked for, with `TimeDepositCalculatorTest` run after each step: skeleton, then basic, then student. One deviation: premium was extracted and the legacy branching removed in a single step, with the tests run after it.

Mutation checks, each restored by hand:
- precomputing the basic rate `balance * (0.01 / 12)` failed case 13 and the list test,
- dropping the calculator's rounding failed the new central-rounding test (and the characterization tests),
- disabling the duplicate check failed the new duplicate test.

HANDOFF.md assumptions 1 and 4 pointed at `TimeDepositCalculator.kt` line numbers that the refactor removed; they now point at the policies and the calculator's map. The step 4 task log row got its PR number (#5).

change-reviewer: no blockers or should-fix items. All four nits were fixed: the custom-rounding test name no longer claims "half-up" (0.005 is not a binary tie, and case 18 already pins `HALF_UP`), the HANDOFF mutant wording now matches what was run, the PLAN.md §9 extensibility row lists all four tests, and the premium comment fits within 120 characters.

`/code-review`: no bugs, three nits, all applied at the human's request. The `InterestPolicy` KDoc now says a policy must not modify the deposit. HANDOFF.md asks step 6 to test that the scanned policy list is exactly basic/student/premium, so it cannot drift from `legacyPolicies()`. The "custom policy applied" test was merged into the rounding test (the 0.005 → 100.01 case fails on both defects), per the AGENTS.md "no duplicates" rule, leaving 3 extensibility tests instead of the 4 the prompt listed.

After the PR was opened, the human asked to remove every comment this step had added (the four assumption comments, the `InterestPolicy` KDoc and the test comment explaining `basic`). This reverses the prompt's instruction to put the assumptions in code comments. They now live only in HANDOFF.md (decision 14) and PLAN.md; the PLAN.md §1 traceability row was updated to match.
