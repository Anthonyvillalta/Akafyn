package com.finanza.common.audit

import com.finanza.common.response.ApiResponse
import com.finanza.common.response.PageResponse
import com.finanza.security.SecurityUtils
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.data.domain.PageRequest
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

data class AuditLogDto(
    val id: Long,
    val entityName: String,
    val entityId: Long,
    val action: String,
    val oldValues: String?,
    val newValues: String?,
    val ipAddress: String?,
    val createdAt: Instant
)

@RestController
@RequestMapping("/api/v1/audit-logs")
@Tag(name = "Audit", description = "Trazabilidad de operaciones del usuario autenticado")
class AuditController(
    private val auditLogRepository: AuditLogRepository
) {

    @GetMapping
    @Operation(summary = "Listar registros de auditoría propios")
    fun listOwnAuditLogs(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ApiResponse<PageResponse<AuditLogDto>> {
        val safeSize = size.coerceIn(1, 100)
        val safePage = page.coerceAtLeast(0)
        val result = auditLogRepository.findByUserIdOrderByCreatedAtDesc(
            SecurityUtils.currentUserId(),
            PageRequest.of(safePage, safeSize)
        )
        return ApiResponse.ok(
            PageResponse.from(result) {
                AuditLogDto(
                    id = requireNotNull(it.id),
                    entityName = it.entityName,
                    entityId = it.entityId,
                    action = it.action,
                    oldValues = it.oldValues,
                    newValues = it.newValues,
                    ipAddress = it.ipAddress,
                    createdAt = it.createdAt
                )
            },
            "Historial de auditoría obtenido"
        )
    }
}
