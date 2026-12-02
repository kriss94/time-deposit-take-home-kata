package org.ikigaidigital.adapter.persistence

import org.assertj.core.api.Assertions.assertThat
import org.ikigaidigital.TestcontainersConfiguration
import org.ikigaidigital.TimeDeposit
import org.ikigaidigital.domain.TimeDepositWithWithdrawals
import org.ikigaidigital.domain.Withdrawal
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DataAccessException
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.transaction.support.TransactionTemplate
import java.math.BigDecimal
import java.sql.SQLException
import java.time.LocalDate
import java.util.concurrent.CompletableFuture

@SpringBootTest(properties = ["spring.flyway.locations=classpath:db/migration"])
@Import(TestcontainersConfiguration::class)
class JdbcTimeDepositRepositoryTest @Autowired constructor(
    private val repository: JdbcTimeDepositRepository,
    private val jdbcClient: JdbcClient,
    private val transactions: TransactionTemplate,
) {

    @BeforeEach
    fun cleanDatabase() {
        jdbcClient.sql("TRUNCATE withdrawals, time_deposits RESTART IDENTITY").update()
    }

    @Test
    fun `findBatchAfter returns deposits after lastId in id order up to the limit`() {
        insertDeposit(20, "basic", 31, "1000.00")
        insertDeposit(3, "student", 365, "10.10")
        insertDeposit(8, "premium", 46, "18.00")
        insertDeposit(7, "gold", 100, "1.00")

        assertThat(repository.findBatchAfter(Int.MIN_VALUE, 2)).containsExactly(
            TimeDeposit(id = 3, planType = "student", balance = 10.1, days = 365),
            TimeDeposit(id = 7, planType = "gold", balance = 1.0, days = 100),
        )
        assertThat(repository.findBatchAfter(7, 10).map { it.id }).containsExactly(8, 20)
        assertThat(repository.findBatchAfter(20, 10)).isEmpty()
    }

    // Two overlapping update-all runs must not both read the same old balance (lost month of interest).
    @Test
    fun `findBatchAfter locks the deposits of the batch against concurrent writes until its transaction ends`() {
        insertDeposit(1, "basic", 31, "1000.00")
        insertDeposit(2, "basic", 31, "1000.00")

        val writes = transactions.execute {
            repository.findBatchAfter(Int.MIN_VALUE, 1)
            listOf(1, 2).associateWith { id -> CompletableFuture.supplyAsync { concurrentWriteFailure(id) }.get() }
        }

        assertThat(writes).isEqualTo(mapOf(1 to LOCK_NOT_AVAILABLE, 2 to null))
    }

    // Pins the stored value, not the adapter's setScale: NUMERIC(15,2) itself rounds half away from zero on write.
    @Test
    fun `updateBalances stores only the balance, as a two-decimal value`() {
        insertDeposit(1, "premium", 46, "10.10")
        insertDeposit(2, "basic", 31, "500.00")
        insertWithdrawal(1, 1, "5.00", "2026-11-20")

        repository.updateBalances(
            listOf(TimeDeposit(id = 1, planType = "basic", balance = 10.139999999999999, days = 999)),
        )

        val deposits = jdbcClient.sql("SELECT id, plan_type, days, balance FROM time_deposits ORDER BY id")
            .query { rs, _ ->
                listOf(rs.getInt("id"), rs.getString("plan_type"), rs.getInt("days"), rs.getBigDecimal("balance"))
            }
            .list()
        assertThat(deposits).containsExactly(
            listOf(1, "premium", 46, BigDecimal("10.14")),
            listOf(2, "basic", 31, BigDecimal("500.00")),
        )
        val withdrawals = jdbcClient.sql("SELECT id, time_deposit_id, amount, date FROM withdrawals")
            .query { rs, _ ->
                listOf(rs.getInt("id"), rs.getInt("time_deposit_id"), rs.getBigDecimal("amount"), rs.getObject("date", LocalDate::class.java))
            }
            .list()
        assertThat(withdrawals).containsExactly(listOf(1, 1, BigDecimal("5.00"), LocalDate.parse("2026-11-20")))
    }

    @Test
    fun `updateBalances with no deposits changes nothing`() {
        insertDeposit(1, "basic", 31, "500.00")

        repository.updateBalances(emptyList())

        assertThat(repository.findBatchAfter(Int.MIN_VALUE, 10))
            .containsExactly(TimeDeposit(id = 1, planType = "basic", balance = 500.0, days = 31))
    }

    @Test
    fun `findAllWithWithdrawals groups withdrawals per deposit in id order and gives an empty list when none`() {
        insertDeposit(20, "premium", 46, "1000.00")
        insertDeposit(3, "basic", 31, "500.00")
        insertDeposit(7, "gold", 100, "1.00")
        insertWithdrawal(5, 3, "20.00", "2026-11-02")
        insertWithdrawal(4, 20, "250.00", "2026-11-20")
        insertWithdrawal(2, 3, "100.00", "2026-10-15")

        assertThat(repository.findAllWithWithdrawals()).containsExactly(
            TimeDepositWithWithdrawals(
                id = 3,
                planType = "basic",
                balance = BigDecimal("500.00"),
                days = 31,
                withdrawals = listOf(
                    Withdrawal(id = 2, amount = BigDecimal("100.00"), date = LocalDate.parse("2026-10-15")),
                    Withdrawal(id = 5, amount = BigDecimal("20.00"), date = LocalDate.parse("2026-11-02")),
                ),
            ),
            TimeDepositWithWithdrawals(
                id = 7,
                planType = "gold",
                balance = BigDecimal("1.00"),
                days = 100,
                withdrawals = emptyList(),
            ),
            TimeDepositWithWithdrawals(
                id = 20,
                planType = "premium",
                balance = BigDecimal("1000.00"),
                days = 46,
                withdrawals = listOf(
                    Withdrawal(id = 4, amount = BigDecimal("250.00"), date = LocalDate.parse("2026-11-20")),
                ),
            ),
        )
    }

    // Runs on another thread, so in its own transaction; returns the SQL state of the failure, or null on success.
    private fun concurrentWriteFailure(id: Int): String? = try {
        transactions.execute {
            jdbcClient.sql("SET LOCAL lock_timeout = '200ms'").update()
            jdbcClient.sql("UPDATE time_deposits SET balance = 0 WHERE id = ?").param(id).update()
        }
        null
    } catch (e: DataAccessException) {
        (e.cause as? SQLException)?.sqlState
    }

    private companion object {
        // PostgreSQL lock_not_available; Spring 7.1 leaves it uncategorized, so the SQL state is checked instead.
        const val LOCK_NOT_AVAILABLE = "55P03"
    }

    private fun insertDeposit(id: Int, planType: String, days: Int, balance: String) {
        jdbcClient.sql("INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (?, ?, ?, ?)")
            .params(id, planType, days, BigDecimal(balance))
            .update()
    }

    private fun insertWithdrawal(id: Int, depositId: Int, amount: String, date: String) {
        jdbcClient.sql("INSERT INTO withdrawals (id, time_deposit_id, amount, date) VALUES (?, ?, ?, ?)")
            .params(id, depositId, BigDecimal(amount), LocalDate.parse(date))
            .update()
    }
}
