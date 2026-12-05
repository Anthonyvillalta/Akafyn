package com.finanza.account.controller

import com.finanza.account.dto.AccountDto
import com.finanza.account.dto.AccountsSummaryDto
import com.finanza.account.dto.CreateAccountRequest
import com.finanza.account.dto.UpdateAccountRequest
import com.finanza.account.service.AccountService
import com.finanza.common.idempotency.IdempotencyService
import com.finanza.common.response.ApiResponse
import com.finanza.common.response.PageResponse
import com.finanza.recurring.service.RecurringAutoExecutionService
import com.finanza.security.SecurityUtils
import com.finanza.transaction.dto.TransactionDto
import com.finanza.transaction.service.TransactionService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/accounts")
@Tag(name = "Accounts", description = "Gestión de cuentas financieras independientes del usuario")
class AccountController(
    private val accountService: AccountService,
    private val transactionService: TransactionService,
    private val idempotencyService: IdempotencyService,
    private val recurringAutoExecutionService: RecurringAutoExecutionService
) {

    @GetMapping
    @Operation(summary = "Listar cuentas financieras del usuario con saldo consolidado")
    fun listAccounts(
        @RequestParam(defaultValue = "false") includeInactive: Boolean
    ): ApiResponse<AccountsSummaryDto> {
        val userId = SecurityUtils.currentUserId()
        recurringAutoExecutionService.processDueForUser(userId)
        return ApiResponse.ok(
            accountService.listAccounts(userId, includeInactive),
            "Cuentas financieras obtenidas"
        )
    }

    @PostMapping
    @Operation(summary = "Crear una cuenta financiera")
    fun createAccount(
        @Valid @RequestBody request: CreateAccountRequest,
        @RequestHeader(value = "Idempotency-Key", required = false) idempotencyKey: String?,
        httpRequest: HttpServletRequest
    ): ResponseEntity<ApiResponse<AccountDto>> {
        val userId = SecurityUtils.currentUserId()
        return idempotencyService.execute(
            userId = userId,
            idempotencyKey = idempotencyKey,
            endpoint = "POST:/api/v1/accounts",
            requestPayload = request,
            responseType = AccountDto::class.java,
            successStatus = HttpStatus.CREATED
        ) {
            val created = accountService.createAccount(
                userId = userId,
                request = request,
                ipAddress = extractIp(httpRequest),
                userAgent = httpRequest.getHeader("User-Agent")
            )
            ApiResponse.ok(created, "Cuenta creada correctamente")
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar detalle de cuenta financiera")
    fun getAccount(@PathVariable id: Long): ApiResponse<AccountDto> =
        ApiResponse.ok(accountService.getAccount(SecurityUtils.currentUserId(), id), "Cuenta obtenida")

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar cuenta financiera")
    fun updateAccount(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateAccountRequest,
        httpRequest: HttpServletRequest
    ): ApiResponse<AccountDto> = ApiResponse.ok(
        accountService.updateAccount(
            userId = SecurityUtils.currentUserId(),
            accountId = id,
            request = request,
            ipAddress = extractIp(httpRequest),
            userAgent = httpRequest.getHeader("User-Agent")
        ),
        "Cuenta actualizada correctamente"
    )

    @DeleteMapping("/{id}")
    @Operation(summary = "Desactivar cuenta financiera (preserva historial)")
    fun deleteAccount(@PathVariable id: Long, httpRequest: HttpServletRequest): ApiResponse<AccountDto> =
        ApiResponse.ok(
            accountService.deactivateAccount(
                userId = SecurityUtils.currentUserId(),
                accountId = id,
                ipAddress = extractIp(httpRequest),
                userAgent = httpRequest.getHeader("User-Agent")
            ),
            "Cuenta desactivada correctamente"
        )

    @PatchMapping("/{id}/deactivate")
    @Operation(summary = "Desactivar cuenta financiera")
    fun deactivateAccount(@PathVariable id: Long, httpRequest: HttpServletRequest): ApiResponse<AccountDto> =
        deleteAccount(id, httpRequest)

    @PatchMapping("/{id}/activate")
    @Operation(summary = "Reactivar cuenta financiera")
    fun activateAccount(@PathVariable id: Long, httpRequest: HttpServletRequest): ApiResponse<AccountDto> =
        ApiResponse.ok(
            accountService.activateAccount(
                userId = SecurityUtils.currentUserId(),
                accountId = id,
                ipAddress = extractIp(httpRequest),
                userAgent = httpRequest.getHeader("User-Agent")
            ),
            "Cuenta activada correctamente"
        )

    @GetMapping("/{id}/transactions")
    @Operation(summary = "Consultar movimientos filtrados por cuenta")
    fun listAccountTransactions(
        @PathVariable id: Long,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ApiResponse<PageResponse<TransactionDto>> {
        val userId = SecurityUtils.currentUserId()
        accountService.getAccount(userId, id) // Valida pertenencia de la cuenta
        val result = transactionService.listTransactions(
            userId = userId,
            accountId = id,
            categoryId = null,
            typeCodes = null,
            paymentMethodId = null,
            status = null,
            from = null,
            to = null,
            search = null,
            page = page,
            size = size,
            sortBy = "transactionDate",
            sortDir = "DESC"
        )
        return ApiResponse.ok(result, "Movimientos de la cuenta obtenidos")
    }

    private fun extractIp(request: HttpServletRequest): String? {
        val forwarded = request.getHeader("X-Forwarded-For")
        return if (!forwarded.isNullOrBlank()) forwarded.split(",").first().trim() else request.remoteAddr
    }
}
