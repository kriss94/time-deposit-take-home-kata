package org.ikigaidigital.domain.interest

import org.ikigaidigital.TimeDeposit

// No interest for the first 30 days: day 31 is the first earning day (legacy `days > 30`).
object NoInterestPeriod {
    fun isOver(deposit: TimeDeposit): Boolean = deposit.days > 30
}
