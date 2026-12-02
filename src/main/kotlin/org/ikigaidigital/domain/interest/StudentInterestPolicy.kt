package org.ikigaidigital.domain.interest

import org.ikigaidigital.TimeDeposit

class StudentInterestPolicy : InterestPolicy {
    override val planType = "student"

    // ASSUMPTIONS.md A9, A6: student stops after 1 year of 365 days
    override fun monthlyInterest(deposit: TimeDeposit): Double =
        if (NoInterestPeriod.isOver(deposit) && deposit.days < 366) deposit.balance * 0.03 / 12 else 0.0
}
