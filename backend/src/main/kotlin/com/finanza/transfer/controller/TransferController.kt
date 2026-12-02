package com.finanza.transfer.controller

import com.finanza.common.idempotency.IdempotencyService
import com.finanza.common.response.ApiResponse
import com.finanza.common.response.PageResponse
import com.finanza.security.SecurityUtils
import com.finanza.transfer.dto.CreateTransferRequest
import com.finanza.transfer.dto.TransferDto
import com.finanza.transfer.dto.VoidTransferRequest
import com.finanza.transfer.service.TransferService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/transfers")
@Tag(name = "Transfers", description = "Transferencias atómicas entre cuentas propias")
class TransferController(
    private val transferService: TransferService,
    private val idempotencyService: IdempotencyService
) {

    @PostMapping
    @Operation(summary = "Ejecutar transferencia entre cuentas propias")
    fun createTransfer(
        @Valid @RequestBody request: CreateTransferRequest,
        @RequestHeader(value = "Idempotency-Key", required = false) idempotencyKey: String?,
        httpRequest: HttpServletRequest
    ): ResponseEntity<ApiResponse<TransferDto>> {
        val userId = SecurityUtils.currentUserId()
        return idempotencyService.execute(
            userId = userId,
            idempotencyKey = idempotencyKey,
            endpoint = "POST:/api/v1/transfers",
            requestPayload = request,
            responseType = TransferDto::class.java,
            successStatus = HttpStatus.CREATED
        ) {
            val dto = transferService.executeTransfer(
                userId = userId,
                request = request,
                ipAddress = extractIp(httpRequest),
                userAgent = httpRequest.getHeader("User-Agent")
            )
            ApiResponse.ok(dto, "Transferencia ejecutada correctamente")
        }
    }

    @GetMapping
    @Operation(summary = "Listar historial de transferencias")
    fun listTransfers(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ApiResponse<PageResponse<TransferDto>> = ApiResponse.ok(
        transferService.listTransfers(SecurityUtils.currentUserId(), page, size),
        "Transferencias obtenidas"
    )

    @GetMapping("/{id}")
    @Operation(summary = "Consultar detalle de transferencia")
    fun getTransfer(@PathVariable id: Long): ApiResponse<TransferDto> =
        ApiResponse.ok(transferService.getTransfer(SecurityUtils.currentUserId(), id), "Detalle de transferencia")

    @PostMapping("/{id}/void")
    @Operation(summary = "Anular transferencia revirtiendo ambos asientos atómicamente")
    fun voidTransfer(
        @PathVariable id: Long,
        @Valid @RequestBody request: VoidTransferRequest,
        @RequestHeader(value = "Idempotency-Key", required = false) idempotencyKey: String?,
        httpRequest: HttpServletRequest
    ): ResponseEntity<ApiResponse<TransferDto>> {
        val userId = SecurityUtils.currentUserId()
        return idempotencyService.execute(
            userId = userId,
            idempotencyKey = idempotencyKey,
            endpoint = "POST:/api/v1/transfers/$id/void",
            requestPayload = request,
            responseType = TransferDto::class.java,
            successStatus = HttpStatus.OK
        ) {
            val dto = transferService.voidTransfer(
                userId = userId,
                transferId = id,
                reason = request.reason,
                ipAddress = extractIp(httpRequest),
                userAgent = httpRequest.getHeader("User-Agent")
            )
            ApiResponse.ok(dto, "Transferencia anulada correctamente")
        }
    }

    private fun extractIp(request: HttpServletRequest): String? {
        val forwarded = request.getHeader("X-Forwarded-For")
        return if (!forwarded.isNullOrBlank()) forwarded.split(",").first().trim() else request.remoteAddr
    }
}
