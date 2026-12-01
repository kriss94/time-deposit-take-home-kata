package org.ikigaidigital.domain.interest

import org.ikigaidigital.TimeDeposit

class BasicInterestPolicy : InterestPolicy {
    override val planType = "basic"

    override fun monthlyInterest(deposit: TimeDeposit): Double =
        if (NoInterestPeriod.isOver(deposit)) deposit.balance * 0.01 / 12 else 0.0
}
