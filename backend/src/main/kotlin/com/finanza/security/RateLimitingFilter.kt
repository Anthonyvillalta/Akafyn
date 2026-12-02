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

/**
 * Filtro de Rate Limiting basado en Bucket4j para proteger endpoints críticos de autenticación y recuperación.
 */
@Component
class RateLimitingFilter(
    private val properties: FinanzaProperties,
    private val securityHandlers: FinanzaSecurityHandlers
) : OncePerRequestFilter() {

    private val buckets = ConcurrentHashMap<String, Bucket>()

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        val uri = request.requestURI
        return !uri.startsWith("/api/v1/auth/")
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

        val limit = if (isPasswordResetFlow) {
            properties.security.rateLimit.passwordResetRequestsPerMinute
        } else {
            properties.security.rateLimit.authRequestsPerMinute
        }

        val clientIp = resolveClientIp(request)
        val bucketKey = "${if (isPasswordResetFlow) "reset" else "auth"}:$clientIp"
        val bucket = buckets.computeIfAbsent(bucketKey) {
            Bucket.builder()
                .addLimit(
                    Bandwidth.builder()
                        .capacity(limit)
                        .refillGreedy(limit, Duration.ofMinutes(1))
                        .build()
                )
                .build()
        }

        if (bucket.tryConsume(1)) {
            filterChain.doFilter(request, response)
        } else {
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

    private fun resolveClientIp(request: HttpServletRequest): String {
        val forwarded = request.getHeader("X-Forwarded-For")
        if (!forwarded.isNullOrBlank()) {
            return forwarded.split(",").first().trim()
        }
        return request.remoteAddr ?: "unknown"
    }
}
