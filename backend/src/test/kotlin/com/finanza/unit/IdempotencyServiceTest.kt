package com.finanza.unit

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.finanza.common.exception.DuplicateIdempotencyConflictException
import com.finanza.common.idempotency.IdempotencyEntity
import com.finanza.common.idempotency.IdempotencyRepository
import com.finanza.common.idempotency.IdempotencyService
import com.finanza.common.response.ApiResponse
import com.finanza.common.util.HashUtils
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import java.time.Instant

class IdempotencyServiceTest {

    data class SamplePayload(val amount: String)
    data class SampleResult(val id: Long, val amount: String)

    private val repo: IdempotencyRepository = mockk()
    private val mapper = ObjectMapper().registerKotlinModule().registerModule(JavaTimeModule())
    private val service = IdempotencyService(repo, mapper)

    @Test
    fun `should execute action once and store idempotency record when key is new`() {
        val payload = SamplePayload("150.0000")
        every { repo.findByUserIdAndIdempotencyKey(1L, "key-123") } returns null
        every { repo.save(any()) } answers { firstArg() }

        var executions = 0
        val response = service.execute(
            userId = 1L,
            idempotencyKey = "key-123",
            endpoint = "POST:/api/v1/transactions",
            requestPayload = payload,
            responseType = SampleResult::class.java
        ) {
            executions++
            ApiResponse.ok(SampleResult(99L, "150.0000"))
        }

        assertEquals(HttpStatus.CREATED, response.statusCode)
        assertEquals(1, executions)
        assertEquals(99L, response.body?.data?.id)
        verify(exactly = 1) { repo.save(any()) }
    }

    @Test
    fun `should replay cached response without re-executing action when key and payload match`() {
        val payload = SamplePayload("150.0000")
        val hash = HashUtils.sha256Hex(mapper.writeValueAsString(payload))
        val cachedJson = mapper.writeValueAsString(ApiResponse.ok(SampleResult(99L, "150.0000")))

        every { repo.findByUserIdAndIdempotencyKey(1L, "key-123") } returns IdempotencyEntity(
            id = 1L,
            userId = 1L,
            idempotencyKey = "key-123",
            endpoint = "POST:/api/v1/transactions",
            requestHash = hash,
            responseStatus = 201,
            responseBody = cachedJson,
            expiresAt = Instant.now().plusSeconds(3600)
        )

        var executions = 0
        val response = service.execute(
            userId = 1L,
            idempotencyKey = "key-123",
            endpoint = "POST:/api/v1/transactions",
            requestPayload = payload,
            responseType = SampleResult::class.java
        ) {
            executions++
            ApiResponse.ok(SampleResult(100L, "150.0000"))
        }

        assertEquals(0, executions)
        assertEquals(HttpStatus.CREATED, response.statusCode)
        assertEquals(99L, response.body?.data?.id)
        verify(exactly = 0) { repo.save(any()) }
    }

    @Test
    fun `should throw conflict when idempotency key is reused with different payload`() {
        val originalHash = HashUtils.sha256Hex(mapper.writeValueAsString(SamplePayload("150.0000")))
        every { repo.findByUserIdAndIdempotencyKey(1L, "key-123") } returns IdempotencyEntity(
            id = 1L,
            userId = 1L,
            idempotencyKey = "key-123",
            endpoint = "POST:/api/v1/transactions",
            requestHash = originalHash,
            responseStatus = 201,
            responseBody = "{}",
            expiresAt = Instant.now().plusSeconds(3600)
        )

        assertThrows(DuplicateIdempotencyConflictException::class.java) {
            service.execute(
                userId = 1L,
                idempotencyKey = "key-123",
                endpoint = "POST:/api/v1/transactions",
                requestPayload = SamplePayload("250.0000"),
                responseType = SampleResult::class.java
            ) {
                ApiResponse.ok(SampleResult(100L, "250.0000"))
            }
        }
    }
}
