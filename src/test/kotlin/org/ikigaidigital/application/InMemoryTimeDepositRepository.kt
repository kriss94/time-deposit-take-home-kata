package org.ikigaidigital.application

import org.ikigaidigital.TimeDeposit
import org.ikigaidigital.domain.TimeDepositWithWithdrawals
import java.util.TreeMap

/**
 * Hands out and stores copies: the calculator mutates deposits in place, so returning the stored objects
 * would let a service that never calls [updateBalances] look as if it had saved its changes.
 */
class InMemoryTimeDepositRepository(deposits: List<TimeDeposit>) : TimeDepositRepository {
    private val stored = TreeMap(deposits.associate { it.id to it.copy() })

    fun findAll(): List<TimeDeposit> = stored.values.map { it.copy() }

    override fun findBatchAfter(lastId: Int, limit: Int): List<TimeDeposit> =
        stored.tailMap(lastId, false).values.take(limit).map { it.copy() }

    override fun updateBalances(deposits: List<TimeDeposit>) {
        for (deposit in deposits) {
            stored[deposit.id] = stored.getValue(deposit.id).copy(balance = deposit.balance)
        }
    }

    override fun findAllWithWithdrawals(): List<TimeDepositWithWithdrawals> =
        throw UnsupportedOperationException(
            "Not implemented: ListTimeDepositsService only delegates and is covered by TimeDepositApiTest",
        )
}
