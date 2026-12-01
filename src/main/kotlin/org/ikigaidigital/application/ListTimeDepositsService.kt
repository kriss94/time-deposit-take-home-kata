package org.ikigaidigital.application

import org.ikigaidigital.domain.TimeDepositWithWithdrawals
import org.springframework.stereotype.Service

@Service
class ListTimeDepositsService(private val repository: TimeDepositRepository) {

    fun listAll(): List<TimeDepositWithWithdrawals> = repository.findAllWithWithdrawals()
}
