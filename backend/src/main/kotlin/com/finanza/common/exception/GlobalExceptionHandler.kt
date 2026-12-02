package com.finanza.common.exception

import com.finanza.common.response.ApiError
import com.finanza.common.response.ApiResponse
import jakarta.validation.ConstraintViolationException
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingRequestHeaderException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.multipart.MaxUploadSizeExceededException

/**
 * Manejador global de excepciones REST que garantiza respuestas estandarizadas sin filtrar secretos ni stacktraces.
 */
@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    @ExceptionHandler(FinanzaException::class)
    fun handleFinanzaException(ex: FinanzaException): ResponseEntity<ApiResponse<Nothing>> {
        log.warn("FinanzaException [{}]: {}", ex.errorCode, ex.message)
        val body = ApiResponse.fail<Nothing>(
            error = ApiError(
                code = ex.errorCode.name,
                details = ex.details,
                fieldErrors = ex.fieldErrors
            ),
            message = ex.message
        )
        return ResponseEntity.status(ex.httpStatus).body(body)
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleMethodArgumentNotValid(ex: MethodArgumentNotValidException): ResponseEntity<ApiResponse<Nothing>> {
        val fieldErrors = linkedMapOf<String, String>()
        ex.bindingResult.fieldErrors.forEach { err ->
            fieldErrors[err.field] = err.defaultMessage ?: "Valor inválido"
        }
        val details = ex.bindingResult.globalErrors.mapNotNull { it.defaultMessage }
        val body = ApiResponse.fail<Nothing>(
            error = ApiError(
                code = ErrorCode.VALIDATION_ERROR.name,
                details = details,
                fieldErrors = fieldErrors
            ),
            message = "La solicitud contiene errores de validación"
        )
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body)
    }

    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraintViolation(ex: ConstraintViolationException): ResponseEntity<ApiResponse<Nothing>> {
        val fieldErrors = ex.constraintViolations.associate { violation ->
            violation.propertyPath.toString() to (violation.message ?: "Valor inválido")
        }
        val body = ApiResponse.fail<Nothing>(
            error = ApiError(
                code = ErrorCode.VALIDATION_ERROR.name,
                fieldErrors = fieldErrors
            ),
            message = "Parámetros de solicitud inválidos"
        )
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body)
    }

    @ExceptionHandler(
        HttpMessageNotReadableException::class,
        MethodArgumentTypeMismatchException::class,
        MissingRequestHeaderException::class
    )
    fun handleMalformedRequest(ex: Exception): ResponseEntity<ApiResponse<Nothing>> {
        val detail = when (ex) {
            is MissingRequestHeaderException -> "Falta la cabecera requerida: ${ex.headerName}"
            is MethodArgumentTypeMismatchException -> "Tipo inválido para el parámetro '${ex.name}'"
            else -> "El formato del cuerpo JSON o de los parámetros es inválido"
        }
        val body = ApiResponse.fail<Nothing>(
            error = ApiError(code = ErrorCode.MALFORMED_REQUEST.name, details = listOf(detail)),
            message = detail
        )
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body)
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun handleMethodNotSupported(ex: HttpRequestMethodNotSupportedException): ResponseEntity<ApiResponse<Nothing>> {
        val body = ApiResponse.fail<Nothing>(
            error = ApiError(code = ErrorCode.MALFORMED_REQUEST.name),
            message = "Método HTTP ${ex.method} no soportado para este recurso"
        )
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(body)
    }

    @ExceptionHandler(MaxUploadSizeExceededException::class)
    fun handleMaxUploadSize(): ResponseEntity<ApiResponse<Nothing>> {
        val body = ApiResponse.fail<Nothing>(
            error = ApiError(code = ErrorCode.VALIDATION_ERROR.name),
            message = "El archivo adjunto excede el tamaño máximo permitido (5 MB)"
        )
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(body)
    }

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleDataIntegrity(ex: DataIntegrityViolationException): ResponseEntity<ApiResponse<Nothing>> {
        log.warn("DataIntegrityViolation: {}", ex.mostSpecificCause.message)
        val body = ApiResponse.fail<Nothing>(
            error = ApiError(code = ErrorCode.BUSINESS_RULE_VIOLATION.name),
            message = "La operación incumple una restricción de integridad de datos"
        )
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body)
    }

    @ExceptionHandler(AuthenticationException::class)
    fun handleAuthenticationException(): ResponseEntity<ApiResponse<Nothing>> {
        val body = ApiResponse.fail<Nothing>(
            error = ApiError(code = ErrorCode.UNAUTHORIZED.name),
            message = "Autenticación requerida o credenciales inválidas"
        )
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body)
    }

    @ExceptionHandler(AccessDeniedException::class)
    fun handleAccessDenied(): ResponseEntity<ApiResponse<Nothing>> {
        val body = ApiResponse.fail<Nothing>(
            error = ApiError(code = ErrorCode.FORBIDDEN_RESOURCE.name),
            message = "No tienes autorización para realizar esta operación"
        )
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body)
    }

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception): ResponseEntity<ApiResponse<Nothing>> {
        log.error("Unhandled internal error", ex)
        val body = ApiResponse.fail<Nothing>(
            error = ApiError(code = ErrorCode.INTERNAL_ERROR.name),
            message = "Ocurrió un error interno al procesar la solicitud"
        )
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body)
    }
}
