package com.finanza.security

import com.fasterxml.jackson.databind.ObjectMapper
import com.finanza.common.exception.ErrorCode
import com.finanza.common.response.ApiError
import com.finanza.common.response.ApiResponse
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.access.AccessDeniedHandler
import org.springframework.stereotype.Component

/**
 * Respuestas JSON estandarizadas para errores 401 y 403 emitidos por la capa de seguridad.
 */
@Component
class FinanzaSecurityHandlers(
    private val objectMapper: ObjectMapper
) : AuthenticationEntryPoint, AccessDeniedHandler {

    override fun commence(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authException: AuthenticationException
    ) {
        writeError(
            response = response,
            status = HttpStatus.UNAUTHORIZED,
            code = ErrorCode.UNAUTHORIZED,
            message = "Autenticación requerida o token inválido"
        )
    }

    override fun handle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        accessDeniedException: AccessDeniedException
    ) {
        writeError(
            response = response,
            status = HttpStatus.FORBIDDEN,
            code = ErrorCode.FORBIDDEN_RESOURCE,
            message = "No tienes permisos para acceder a este recurso"
        )
    }

    fun writeError(
        response: HttpServletResponse,
        status: HttpStatus,
        code: ErrorCode,
        message: String
    ) {
        response.status = status.value()
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        response.characterEncoding = "UTF-8"
        val body = ApiResponse.fail<Nothing>(
            error = ApiError(code = code.name),
            message = message
        )
        response.writer.write(objectMapper.writeValueAsString(body))
    }
}
