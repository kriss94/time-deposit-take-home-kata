package org.ikigaidigital.application

import org.assertj.core.api.Assertions.assertThat
import org.ikigaidigital.TestcontainersConfiguration
import org.ikigaidigital.TimeDeposit
import org.ikigaidigital.TimeDepositCalculator
import org.ikigaidigital.adapter.persistence.JdbcTimeDepositRepository
import org.ikigaidigital.domain.interest.InterestPolicy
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
import java.util.concurrent.CompletableFuture

// Same configuration as JdbcTimeDepositRepositoryTest, so both share one cached context and container.
@SpringBootTest(properties = ["spring.flyway.locations=classpath:db/migration"])
@Import(TestcontainersConfiguration::class)
class UpdateAllBalancesServiceTransactionTest @Autowired constructor(
    private val repository: JdbcTimeDepositRepository,
    private val jdbcClient: JdbcClient,
    private val transactions: TransactionTemplate,
) {

    @BeforeEach
    fun cleanDatabase() {
        jdbcClient.sql("TRUNCATE withdrawals, time_deposits RESTART IDENTITY").update()
    }

    // FOR UPDATE only prevents a lost month while the batch's read, calculation and write share one transaction:
    // in autocommit the row lock ends with the SELECT, and an overlapping run could read the old balance.
    @Test
    fun `a batch stays locked against overlapping runs while its interest is calculated`() {
        jdbcClient.sql("INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (?, 'basic', 31, ?)")
            .params(1, BigDecimal("1000.00")).update()
        jdbcClient.sql("INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (?, 'basic', 31, ?)")
            .params(2, BigDecimal("1000.00")).update()
        val writesDuringCalculation = mutableMapOf<Int, String?>()
        val probe = object : InterestPolicy {
            override val planType = "basic"
            override fun monthlyInterest(deposit: TimeDeposit): Double {
                writesDuringCalculation[deposit.id] = CompletableFuture.supplyAsync { concurrentWriteFailure(deposit.id) }.get()
                return 0.0
            }
        }

        UpdateAllBalancesService(repository, TimeDepositCalculator(listOf(probe)), transactions, batchSize = 10).updateAll()

        assertThat(writesDuringCalculation).isEqualTo(mapOf(1 to LOCK_NOT_AVAILABLE, 2 to LOCK_NOT_AVAILABLE))
    }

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
        const val LOCK_NOT_AVAILABLE = "55P03"
    }
}
