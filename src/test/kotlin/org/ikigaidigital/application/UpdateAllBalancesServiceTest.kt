package org.ikigaidigital.application

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.ikigaidigital.TimeDeposit
import org.ikigaidigital.TimeDepositCalculator
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.transaction.support.TransactionOperations

@Timeout(10)
class UpdateAllBalancesServiceTest {

    private val nonContiguousIds = listOf(3, 7, 8, 20)

    @ParameterizedTest(name = "batch size {0}")
    @ValueSource(ints = [2, 3, 4, 5])
    fun `every deposit gets exactly one month of interest whatever the batch size`(batchSize: Int) {
        val repository = InMemoryTimeDepositRepository(nonContiguousIds.map { basicDeposit(it) })

        service(repository, batchSize).updateAll()

        assertThat(repository.findAll()).containsExactlyElementsOf(
            nonContiguousIds.map { basicDeposit(it, balance = 1000.83) },
        )
    }

    @Test
    fun `updating with no deposits finishes and stores nothing`() {
        val repository = InMemoryTimeDepositRepository(emptyList())

        service(repository, batchSize = 2).updateAll()

        assertThat(repository.findAll()).isEmpty()
    }

    @Test
    fun `fake repository persists balances only through updateBalances`() {
        val repository = InMemoryTimeDepositRepository(listOf(basicDeposit(3)))

        repository.findBatchAfter(Int.MIN_VALUE, 10).single().balance = 0.0

        assertThat(repository.findAll().single().balance).isEqualTo(1000.0)
    }

    @Test
    fun `batch size must be positive`() {
        assertThatThrownBy { service(InMemoryTimeDepositRepository(emptyList()), batchSize = 0) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("was 0")
    }

    private fun service(repository: TimeDepositRepository, batchSize: Int) =
        UpdateAllBalancesService(repository, TimeDepositCalculator(), TransactionOperations.withoutTransaction(), batchSize)

    private fun basicDeposit(id: Int, balance: Double = 1000.0) =
        TimeDeposit(id = id, planType = "basic", balance = balance, days = 31)
}
