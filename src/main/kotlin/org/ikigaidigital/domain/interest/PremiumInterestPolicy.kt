package org.ikigaidigital.domain.interest

import org.ikigaidigital.TimeDeposit

class PremiumInterestPolicy : InterestPolicy {
    override val planType = "premium"

    // ASSUMPTIONS.md A8: premium starts after 45 days
    override fun monthlyInterest(deposit: TimeDeposit): Double =
        if (NoInterestPeriod.isOver(deposit) && deposit.days > 45) deposit.balance * 0.05 / 12 else 0.0
}
