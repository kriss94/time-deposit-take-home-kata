package org.ikigaidigital

import org.ikigaidigital.domain.interest.BasicInterestPolicy
import org.ikigaidigital.domain.interest.InterestPolicy
import org.ikigaidigital.domain.interest.PremiumInterestPolicy
import org.ikigaidigital.domain.interest.StudentInterestPolicy
import java.math.BigDecimal
import java.math.RoundingMode

class TimeDepositCalculator(policies: List<InterestPolicy> = legacyPolicies()) {
    private val policiesByPlanType: Map<String, InterestPolicy> = buildMap {
        for (policy in policies) {
            require(put(policy.planType, policy) == null) {
                "Duplicate interest policy for plan type '${policy.planType}'"
            }
        }
    }

    fun updateBalance(xs: List<TimeDeposit>) {
        for (deposit in xs) {
            // ASSUMPTIONS.md A11: an unknown or differently cased plan type earns 0%
            val interest = policiesByPlanType[deposit.planType]?.monthlyInterest(deposit) ?: 0.0
            // ASSUMPTIONS.md A13: legacy rounding is reproduced exactly
            deposit.balance += BigDecimal(interest).setScale(2, RoundingMode.HALF_UP).toDouble()
        }
    }
}

private fun legacyPolicies(): List<InterestPolicy> =
    listOf(BasicInterestPolicy(), StudentInterestPolicy(), PremiumInterestPolicy())
