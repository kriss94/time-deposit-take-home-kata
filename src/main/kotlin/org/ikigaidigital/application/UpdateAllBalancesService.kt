package org.ikigaidigital.application

import org.ikigaidigital.TimeDepositCalculator
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionOperations

/**
 * Applies one month of interest to every deposit, in keyset batches with one transaction per batch.
 * Known limitations: a failure mid-run leaves earlier batches updated (a re-run applies their interest again),
 * and only one run at a time is assumed (e.g. a monthly scheduler).
 */
@Service
class UpdateAllBalancesService(
    private val repository: TimeDepositRepository,
    private val calculator: TimeDepositCalculator,
    private val transactions: TransactionOperations,
    @param:Value("\${time-deposit.balance-update.batch-size}") private val batchSize: Int,
) {
    init {
        require(batchSize > 0) { "Batch size must be positive, was $batchSize" }
    }

    fun updateAll() {
        var lastId = Int.MIN_VALUE
        do {
            val batch = transactions.execute {
                repository.findBatchAfter(lastId, batchSize).also {
                    calculator.updateBalance(it)
                    repository.updateBalances(it)
                }
            }
            batch.lastOrNull()?.let { lastId = it.id }
        } while (batch.size == batchSize)
    }
}
