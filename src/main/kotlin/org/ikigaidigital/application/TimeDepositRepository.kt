package org.ikigaidigital.application

import org.ikigaidigital.TimeDeposit
import org.ikigaidigital.domain.TimeDepositWithWithdrawals

interface TimeDepositRepository {
    /** Up to [limit] deposits with id > [lastId] in id order, locked until the caller's transaction ends. */
    fun findBatchAfter(lastId: Int, limit: Int): List<TimeDeposit>

    fun updateBalances(deposits: List<TimeDeposit>)

    fun findAllWithWithdrawals(): List<TimeDepositWithWithdrawals>
}
