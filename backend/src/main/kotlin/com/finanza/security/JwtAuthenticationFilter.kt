package com.finanza.security

import com.finanza.auth.repository.UserDeviceRepository
import com.finanza.common.exception.InvalidTokenException
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Filtro stateless que valida JWT Bearer en cada solicitud y carga `AuthenticatedUser` en `SecurityContextHolder`.
 */
@Component
class JwtAuthenticationFilter(
    private val jwtService: JwtService,
    private val userDetailsService: CustomUserDetailsService,
    private val userDeviceRepository: UserDeviceRepository
) : OncePerRequestFilter() {

    private val log = LoggerFactory.getLogger(JwtAuthenticationFilter::class.java)

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val header = request.getHeader(HttpHeaders.AUTHORIZATION)
        if (header.isNullOrBlank() || !header.startsWith("Bearer ", ignoreCase = true)) {
            filterChain.doFilter(request, response)
            return
        }

        val token = header.substring(7).trim()
        if (token.isBlank()) {
            filterChain.doFilter(request, response)
            return
        }

        try {
            val parsed = jwtService.parseAccessToken(token)
            if (SecurityContextHolder.getContext().authentication == null) {
                val principal = userDetailsService.loadById(parsed.userId, parsed.deviceId)
                if (principal != null && principal.isEnabled && principal.isAccountNonLocked) {
                    val deviceAllowed = parsed.deviceId == null ||
                        userDeviceRepository.findByIdAndUserId(parsed.deviceId, parsed.userId)?.revokedAt == null

                    if (deviceAllowed) {
                        val authentication = UsernamePasswordAuthenticationToken(
                            principal,
                            null,
                            principal.authorities
                        ).apply {
                            details = WebAuthenticationDetailsSource().buildDetails(request)
                        }
                        SecurityContextHolder.getContext().authentication = authentication
                    }
                }
            }
        } catch (ex: InvalidTokenException) {
            log.debug("Rejected JWT on path {}: {}", request.requestURI, ex.message)
            SecurityContextHolder.clearContext()
        }

        filterChain.doFilter(request, response)
    }
}
