package com.finanza.common.idempotency

import com.fasterxml.jackson.databind.ObjectMapper
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.DuplicateIdempotencyConflictException
import com.finanza.common.response.ApiResponse
import com.finanza.common.util.HashUtils
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant

/**
 * Servicio transversal de idempotencia para operaciones financieras críticas.
 * Garantiza que reintentos de red con la misma `Idempotency-Key` devuelvan la respuesta original
 * sin volver a ejecutar cargos, transferencias o aportes.
 */
@Service
class IdempotencyService(
    private val idempotencyRepository: IdempotencyRepository,
    private val objectMapper: ObjectMapper
) {

    companion object {
        private val DEFAULT_TTL: Duration = Duration.ofHours(24)
        private const val MAX_KEY_LENGTH = 100
    }

    @Transactional
    fun <T> execute(
        userId: Long,
        idempotencyKey: String?,
        endpoint: String,
        requestPayload: Any,
        responseType: Class<T>,
        successStatus: HttpStatus = HttpStatus.CREATED,
        action: () -> ApiResponse<T>
    ): ResponseEntity<ApiResponse<T>> {
        if (idempotencyKey.isNullOrBlank()) {
            return ResponseEntity.status(successStatus).body(action())
        }

        val normalizedKey = idempotencyKey.trim()
        if (normalizedKey.length > MAX_KEY_LENGTH) {
            throw BusinessRuleException("La cabecera Idempotency-Key no debe superar $MAX_KEY_LENGTH caracteres")
        }

        val requestHash = HashUtils.sha256Hex(objectMapper.writeValueAsString(requestPayload))
        val now = Instant.now()

        val existing = idempotencyRepository.findByUserIdAndIdempotencyKey(userId, normalizedKey)
        if (existing != null) {
            if (existing.expiresAt.isBefore(now)) {
                idempotencyRepository.delete(existing)
                idempotencyRepository.flush()
            } else {
                if (existing.requestHash != requestHash || existing.endpoint != endpoint) {
                    throw DuplicateIdempotencyConflictException(
                        "La clave Idempotency-Key '$normalizedKey' ya fue utilizada para otra operación distinta"
                    )
                }
                val javaType = objectMapper.typeFactory.constructParametricType(ApiResponse::class.java, responseType)
                val cachedBody: ApiResponse<T> = objectMapper.readValue(existing.responseBody, javaType)
                return ResponseEntity.status(existing.responseStatus).body(cachedBody)
            }
        }

        val resultBody = action()
        val serializedBody = objectMapper.writeValueAsString(resultBody)

        idempotencyRepository.save(
            IdempotencyEntity(
                userId = userId,
                idempotencyKey = normalizedKey,
                endpoint = endpoint,
                requestHash = requestHash,
                responseStatus = successStatus.value(),
                responseBody = serializedBody,
                createdAt = now,
                expiresAt = now.plus(DEFAULT_TTL)
            )
        )

        return ResponseEntity.status(successStatus).body(resultBody)
    }
}
