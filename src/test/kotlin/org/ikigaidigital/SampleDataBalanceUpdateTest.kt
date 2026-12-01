package org.ikigaidigital

import org.assertj.core.api.Assertions.assertThat
import org.ikigaidigital.application.UpdateAllBalancesService
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.annotation.DirtiesContext
import java.math.BigDecimal

// Own context (unique property) so no other test touches the seed first; dirtied so the updated balances never leak.
@SpringBootTest(properties = ["time-deposit.balance-update.batch-size=3"])
@Import(TestcontainersConfiguration::class)
@DirtiesContext
class SampleDataBalanceUpdateTest @Autowired constructor(
    private val service: UpdateAllBalancesService,
    private val jdbcClient: JdbcClient,
) {

    @Test
    fun `one update of the sample data applies one month of interest by each plan's rules`() {
        assertThat(count("time_deposits")).isEqualTo(8)
        assertThat(count("withdrawals")).isEqualTo(3)

        service.updateAll()

        val balances = jdbcClient.sql("SELECT id, balance FROM time_deposits ORDER BY id")
            .query { rs, _ -> rs.getInt("id") to rs.getBigDecimal("balance") }
            .list()
        assertThat(balances).containsExactly(
            1 to BigDecimal("1000.00"),
            2 to BigDecimal("1000.83"),
            3 to BigDecimal("1000.00"),
            4 to BigDecimal("1004.17"),
            5 to BigDecimal("1002.50"),
            6 to BigDecimal("1000.00"),
            7 to BigDecimal("1000.00"),
            8 to BigDecimal("18.01"),
        )
    }

    private fun count(table: String): Int =
        jdbcClient.sql("SELECT count(*) FROM $table").query(Int::class.java).single()
}
