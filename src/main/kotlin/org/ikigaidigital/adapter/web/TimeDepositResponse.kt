package org.ikigaidigital.adapter.web

import io.swagger.v3.oas.annotations.media.Schema
import org.ikigaidigital.domain.TimeDepositWithWithdrawals
import org.ikigaidigital.domain.Withdrawal
import java.math.BigDecimal
import java.time.LocalDate

// Separate from the read model even though the fields match: this is the README's HTTP contract.
data class TimeDepositResponse(
    @field:Schema(example = "2")
    val id: Int,
    @field:Schema(example = "basic")
    val planType: String,
    @field:Schema(description = "Always two decimal places", example = "1000.83")
    val balance: BigDecimal,
    @field:Schema(example = "31")
    val days: Int,
    @field:Schema(description = "Ordered by id; empty when the deposit has none")
    val withdrawals: List<WithdrawalResponse>,
)

data class WithdrawalResponse(
    @field:Schema(example = "1")
    val id: Int,
    @field:Schema(description = "Always two decimal places", example = "99.99")
    val amount: BigDecimal,
    @field:Schema(example = "2026-10-15")
    val date: LocalDate,
)

fun TimeDepositWithWithdrawals.toResponse() = TimeDepositResponse(
    id = id,
    planType = planType,
    balance = balance,
    days = days,
    withdrawals = withdrawals.map { it.toResponse() },
)

fun Withdrawal.toResponse() = WithdrawalResponse(id = id, amount = amount, date = date)
