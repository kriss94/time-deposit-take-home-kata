# Assumptions

Details the README leaves open, what we assumed and why. Where the README wording and the legacy `TimeDepositCalculator` differ, the legacy code wins: the README says it "is functioning correctly" and its behaviour must not change.

- IDs are stable. The README asks to justify assumptions in code comments. By the author's decision, the Kotlin production code has no comments, and this file is where every assumption is justified instead. The two column comments in the already applied `V1` migration stay, because editing it would change its Flyway checksum.
- **Pinned by** names the test that fails if the assumption stops holding. Test classes are in `src/test/kotlin/org/ikigaidigital/`.
- Decisions and rejected alternatives: [PLAN.md §8](PLAN.md#8-decisions) and [HANDOFF.md → Decisions](HANDOFF.md#decisions).

**How interest runs.** An earlier draft of the upstream README (commits `3c0acf8`, `2e8ccf3`, removed in `d1b8b96`) spelled out how interest runs. Each of its points is covered here:

| Draft statement | What this solution does | ID |
|---|---|---|
| The balance update runs once a month, 30 days apart. | One POST applies one month. The cadence is up to the caller; the app does not check dates. | [A2](#a2--one-run--one-month-the-caller-sets-the-cadence) |
| `days` is the age of the deposit on the day of the run. | `days` is read as given. The app never changes it. | [A4](#a4--days-is-the-deposits-age-maintained-outside-this-service) |
| At most 30 days of interest per calendar month, February included. | Each run adds exactly 1/12 of the annual rate, whatever the month's length. | [A5](#a5--length-of-a-month) |
| A year is 365 days. | 365 matters only as the student threshold. Interest is not counted per day. | [A6](#a6--length-of-a-year) |
| Each run adds rate ÷ 12, and only if the plan's day threshold is met. | Yes. A run on the threshold day adds a full month, with no pro-rating. | [A1](#a1--1-interest-is-a-yearly-rate-applied-as-112-per-run), [A10](#a10--no-pro-rating-at-the-thresholds) |

## Interest rules

### A1 — "1% interest" is a yearly rate, applied as 1/12 per run
- **Unclear:** the README lists "1% / 3% / 5% interest" under "calculate monthly interest", which could be read as a monthly rate.
- **Assumed:** these are annual rates. Each run adds `balance * rate / 12`.
- **Why:** this is exactly what the legacy code computes (`balance * 0.01 / 12`), and the code wins.
- **Pinned by:** `TimeDepositCalculatorTest` – `basic earns 1 percent a year from day 31` (1000.00 → 1000.83).

### A2 — One run = one month; the caller sets the cadence
- **Unclear:** how often "update all balances" runs and what one run stands for.
- **Assumed:** one `POST /time-deposits/balance-updates` is one `updateBalance` call, which adds one month of interest. It is meant to run once a month (e.g. a scheduler, about 30 days apart). The app has no clock and does not stop a second run in the same month.
- **Why:** `updateBalance` takes no date and applies one month per call. Enforcing the cadence would need a "last interest month" field, which the README does not ask for (see A18).
- **Pinned by:** `TimeDepositCalculatorTest` – `calling update twice applies interest twice`; `TimeDepositApiTest` – `every POST applies one more month of interest`.

### A3 — Interest compounds monthly on the current balance
- **Unclear:** whether interest is simple (on the original amount) or compound.
- **Assumed:** each run computes interest on the current balance, which already includes earlier interest. So interest compounds monthly.
- **Why:** the legacy code reads `balance` at the time of the call. No original amount is stored.
- **Pinned by:** not pinned on its own. At the sample amounts simple and compound interest round to the same cent (1000.83 → 1001.66 either way).

### A4 — `days` is the deposit's age, maintained outside this service
- **Unclear:** who keeps `days` up to date, and whether a run should advance it.
- **Assumed:** `days` is the deposit's age on the day of the run and is maintained outside this service. Neither the calculator nor update-all ever changes it.
- **Why:** legacy `updateBalance` does not change `days`, and the README asks only to update balances.
- **Consequence:** repeated POSTs never move a deposit across a threshold. A basic deposit on day 30 earns nothing however often POST is called.
- **Extension (a), opening date:** add an `opened_on` column in a new migration and compute `days` in `JdbcTimeDepositRepository` from a `Clock`. Write a repository test first: a fixed clock and a deposit opened 31 days earlier is read with `days = 31`.
- **Extension (b), add 30 per run:** have `UpdateAllBalancesService` write `days + 30` through `updateBalances`. Write a test in `UpdateAllBalancesServiceTest` first: a basic deposit on day 30 earns nothing on run 1 and earns interest on run 2.
- **Pinned by:** `TimeDepositApiTest` – `POST applies one month of interest to every deposit by its plan and changes nothing but the balance`; `TimeDepositCalculatorTest` – `every deposit in the list is updated by its own plan in one call and only its balance changes`.

### A5 — Length of a month
- **Unclear:** how much interest a 28-, 29- or 31-day month earns.
- **Assumed:** every run adds exactly 1/12 of the annual rate, so February and January earn the same. In effect every month counts as 30 days (30/360).
- **Why:** the legacy formula has no date input. With one run per month (A2), no calendar month gets more than one month of interest.
- **Pinned by:** follows from A1 and A2. The code has no date input to test.

### A6 — Length of a year
- **Unclear:** how many days "1 year" is in the student rule.
- **Assumed:** 365 days. A student deposit earns on day 365 and not from day 366. The year length does not affect the interest amount, because interest is not counted per day (A5).
- **Why:** the legacy condition is `days < 366`.
- **Pinned by:** `TimeDepositCalculatorTest` – `student earns 3 percent a year from day 31 up to and including day 365`, `student earns no interest from day 366`.

### A7 — No interest for the first 30 days
- **Unclear:** whether day 30 still earns nothing, and whether the rule binds future plans.
- **Assumed:** a deposit earns from day 31 (`days > 30`). The rule is applied by the three existing plans through `NoInterestPeriod`. A future plan may opt out, because the README says "for any **existing** plans".
- **Why:** the legacy condition is `days > 30` for every plan.
- **Pinned by:** `TimeDepositCalculatorTest` – `no plan earns interest in the first 30 days`, `basic earns 1 percent a year from day 31`.

### A8 — Premium starts after 45 days
- **Unclear:** "interest starts after 45 days": day 45 or day 46?
- **Assumed:** premium earns from day 46 (`days > 45`). Premium also checks the 30-day rule. That check is redundant today, but it states the rule for every existing plan (A7).
- **Why:** the legacy condition is `days > 45`.
- **Pinned by:** `TimeDepositCalculatorTest` – `premium earns no interest on days 31 to 45`, `premium earns 5 percent a year from day 46`.

### A9 — Student stops after 1 year
- **Unclear:** whether "no interest after 1 year" includes day 365.
- **Assumed:** student earns on days 31–365 and nothing from day 366 (A6).
- **Why:** the legacy condition is `days > 30 && days < 366`.
- **Pinned by:** `TimeDepositCalculatorTest` – the two student tests named in A6.

### A10 — No pro-rating at the thresholds
- **Unclear:** whether a run soon after a threshold earns a full month or only the days past the threshold.
- **Assumed:** a full month. Premium on day 46, basic on day 31 and student on day 365 each get rate ÷ 12. A run where the threshold is not met adds nothing.
- **Why:** the legacy code is all-or-nothing per run.
- **Pinned by:** `TimeDepositCalculatorTest` – `premium earns 5 percent a year from day 46` (1004.17), `student earns 3 percent a year from day 31 up to and including day 365` (1002.5 on day 365).

### A11 — Unknown or differently cased plan type earns 0%
- **Unclear:** what happens with a plan type that is not basic, student or premium, or that is `Basic` instead of `basic`.
- **Assumed:** the balance stays unchanged. Matching is exact and case-sensitive. The database accepts any plan type (no `CHECK`), so a new plan needs no migration.
- **Why:** the legacy `if / else if` chain falls through to zero interest.
- **Pinned by:** `TimeDepositCalculatorTest` – `unknown or differently cased plan type earns no interest`.

### A12 — Withdrawals do not affect interest
- **Unclear:** the README stores withdrawals but does not say how they relate to interest.
- **Assumed:** the stored `balance` is already net of withdrawals. Interest uses `balance` only, and update-all never reads withdrawals.
- **Why:** `TimeDeposit` has no withdrawals and `updateBalance` cannot see them.
- **Pinned by:** `TimeDepositApiTest` – `POST applies one month of interest to every deposit by its plan and changes nothing but the balance` (deposit 2 has two withdrawals and still goes from 1000.00 to 1000.83).

## Data and money

### A13 — Legacy rounding is reproduced exactly
- **Unclear:** "rounded to 2 decimal places" can mean several things: pure decimal arithmetic, a different operation order or a different rounding mode all give different cents.
- **Assumed:** the interest is computed in `Double` (`balance * rate / 12`, in this order). Then the exact binary value is rounded with `BigDecimal(double).setScale(2, HALF_UP)` and added to the balance. The balance itself is not rounded in memory. Example: basic 18.00 → 18.01 (pure decimal arithmetic would give 18.02).
- **Why:** this is the legacy arithmetic, and the results must stay identical to the cent.
- **Pinned by:** `TimeDepositCalculatorTest` – `interest is rounded to cents from the legacy Double result and the balance is not rounded` (includes the 0.125 tie that pins `HALF_UP`).

### A14 — Money is stored with exactly two decimals
- **Unclear:** the README says "Decimal" but gives no precision, while `TimeDeposit.balance` is a `Double`.
- **Assumed:** money columns are `NUMERIC(15,2)`. On write the adapter stores `BigDecimal.valueOf(balance).setScale(2, HALF_UP)`, so Double drift such as `10.139999999999999` is stored as `10.14` (the `NUMERIC(15,2)` column would round it the same way). On read it uses `getBigDecimal(...).toDouble()`. Fifteen significant digits round-trip exactly through `Double`. A larger balance fails the write instead of silently losing cents.
- **Why:** exact money in the database, with `Double` kept only on the legacy calculation path.
- **Pinned by:** `JdbcTimeDepositRepositoryTest` – `updateBalances stores only the balance, as a two-decimal value` (it pins the stored value, not which layer rounds it).

### A15 — Negative balances are not validated
- **Unclear:** whether a negative balance is valid.
- **Assumed:** it is accepted and earns negative interest, as in the legacy code.
- **Why:** the README says invalid input handling is not required, and adding a check would change `updateBalance`.
- **Pinned by:** not pinned (legacy behaviour, no new code).

### A16 — Physical names are snake_case
- **Unclear:** the README names tables and columns in camelCase (`timeDeposits`, `planType`).
- **Assumed:** those names are logical. The physical names are `time_deposits`, `plan_type`, `time_deposit_id`, and the JSON uses the README names.
- **Why:** unquoted snake_case is the PostgreSQL convention. camelCase would need quoting in every SQL statement.
- **Pinned by:** not pinned (the migration and the tests' SQL use these names).

### A17 — Sample data is seeded in every environment
- **Unclear:** how data gets into the database when only two endpoints are allowed and neither creates deposits.
- **Assumed:** Flyway loads `db/seed/R__seed_sample_data.sql` by default in every environment. A real deployment would enable it only in a local profile.
- **Why:** a reviewer must see data after `./mvnw spring-boot:run` without extra flags.
- **Pinned by:** `SampleDataBalanceUpdateTest` – `one update of the sample data applies one month of interest by each plan's rules` (default configuration, 8 deposits and 3 withdrawals loaded).

## API

### A18 — Update-all is a non-idempotent POST returning 204
- **Unclear:** method, path and response of "update the balances of all time deposits".
- **Assumed:** `POST /time-deposits/balance-updates` returns 204 with no body. It is not idempotent: two POSTs apply two months.
- **Why:** the operation changes state differently on every call, so PUT would promise something false. The result is visible through GET.
- **Pinned by:** `OpenApiContractTest` – `updating all balances takes no request body and answers 204 No Content`; `TimeDepositApiTest` – `every POST applies one more month of interest`.

### A19 — Partial failure and overlapping runs
- **Unclear:** what happens if a run fails halfway through, or if two runs overlap.
- **Assumed:** each batch commits on its own. After a mid-run failure, earlier batches keep their interest, and a re-run applies it again. Overlapping runs are not rejected: each batch read locks its rows (`FOR UPDATE`), so the second run waits and applies its month on top. No month is lost.
- **Why:** short transactions keep the update scalable. Rejecting a run would need error-to-HTTP mapping, which is out of scope.
- **Pinned by:** `JdbcTimeDepositRepositoryTest` – `findBatchAfter locks the deposits of the batch against concurrent writes until its transaction ends`; `UpdateAllBalancesServiceTransactionTest` – `a batch stays locked against overlapping runs while its interest is calculated` (a batch's read, calculation and write share one transaction). Partial failure is stated in the POST's OpenAPI description, not tested.

### A20 — `withdrawals` in GET is the full list
- **Unclear:** whether `withdrawals` in the GET schema is a list, a count or a sum.
- **Assumed:** the full list of `{id, amount, date}`, ordered by id, `[]` when there are none.
- **Why:** the README names the field after the `withdrawals` table. A count or a sum would be an aggregate the README never mentions.
- **Pinned by:** `TimeDepositApiTest` – `GET lists every deposit in id order with its withdrawals, two-decimal money and ISO dates`.

### A21 — Money has two decimals in JSON; dates are ISO
- **Unclear:** the JSON format of `balance`, `amount` and `date`.
- **Assumed:** money is a JSON number with exactly two decimals (`1000.00`). Dates are `yyyy-MM-dd` strings.
- **Why:** the value is `BigDecimal` from `NUMERIC(15,2)` all the way to Jackson, so there is no Double drift. ISO dates are unambiguous.
- **Pinned by:** `TimeDepositApiTest` – the GET test named in A20 (compares the raw body, so `1000.0` would fail).

### A22 — GET returns everything, without pagination
- **Unclear:** whether "retrieve all time deposits" allows paging.
- **Assumed:** one response with all deposits, loaded with two queries (no N+1).
- **Why:** the README says "all". Keyset query parameters would be the extension.
- **Pinned by:** not pinned.

### A23 — Swagger paths are tooling, not business endpoints
- **Unclear:** whether `/v3/api-docs` and `/swagger-ui/**` count towards "exactly two API endpoints".
- **Assumed:** they do not. The business API has exactly `GET /time-deposits` and `POST /time-deposits/balance-updates`.
- **Why:** the README itself asks for a Swagger contract.
- **Pinned by:** `OpenApiContractTest` – `the API exposes exactly two business endpoints - list deposits and update all balances`.

## Scope

### A24 — Invalid input and exceptions are not handled
- **Unclear:** what to do with bad data (negative balance, unknown plan) or failures.
- **Assumed:** no validation and no error mapping. Unknown plans earn 0% (A11), negative balances are accepted (A15), and other errors give Spring's default 500.
- **Why:** the README says "Handling invalid input or exceptions is not required."
- **Pinned by:** not pinned.
