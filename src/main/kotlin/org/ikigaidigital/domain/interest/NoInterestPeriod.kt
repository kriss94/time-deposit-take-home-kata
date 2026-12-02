package org.ikigaidigital.domain.interest

import org.ikigaidigital.TimeDeposit

object NoInterestPeriod {
    // ASSUMPTIONS.md A7: no interest for the first 30 days
    fun isOver(deposit: TimeDeposit): Boolean = deposit.days > 30
}
