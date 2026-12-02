package org.ikigaidigital.application

import org.ikigaidigital.TimeDeposit
import org.ikigaidigital.domain.TimeDepositWithWithdrawals

interface TimeDepositRepository {
    fun findBatchAfter(lastId: Int, limit: Int): List<TimeDeposit>

    fun updateBalances(deposits: List<TimeDeposit>)

    fun findAllWithWithdrawals(): List<TimeDepositWithWithdrawals>
}
