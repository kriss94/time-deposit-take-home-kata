package org.ikigaidigital.config

import org.assertj.core.api.Assertions.assertThat
import org.ikigaidigital.TimeDepositCalculator
import org.ikigaidigital.domain.interest.InterestPolicy
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner

class InterestPolicyConfigurationTest {

    private val contextRunner = ApplicationContextRunner().withUserConfiguration(InterestPolicyConfiguration::class.java)

    @Test
    fun `scan registers exactly the basic, student and premium policies and one calculator`() {
        contextRunner.run { context ->
            assertThat(context.getBeansOfType(InterestPolicy::class.java).values.map { it.planType })
                .containsExactlyInAnyOrder("basic", "student", "premium")
            assertThat(context).hasSingleBean(TimeDepositCalculator::class.java)
        }
    }
}
