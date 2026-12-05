package com.finanza.common.response

import com.finanza.config.RequestIdFilter
import org.slf4j.MDC
import org.springframework.data.domain.Page
import java.time.Instant
import java.util.UUID

/**
 * Sobre estándar de respuesta para todos los endpoints de la API `/api/v1/`.
 */
data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null,
    val error: ApiError? = null,
    val timestamp: Instant = Instant.now(),
    val traceId: String = MDC.get(RequestIdFilter.MDC_KEY) ?: UUID.randomUUID().toString().replace("-", "").take(16)
) {
    companion object {
        fun <T> ok(data: T, message: String = "Operación completada correctamente"): ApiResponse<T> =
            ApiResponse(success = true, message = message, data = data)

        fun okMessage(message: String): ApiResponse<Unit> =
            ApiResponse(success = true, message = message, data = Unit)

        fun <T> fail(error: ApiError, message: String): ApiResponse<T> =
            ApiResponse(success = false, message = message, data = null, error = error)
    }
}

/**
 * Detalle estructurado de error devuelto al cliente sin exponer trazas internas.
 */
data class ApiError(
    val code: String,
    val details: List<String> = emptyList(),
    val fieldErrors: Map<String, String> = emptyMap()
)

/**
 * Estructura paginada estándar independiente de la implementación interna de Spring Data.
 */
data class PageResponse<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
    val hasNext: Boolean,
    val hasPrevious: Boolean
) {
    companion object {
        fun <E, D> from(pageData: Page<E>, mapper: (E) -> D): PageResponse<D> =
            PageResponse(
                content = pageData.content.map(mapper),
                page = pageData.number,
                size = pageData.size,
                totalElements = pageData.totalElements,
                totalPages = pageData.totalPages,
                hasNext = pageData.hasNext(),
                hasPrevious = pageData.hasPrevious()
            )

        fun <T> fromDirect(pageData: Page<T>): PageResponse<T> =
            PageResponse(
                content = pageData.content,
                page = pageData.number,
                size = pageData.size,
                totalElements = pageData.totalElements,
                totalPages = pageData.totalPages,
                hasNext = pageData.hasNext(),
                hasPrevious = pageData.hasPrevious()
            )
    }
}
