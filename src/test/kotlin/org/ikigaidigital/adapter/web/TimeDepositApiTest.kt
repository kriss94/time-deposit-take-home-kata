package org.ikigaidigital.adapter.web

import org.ikigaidigital.TestcontainersConfiguration
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.context.jdbc.Sql
import org.springframework.test.context.jdbc.SqlMergeMode
import org.springframework.test.web.servlet.client.RestTestClient
import java.math.BigDecimal

// The response body is compared as raw text: a JSON parser would read 1000.00 and 1000.0 as the same number.
@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(TestcontainersConfiguration::class)
@Sql(statements = ["TRUNCATE withdrawals, time_deposits RESTART IDENTITY"])
@SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
class TimeDepositApiTest @Autowired constructor(
    @LocalServerPort port: Int,
    private val jdbcClient: JdbcClient,
) {
    private val client = RestTestClient.bindToServer().baseUrl("http://localhost:$port").build()

    @Test
    fun `GET returns an empty list when there are no deposits`() {
        assertListedDeposits("[]")
    }

    @Test
    @Sql(SAMPLE_DATA)
    fun `GET lists every deposit in id order with its withdrawals, two-decimal money and ISO dates`() {
        assertListedDeposits(
            """
            [
              {"id":1,"planType":"basic","balance":1000.00,"days":30,"withdrawals":[]},
              {"id":2,"planType":"basic","balance":1000.00,"days":31,"withdrawals":[
                {"id":1,"amount":100.00,"date":"2026-10-15"},
                {"id":2,"amount":50.00,"date":"2026-11-02"}]},
              {"id":3,"planType":"premium","balance":1000.00,"days":45,"withdrawals":[]},
              {"id":4,"planType":"premium","balance":1000.00,"days":46,"withdrawals":[
                {"id":3,"amount":250.00,"date":"2026-11-20"}]},
              {"id":5,"planType":"student","balance":1000.00,"days":365,"withdrawals":[]},
              {"id":6,"planType":"student","balance":1000.00,"days":366,"withdrawals":[]},
              {"id":7,"planType":"gold","balance":1000.00,"days":100,"withdrawals":[]},
              {"id":8,"planType":"basic","balance":18.00,"days":31,"withdrawals":[]}
            ]
            """,
        )
    }

    @Test
    @Sql(SAMPLE_DATA)
    fun `POST applies one month of interest to every deposit by its plan and changes nothing but the balance`() {
        updateAllBalances()

        assertListedDeposits(
            """
            [
              {"id":1,"planType":"basic","balance":1000.00,"days":30,"withdrawals":[]},
              {"id":2,"planType":"basic","balance":1000.83,"days":31,"withdrawals":[
                {"id":1,"amount":100.00,"date":"2026-10-15"},
                {"id":2,"amount":50.00,"date":"2026-11-02"}]},
              {"id":3,"planType":"premium","balance":1000.00,"days":45,"withdrawals":[]},
              {"id":4,"planType":"premium","balance":1004.17,"days":46,"withdrawals":[
                {"id":3,"amount":250.00,"date":"2026-11-20"}]},
              {"id":5,"planType":"student","balance":1002.50,"days":365,"withdrawals":[]},
              {"id":6,"planType":"student","balance":1000.00,"days":366,"withdrawals":[]},
              {"id":7,"planType":"gold","balance":1000.00,"days":100,"withdrawals":[]},
              {"id":8,"planType":"basic","balance":18.01,"days":31,"withdrawals":[]}
            ]
            """,
        )
    }

    // Not idempotent by design (HANDOFF assumption 15): each call is one more month.
    @Test
    fun `every POST applies one more month of interest`() {
        jdbcClient.sql("INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (1, 'basic', 31, ?)")
            .param(BigDecimal("1000.00"))
            .update()

        updateAllBalances()
        updateAllBalances()

        // The calculator alone gives 1001.6600000000001; the stored balance has two decimal places.
        assertListedDeposits("""[{"id":1,"planType":"basic","balance":1001.66,"days":31,"withdrawals":[]}]""")
    }

    private fun updateAllBalances() {
        client.post().uri("/time-deposits/balance-updates").exchange()
            .expectStatus().isNoContent
            .expectBody().isEmpty()
    }

    private fun assertListedDeposits(expectedJson: String) {
        client.get().uri("/time-deposits").exchange()
            .expectStatus().isOk
            .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
            .expectBody(String::class.java).isEqualTo(expectedJson.lines().joinToString("") { it.trim() })
    }

    private companion object {
        // The seed Flyway loads for the local run, so the test sees exactly the data a reviewer sees in Swagger UI.
        const val SAMPLE_DATA = "classpath:db/seed/R__seed_sample_data.sql"
    }
}
