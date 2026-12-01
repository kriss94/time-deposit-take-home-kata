package org.ikigaidigital.domain.interest

import org.ikigaidigital.TimeDeposit

object NoInterestPeriod {
    fun isOver(deposit: TimeDeposit): Boolean = deposit.days > 30
}
