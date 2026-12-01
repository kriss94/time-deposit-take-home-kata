package org.ikigaidigital.config

import org.ikigaidigital.TimeDepositCalculator
import org.ikigaidigital.domain.interest.InterestPolicy
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.FilterType

@Configuration(proxyBeanMethods = false)
@ComponentScan(
    basePackageClasses = [InterestPolicy::class],
    useDefaultFilters = false,
    includeFilters = [ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = [InterestPolicy::class])],
)
class InterestPolicyConfiguration {

    @Bean
    fun timeDepositCalculator(policies: List<InterestPolicy>): TimeDepositCalculator = TimeDepositCalculator(policies)
}
