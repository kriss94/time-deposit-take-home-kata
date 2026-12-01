package org.ikigaidigital.domain.interest

import org.ikigaidigital.TimeDeposit

interface InterestPolicy {
    val planType: String

    /** Raw, unrounded interest for one month; rounding is applied by the calculator. Must not modify the deposit. */
    fun monthlyInterest(deposit: TimeDeposit): Double
}
