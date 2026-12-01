package org.ikigaidigital.application

import org.ikigaidigital.TimeDepositCalculator
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionOperations

/**
 * Applies one month of interest to every deposit, in keyset batches with one transaction per batch.
 * Known limitation: a failure mid-run leaves earlier batches updated (a re-run applies their interest again).
 * Overlapping runs are safe: the batch read locks its rows, so each run applies one month on top of the other.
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
            // Read, calculate and write must share this transaction: it holds the batch's row locks.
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
