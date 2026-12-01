package org.ikigaidigital.domain.interest

import org.ikigaidigital.TimeDeposit

class PremiumInterestPolicy : InterestPolicy {
    override val planType = "premium"

    // 30-day rule is redundant here (days > 45 covers it); kept because README applies it to all existing plans.
    override fun monthlyInterest(deposit: TimeDeposit): Double =
        if (NoInterestPeriod.isOver(deposit) && deposit.days > 45) deposit.balance * 0.05 / 12 else 0.0
}
