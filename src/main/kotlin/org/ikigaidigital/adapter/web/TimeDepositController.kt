package org.ikigaidigital.adapter.web

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.ikigaidigital.application.ListTimeDepositsService
import org.ikigaidigital.application.UpdateAllBalancesService
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/time-deposits")
@Tag(name = "Time deposits")
class TimeDepositController(
    private val listTimeDepositsService: ListTimeDepositsService,
    private val updateAllBalancesService: UpdateAllBalancesService,
) {

    @GetMapping(produces = [MediaType.APPLICATION_JSON_VALUE])
    @Operation(
        summary = "List all time deposits with their withdrawals",
        description = "Returns every time deposit ordered by id, each with all its withdrawals ordered by id.",
    )
    @ApiResponse(responseCode = "200", description = "All time deposits")
    fun listAll(): List<TimeDepositResponse> = listTimeDepositsService.listAll().map { it.toResponse() }

    @PostMapping("/balance-updates")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
        summary = "Apply one month of interest to all time deposits",
        description = "Not idempotent: every call applies one more month of interest. " +
            "Deposits are processed in batches, each batch in its own transaction. " +
            "Synchronous: the call returns when every batch is done; do not retry after a timeout, " +
            "as batches committed so far would get interest again. " +
            "Check the result with GET /time-deposits.",
    )
    @ApiResponse(responseCode = "204", description = "Interest applied to all time deposits")
    fun updateAllBalances() {
        updateAllBalancesService.updateAll()
    }
}
