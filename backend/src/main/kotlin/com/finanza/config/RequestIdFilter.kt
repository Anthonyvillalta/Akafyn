package com.finanza.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.MDC
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID

/**
 * Filtro transversal de correlación HTTP: propaga o genera `X-Request-Id`, lo expone en MDC
 * para todos los logs del backend y lo devuelve en las cabeceras de respuesta y en `ApiResponse.traceId`.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class RequestIdFilter : OncePerRequestFilter() {

    companion object {
        const val HEADER_NAME = "X-Request-Id"
        const val MDC_KEY = "requestId"
        private val VALID_ID_REGEX = Regex("^[A-Za-z0-9._-]{4,64}$")
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val incoming = request.getHeader(HEADER_NAME)?.trim()
        val requestId = if (incoming != null && VALID_ID_REGEX.matches(incoming)) {
            incoming
        } else {
            UUID.randomUUID().toString().replace("-", "").take(16)
        }

        MDC.put(MDC_KEY, requestId)
        response.setHeader(HEADER_NAME, requestId)
        try {
            filterChain.doFilter(request, response)
        } finally {
            MDC.remove(MDC_KEY)
        }
    }
}
