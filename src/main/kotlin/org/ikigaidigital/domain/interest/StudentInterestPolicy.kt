package org.ikigaidigital.domain.interest

import org.ikigaidigital.TimeDeposit

class StudentInterestPolicy : InterestPolicy {
    override val planType = "student"

    // "No interest after 1 year": a year is 365 days, so day 366 is the first day without interest.
    override fun monthlyInterest(deposit: TimeDeposit): Double =
        if (NoInterestPeriod.isOver(deposit) && deposit.days < 366) deposit.balance * 0.03 / 12 else 0.0
}
