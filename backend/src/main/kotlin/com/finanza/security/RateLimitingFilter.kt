package com.finanza.security

import com.finanza.common.exception.ErrorCode
import com.finanza.config.FinanzaProperties
import io.github.bucket4j.Bandwidth
import io.github.bucket4j.Bucket
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Filtro de Rate Limiting basado en Bucket4j con caché acotado por tamaño y expiración (TTL)
 * para proteger endpoints de autenticación, recuperación de contraseña y exportaciones pesadas (PDF/Excel)
 * sin riesgo de fuga de memoria en instancias con RAM limitada.
 */
@Component
class RateLimitingFilter(
    private val properties: FinanzaProperties,
    private val securityHandlers: FinanzaSecurityHandlers
) : OncePerRequestFilter() {

    private data class BucketEntry(
        val bucket: Bucket,
        @Volatile var lastAccessNanos: Long
    )

    companion object {
        internal const val MAX_BUCKETS = 5_000
        private val BUCKET_TTL_NANOS = Duration.ofMinutes(15).toNanos()
        private const val SWEEP_EVERY_N_REQUESTS = 128
    }

    private val buckets = ConcurrentHashMap<String, BucketEntry>()
    private val requestCounter = AtomicInteger(0)

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        val uri = request.requestURI
        return !uri.startsWith("/api/v1/auth/") && !uri.startsWith("/api/v1/reports/export/")
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val uri = request.requestURI
        val isPasswordResetFlow = uri.contains("forgot-password") ||
            uri.contains("verify-reset-code") ||
            uri.contains("reset-password")
        val isExportFlow = uri.startsWith("/api/v1/reports/export/")

        val (scope, limit) = when {
            isPasswordResetFlow -> "reset" to properties.security.rateLimit.passwordResetRequestsPerMinute
            isExportFlow -> "export" to properties.security.rateLimit.exportRequestsPerMinute
            else -> "auth" to properties.security.rateLimit.authRequestsPerMinute
        }

        val nowNanos = System.nanoTime()
        if (requestCounter.incrementAndGet() % SWEEP_EVERY_N_REQUESTS == 0 || buckets.size >= MAX_BUCKETS) {
            evictStaleEntries(nowNanos)
        }

        val clientIp = resolveClientIp(request)
        val bucketKey = "$scope:$clientIp"
        val entry = buckets.compute(bucketKey) { _, existing ->
            if (existing != null && (nowNanos - existing.lastAccessNanos) <= BUCKET_TTL_NANOS) {
                existing.lastAccessNanos = nowNanos
                existing
            } else {
                BucketEntry(
                    bucket = Bucket.builder()
                        .addLimit(
                            Bandwidth.builder()
                                .capacity(limit)
                                .refillGreedy(limit, Duration.ofMinutes(1))
                                .build()
                        )
                        .build(),
                    lastAccessNanos = nowNanos
                )
            }
        }!!

        if (entry.bucket.tryConsume(1)) {
            filterChain.doFilter(request, response)
        } else {
            response.setHeader("Retry-After", "60")
            securityHandlers.writeError(
                response = response,
                status = HttpStatus.TOO_MANY_REQUESTS,
                code = ErrorCode.RATE_LIMIT_EXCEEDED,
                message = "Demasiadas solicitudes desde esta dirección. Intenta nuevamente en 1 minuto."
            )
        }
    }

    fun clearBuckets() {
        buckets.clear()
    }

    internal fun bucketCount(): Int = buckets.size

    private fun evictStaleEntries(nowNanos: Long) {
        buckets.entries.removeIf { (_, entry) -> (nowNanos - entry.lastAccessNanos) > BUCKET_TTL_NANOS }
        if (buckets.size >= MAX_BUCKETS) {
            val overflow = buckets.size - (MAX_BUCKETS * 4 / 5)
            buckets.entries
                .sortedBy { it.value.lastAccessNanos }
                .take(overflow.coerceAtLeast(1))
                .forEach { buckets.remove(it.key, it.value) }
        }
    }

    private fun resolveClientIp(request: HttpServletRequest): String {
        val forwarded = request.getHeader("X-Forwarded-For")
        if (!forwarded.isNullOrBlank()) {
            val firstIp = forwarded.split(",").first().trim()
            if (firstIp.isNotBlank()) return firstIp.take(45)
        }
        return (request.remoteAddr ?: "unknown").take(45)
    }
}
