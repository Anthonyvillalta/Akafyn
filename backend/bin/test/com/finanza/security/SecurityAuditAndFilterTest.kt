package com.finanza.security

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.finanza.common.exception.ErrorCode
import com.finanza.common.exception.GlobalExceptionHandler
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.authentication.BadCredentialsException

class SecurityAuditAndFilterTest {

    private val objectMapper = jacksonObjectMapper().findAndRegisterModules()
    private val securityHandlers = FinanzaSecurityHandlers(objectMapper)
    private val exceptionHandler = GlobalExceptionHandler()

    @Test
    fun `security handlers should write standard 401 and 403 JSON without stacktraces`() {
        val req = MockHttpServletRequest("GET", "/api/v1/accounts")
        val res401 = MockHttpServletResponse()
        securityHandlers.commence(req, res401, BadCredentialsException("Secret internal JWT signature mismatch"))

        assertEquals(401, res401.status)
        assertTrue(res401.contentType?.startsWith("application/json") == true)
        val json401 = res401.contentAsString
        assertFalse(json401.contains("Secret internal"))
        assertFalse(json401.contains("BadCredentialsException"))
        val tree401 = objectMapper.readTree(json401)
        assertFalse(tree401["success"].asBoolean())
        assertEquals(ErrorCode.UNAUTHORIZED.name, tree401["error"]["code"].asText())

        val res403 = MockHttpServletResponse()
        securityHandlers.handle(req, res403, AccessDeniedException("User table access denied"))
        assertEquals(403, res403.status)
        assertFalse(res403.contentAsString.contains("User table"))
        val tree403 = objectMapper.readTree(res403.contentAsString)
        assertEquals(ErrorCode.FORBIDDEN_RESOURCE.name, tree403["error"]["code"].asText())
    }

    @Test
    fun `global exception handler should mask SQL and internal exception secrets`() {
        val unexpected = RuntimeException("SELECT * FROM users WHERE password_hash = '\$2a\$12\$secret'")
        val internalRes = exceptionHandler.handleUnexpected(unexpected)
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, internalRes.statusCode)
        val body = internalRes.body!!
        assertFalse(body.success)
        assertEquals(ErrorCode.INTERNAL_ERROR.name, body.error?.code)
        assertFalse(body.message.contains("password_hash"))
        assertFalse(body.message.contains("SELECT"))

        val integrity = DataIntegrityViolationException("Duplicate entry 'secret@finanza.pe' for key 'uk_users_email'")
        val conflictRes = exceptionHandler.handleDataIntegrity(integrity)
        assertEquals(HttpStatus.CONFLICT, conflictRes.statusCode)
        assertEquals(ErrorCode.BUSINESS_RULE_VIOLATION.name, conflictRes.body?.error?.code)
        assertFalse(conflictRes.body?.message?.contains("uk_users_email") == true)
    }
}
