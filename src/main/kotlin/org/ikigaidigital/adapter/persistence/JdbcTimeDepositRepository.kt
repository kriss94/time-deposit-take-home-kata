package org.ikigaidigital.adapter.persistence

import org.ikigaidigital.TimeDeposit
import org.ikigaidigital.application.TimeDepositRepository
import org.ikigaidigital.domain.TimeDepositWithWithdrawals
import org.ikigaidigital.domain.Withdrawal
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

@Repository
class JdbcTimeDepositRepository(private val jdbcClient: JdbcClient) : TimeDepositRepository {

    // FOR UPDATE: a concurrent update-all run waits for this batch to commit and then reads the new balance,
    // so two overlapping runs apply two months instead of losing one.
    override fun findBatchAfter(lastId: Int, limit: Int): List<TimeDeposit> =
        jdbcClient
            .sql("SELECT id, plan_type, days, balance FROM time_deposits WHERE id > ? ORDER BY id LIMIT ? FOR UPDATE")
            .params(lastId, limit)
            .query { rs, _ ->
                TimeDeposit(
                    id = rs.getInt("id"),
                    planType = rs.getString("plan_type"),
                    balance = rs.getBigDecimal("balance").toDouble(),
                    days = rs.getInt("days"),
                )
            }
            .list()

    override fun updateBalances(deposits: List<TimeDeposit>) {
        val batch = jdbcClient.sql("UPDATE time_deposits SET balance = ? WHERE id = ?").batch()
        for (deposit in deposits) {
            // ASSUMPTIONS.md A14: money is stored with exactly two decimals
            // valueOf takes the Double's shortest decimal form, so drift like 10.139999999999999 stores as 10.14;
            // the domain keeps BigDecimal(double) because the legacy interest rounding depends on the exact binary value.
            batch.entry(listOf(BigDecimal.valueOf(deposit.balance).setScale(2, RoundingMode.HALF_UP), deposit.id))
        }
        batch.update()
    }

    override fun findAllWithWithdrawals(): List<TimeDepositWithWithdrawals> {
        val withdrawalsByDepositId = jdbcClient
            .sql("SELECT id, time_deposit_id, amount, date FROM withdrawals ORDER BY time_deposit_id, id")
            .query { rs, _ ->
                rs.getInt("time_deposit_id") to Withdrawal(
                    id = rs.getInt("id"),
                    amount = rs.getBigDecimal("amount"),
                    date = rs.getObject("date", LocalDate::class.java),
                )
            }
            .list()
            .groupBy({ it.first }, { it.second })

        return jdbcClient.sql("SELECT id, plan_type, days, balance FROM time_deposits ORDER BY id")
            .query { rs, _ ->
                val id = rs.getInt("id")
                TimeDepositWithWithdrawals(
                    id = id,
                    planType = rs.getString("plan_type"),
                    balance = rs.getBigDecimal("balance"),
                    days = rs.getInt("days"),
                    withdrawals = withdrawalsByDepositId[id].orEmpty(),
                )
            }
            .list()
    }
}
