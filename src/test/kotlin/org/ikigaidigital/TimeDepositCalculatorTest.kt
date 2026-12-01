package org.ikigaidigital

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.ikigaidigital.domain.interest.InterestPolicy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class TimeDepositCalculatorTest {

    private val calculator = TimeDepositCalculator()

    @ParameterizedTest
    @CsvSource(
        useHeadersInDisplayName = true,
        textBlock = """plan,    days, balance, expected
                       basic,     30, 1000.00, 1000.0
                       student,   30, 1000.00, 1000.0
                       premium,   30, 1000.00, 1000.0"""
    )
    fun `no plan earns interest in the first 30 days`(plan: String, days: Int, balance: Double, expected: Double) {
        assertBalanceAfterOneUpdate(plan, days, balance, expected)
    }

    @ParameterizedTest
    @CsvSource(
        useHeadersInDisplayName = true,
        textBlock = """plan,    days, balance, expected
                       basic,     31, 1000.00, 1000.83"""
    )
    fun `basic earns 1 percent a year from day 31`(plan: String, days: Int, balance: Double, expected: Double) {
        assertBalanceAfterOneUpdate(plan, days, balance, expected)
    }

    @ParameterizedTest
    @CsvSource(
        useHeadersInDisplayName = true,
        textBlock = """plan,    days, balance, expected
                       student,   31, 1000.00, 1002.5
                       student,  365, 1000.00, 1002.5"""
    )
    fun `student earns 3 percent a year from day 31 up to and including day 365`(
        plan: String,
        days: Int,
        balance: Double,
        expected: Double,
    ) {
        assertBalanceAfterOneUpdate(plan, days, balance, expected)
    }

    @ParameterizedTest
    @CsvSource(
        useHeadersInDisplayName = true,
        textBlock = """plan,    days, balance, expected
                       student,  366, 1000.00, 1000.0"""
    )
    fun `student earns no interest from day 366`(plan: String, days: Int, balance: Double, expected: Double) {
        assertBalanceAfterOneUpdate(plan, days, balance, expected)
    }

    @ParameterizedTest
    @CsvSource(
        useHeadersInDisplayName = true,
        textBlock = """plan,    days, balance, expected
                       premium,   31, 1000.00, 1000.0
                       premium,   45, 1000.00, 1000.0"""
    )
    fun `premium earns no interest on days 31 to 45`(plan: String, days: Int, balance: Double, expected: Double) {
        assertBalanceAfterOneUpdate(plan, days, balance, expected)
    }

    @ParameterizedTest
    @CsvSource(
        useHeadersInDisplayName = true,
        textBlock = """plan,    days, balance, expected
                       premium,   46, 1000.00, 1004.17"""
    )
    fun `premium earns 5 percent a year from day 46`(plan: String, days: Int, balance: Double, expected: Double) {
        assertBalanceAfterOneUpdate(plan, days, balance, expected)
    }

    @ParameterizedTest
    @CsvSource(
        useHeadersInDisplayName = true,
        textBlock = """plan,    days, balance, expected
                       gold,     100, 1000.00, 1000.0
                       Basic,    100, 1000.00, 1000.0"""
    )
    fun `unknown or differently cased plan type earns no interest`(
        plan: String,
        days: Int,
        balance: Double,
        expected: Double,
    ) {
        assertBalanceAfterOneUpdate(plan, days, balance, expected)
    }

    @ParameterizedTest
    @CsvSource(
        useHeadersInDisplayName = true,
        textBlock = """plan,    days, balance, expected,           rule
                       basic,     31,   18.00, 18.01,              pure BigDecimal would give 18.02
                       student,   31,    6.00, 6.01,               pure BigDecimal would give 6.02
                       premium,   46,   18.00, 18.07,              pure BigDecimal would give 18.08
                       premium,   46,   10.10, 10.139999999999999, balance itself is not rounded
                       basic,     31,  150.00, 150.13,             exact tie 0.125 rounds half-up (half-even: 150.12)"""
    )
    fun `interest is rounded to cents from the legacy Double result and the balance is not rounded`(
        plan: String,
        days: Int,
        balance: Double,
        expected: Double,
        rule: String,
    ) {
        assertBalanceAfterOneUpdate(plan, days, balance, expected, rule)
    }

    @Test
    fun `original placeholder case - basic on day 45 earns 1 percent a year on a large balance`() {
        assertBalanceAfterOneUpdate("basic", 45, 1234567.00, 1235595.81)
    }

    // Distinct balances so that interest leaking between elements or applied to the wrong element is caught.
    @Test
    fun `every deposit in the list is updated by its own plan in one call and only its balance changes`() {
        val deposits = listOf(
            TimeDeposit(1, "basic", 18.00, 31),
            TimeDeposit(2, "student", 1000.00, 366),
            TimeDeposit(3, "premium", 18.00, 46),
            TimeDeposit(4, "gold", 150.00, 100),
            TimeDeposit(5, "student", 6.00, 365),
        )

        calculator.updateBalance(deposits)

        assertThat(deposits).containsExactly(
            TimeDeposit(1, "basic", 18.01, 31),
            TimeDeposit(2, "student", 1000.0, 366),
            TimeDeposit(3, "premium", 18.07, 46),
            TimeDeposit(4, "gold", 150.0, 100),
            TimeDeposit(5, "student", 6.01, 365),
        )
    }

    @Test
    fun `calling update twice applies interest twice`() {
        val deposit = TimeDeposit(1, "basic", 1000.00, 31)

        calculator.updateBalance(listOf(deposit))
        assertThat(deposit.balance).isEqualTo(1000.83)

        calculator.updateBalance(listOf(deposit))
        assertThat(deposit.balance).isEqualTo(1001.6600000000001)
    }

    @Test
    fun `a custom policy is applied to its plan type and its raw interest is rounded to cents by the calculator`() {
        val corporate = object : InterestPolicy {
            override val planType = "corporate"
            override fun monthlyInterest(deposit: TimeDeposit) = 0.005
        }
        val deposit = TimeDeposit(1, "corporate", 100.00, 10)

        TimeDepositCalculator(listOf(corporate)).updateBalance(listOf(deposit))

        assertThat(deposit.balance).isEqualTo(100.01)
    }

    // "basic" on purpose: a custom list replaces the legacy policies instead of being merged with them.
    @Test
    fun `a plan type without a registered policy earns no interest when custom policies are passed`() {
        val corporate = object : InterestPolicy {
            override val planType = "corporate"
            override fun monthlyInterest(deposit: TimeDeposit) = 7.5
        }
        val deposit = TimeDeposit(1, "basic", 1000.00, 31)

        TimeDepositCalculator(listOf(corporate)).updateBalance(listOf(deposit))

        assertThat(deposit.balance).isEqualTo(1000.0)
    }

    @Test
    fun `two policies for the same plan type are rejected`() {
        fun corporatePaying(amount: Double) = object : InterestPolicy {
            override val planType = "corporate"
            override fun monthlyInterest(deposit: TimeDeposit) = amount
        }

        assertThatThrownBy { TimeDepositCalculator(listOf(corporatePaying(1.0), corporatePaying(2.0))) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("'corporate'")
    }

    private fun assertBalanceAfterOneUpdate(
        plan: String,
        days: Int,
        balance: Double,
        expected: Double,
        rule: String = "",
    ) {
        val deposit = TimeDeposit(1, plan, balance, days)

        calculator.updateBalance(listOf(deposit))

        // Exact equality, no tolerance: these tests pin the legacy Double arithmetic to the last bit.
        assertThat(deposit.balance).describedAs(rule).isEqualTo(expected)
    }
}
