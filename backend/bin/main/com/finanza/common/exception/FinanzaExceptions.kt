package com.finanza.common.exception

import org.springframework.http.HttpStatus

/**
 * Excepción base del dominio FINANZA asociada a un código semántico y estado HTTP.
 */
abstract class FinanzaException(
    val errorCode: ErrorCode,
    val httpStatus: HttpStatus,
    override val message: String,
    val details: List<String> = emptyList(),
    val fieldErrors: Map<String, String> = emptyMap()
) : RuntimeException(message)

class ResourceNotFoundException(
    message: String = "El recurso solicitado no existe"
) : FinanzaException(ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND, message)

class ForbiddenResourceException(
    message: String = "No tienes permisos para acceder a este recurso"
) : FinanzaException(ErrorCode.FORBIDDEN_RESOURCE, HttpStatus.FORBIDDEN, message)

class InsufficientBalanceException(
    message: String = "Saldo insuficiente en la cuenta seleccionada"
) : FinanzaException(ErrorCode.INSUFFICIENT_BALANCE, HttpStatus.UNPROCESSABLE_ENTITY, message)

class BusinessRuleException(
    message: String,
    errorCode: ErrorCode = ErrorCode.BUSINESS_RULE_VIOLATION,
    httpStatus: HttpStatus = HttpStatus.UNPROCESSABLE_ENTITY,
    fieldErrors: Map<String, String> = emptyMap()
) : FinanzaException(errorCode, httpStatus, message, fieldErrors = fieldErrors)

class DuplicateResourceException(
    message: String,
    fieldErrors: Map<String, String> = emptyMap()
) : FinanzaException(ErrorCode.DUPLICATE_RESOURCE, HttpStatus.CONFLICT, message, fieldErrors = fieldErrors)

class DuplicateIdempotencyConflictException(
    message: String = "La clave de idempotencia ya fue usada con una solicitud diferente"
) : FinanzaException(ErrorCode.IDEMPOTENCY_CONFLICT, HttpStatus.CONFLICT, message)

class InvalidCredentialsException(
    message: String = "Correo electrónico o contraseña incorrectos"
) : FinanzaException(ErrorCode.INVALID_CREDENTIALS, HttpStatus.UNAUTHORIZED, message)

class AccountLockedException(
    message: String = "La cuenta está temporalmente bloqueada por múltiples intentos fallidos"
) : FinanzaException(ErrorCode.ACCOUNT_LOCKED, HttpStatus.LOCKED, message)

class InvalidTokenException(
    message: String = "Token inválido o expirado",
    errorCode: ErrorCode = ErrorCode.TOKEN_INVALID_OR_EXPIRED
) : FinanzaException(errorCode, HttpStatus.UNAUTHORIZED, message)

class TooManyRequestsException(
    message: String = "Has superado el límite de solicitudes permitido. Intenta nuevamente en unos segundos."
) : FinanzaException(ErrorCode.RATE_LIMIT_EXCEEDED, HttpStatus.TOO_MANY_REQUESTS, message)
