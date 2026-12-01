package org.ikigaidigital.domain

import java.math.BigDecimal

data class TimeDepositWithWithdrawals(
    val id: Int,
    val planType: String,
    val balance: BigDecimal,
    val days: Int,
    val withdrawals: List<Withdrawal>,
)
