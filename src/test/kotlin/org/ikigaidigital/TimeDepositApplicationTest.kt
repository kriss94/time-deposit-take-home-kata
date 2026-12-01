package org.ikigaidigital

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import

@SpringBootTest
@Import(TestcontainersConfiguration::class)
class TimeDepositApplicationTest {

    @Test
    fun applicationContextStarts() {
        // Fails if the Spring application context cannot be bootstrapped.
    }
}
