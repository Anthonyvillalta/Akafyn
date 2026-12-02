package com.finanza.transaction.controller

import com.finanza.common.idempotency.IdempotencyService
import com.finanza.common.response.ApiResponse
import com.finanza.common.response.PageResponse
import com.finanza.security.SecurityUtils
import com.finanza.transaction.dto.CreateTransactionRequest
import com.finanza.transaction.dto.TransactionDto
import com.finanza.transaction.dto.UpdateTransactionRequest
import com.finanza.transaction.dto.VoidTransactionRequest
import com.finanza.transaction.entity.TransactionStatus
import com.finanza.transaction.entity.TransactionTypeCode
import com.finanza.transaction.service.TransactionService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.core.io.Resource
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.time.Instant

@RestController
@RequestMapping("/api/v1/transactions")
@Tag(name = "Transactions", description = "Ingresos, gastos, historial centralizado, comprobantes y anulaciones")
class TransactionController(
    private val transactionService: TransactionService,
    private val idempotencyService: IdempotencyService
) {

    @GetMapping
    @Operation(summary = "Consultar historial centralizado con búsqueda, filtros y paginación")
    fun listTransactions(
        @RequestParam(required = false) accountId: Long?,
        @RequestParam(required = false) categoryId: Long?,
        @RequestParam(required = false) types: List<TransactionTypeCode>?,
        @RequestParam(required = false) paymentMethodId: Short?,
        @RequestParam(required = false) status: TransactionStatus?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) from: Instant?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) to: Instant?,
        @RequestParam(required = false) search: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(defaultValue = "transactionDate") sortBy: String,
        @RequestParam(defaultValue = "DESC") sortDir: String
    ): ApiResponse<PageResponse<TransactionDto>> {
        val result = transactionService.listTransactions(
            userId = SecurityUtils.currentUserId(),
            accountId = accountId,
            categoryId = categoryId,
            typeCodes = types,
            paymentMethodId = paymentMethodId,
            status = status,
            from = from,
            to = to,
            search = search,
            page = page,
            size = size,
            sortBy = sortBy,
            sortDir = sortDir
        )
        return ApiResponse.ok(result, "Movimientos financieros obtenidos")
    }

    @PostMapping
    @Operation(summary = "Registrar ingreso o gasto (soporta Idempotency-Key)")
    fun createTransaction(
        @Valid @RequestBody request: CreateTransactionRequest,
        @RequestHeader(value = "Idempotency-Key", required = false) idempotencyKey: String?,
        httpRequest: HttpServletRequest
    ): ResponseEntity<ApiResponse<TransactionDto>> {
        val userId = SecurityUtils.currentUserId()
        return idempotencyService.execute(
            userId = userId,
            idempotencyKey = idempotencyKey,
            endpoint = "POST:/api/v1/transactions",
            requestPayload = request,
            responseType = TransactionDto::class.java,
            successStatus = HttpStatus.CREATED
        ) {
            val created = transactionService.createIncomeOrExpense(
                userId = userId,
                request = request,
                ipAddress = extractIp(httpRequest),
                userAgent = httpRequest.getHeader("User-Agent")
            )
            ApiResponse.ok(created, "Movimiento registrado correctamente")
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar detalle de movimiento financiero")
    fun getById(@PathVariable id: Long): ApiResponse<TransactionDto> =
        ApiResponse.ok(transactionService.getTransaction(SecurityUtils.currentUserId(), id), "Detalle de movimiento")

    @PutMapping("/{id}")
    @Operation(summary = "Editar ingreso o gasto confirmado")
    fun update(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateTransactionRequest,
        httpRequest: HttpServletRequest
    ): ApiResponse<TransactionDto> {
        val updated = transactionService.updateTransaction(
            userId = SecurityUtils.currentUserId(),
            transactionId = id,
            request = request,
            ipAddress = extractIp(httpRequest),
            userAgent = httpRequest.getHeader("User-Agent")
        )
        return ApiResponse.ok(updated, "Movimiento actualizado correctamente")
    }

    @PostMapping("/{id}/void")
    @Operation(summary = "Anular movimiento generando asiento de contrapartida y revirtiendo saldo")
    fun voidTransaction(
        @PathVariable id: Long,
        @Valid @RequestBody request: VoidTransactionRequest,
        @RequestHeader(value = "Idempotency-Key", required = false) idempotencyKey: String?,
        httpRequest: HttpServletRequest
    ): ResponseEntity<ApiResponse<TransactionDto>> {
        val userId = SecurityUtils.currentUserId()
        return idempotencyService.execute(
            userId = userId,
            idempotencyKey = idempotencyKey,
            endpoint = "POST:/api/v1/transactions/$id/void",
            requestPayload = request,
            responseType = TransactionDto::class.java,
            successStatus = HttpStatus.OK
        ) {
            val voided = transactionService.voidTransaction(
                userId = userId,
                transactionId = id,
                reason = request.reason,
                ipAddress = extractIp(httpRequest),
                userAgent = httpRequest.getHeader("User-Agent")
            )
            ApiResponse.ok(voided, "Movimiento anulado correctamente")
        }
    }

    @PostMapping("/{id}/receipt", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @Operation(summary = "Adjuntar comprobante (JPG, PNG, WEBP o PDF)")
    fun uploadReceipt(
        @PathVariable id: Long,
        @RequestParam("file") file: MultipartFile
    ): ApiResponse<TransactionDto> = ApiResponse.ok(
        transactionService.attachReceipt(SecurityUtils.currentUserId(), id, file),
        "Comprobante adjuntado correctamente"
    )

    @GetMapping("/{id}/receipt")
    @Operation(summary = "Descargar o visualizar comprobante adjunto")
    fun downloadReceipt(@PathVariable id: Long): ResponseEntity<Resource> {
        val (resource, mimeType) = transactionService.loadReceipt(SecurityUtils.currentUserId(), id)
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(mimeType))
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"comprobante_$id\"")
            .body(resource)
    }

    private fun extractIp(request: HttpServletRequest): String? {
        val forwarded = request.getHeader("X-Forwarded-For")
        return if (!forwarded.isNullOrBlank()) forwarded.split(",").first().trim() else request.remoteAddr
    }
}
