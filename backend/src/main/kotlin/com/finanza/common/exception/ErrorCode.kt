package com.finanza.common.exception

/**
 * Códigos de error de negocio y seguridad estandarizados para cliente Android e integraciones.
 */
enum class ErrorCode {
    VALIDATION_ERROR,
    MALFORMED_REQUEST,
    RESOURCE_NOT_FOUND,
    FORBIDDEN_RESOURCE,
    UNAUTHORIZED,
    INVALID_CREDENTIALS,
    ACCOUNT_LOCKED,
    TOKEN_INVALID_OR_EXPIRED,
    TOKEN_REUSE_DETECTED,
    INSUFFICIENT_BALANCE,
    SAME_ACCOUNT_TRANSFER,
    DUPLICATE_RESOURCE,
    IDEMPOTENCY_CONFLICT,
    BUSINESS_RULE_VIOLATION,
    RATE_LIMIT_EXCEEDED,
    INTERNAL_ERROR
}
