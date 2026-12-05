package com.finanza.unit

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.finanza.auth.repository.PasswordResetCodeRepository
import com.finanza.auth.repository.RefreshTokenRepository
import com.finanza.common.idempotency.IdempotencyRepository
import com.finanza.common.maintenance.DatabaseHousekeepingService
import com.finanza.common.response.ApiResponse
import com.finanza.config.FinanzaProperties
import com.finanza.config.ProductionSecurityGuard
import com.finanza.config.RequestIdFilter
import com.finanza.notification.repository.NotificationRepository
import com.finanza.report.service.DashboardReportService
import com.finanza.security.FinanzaSecurityHandlers
import com.finanza.security.RateLimitingFilter
import com.finanza.transaction.entity.TransactionEntity
import com.finanza.transaction.entity.TransactionStatus
import com.finanza.transaction.entity.TransactionTypeCode
import com.finanza.transaction.entity.TransactionTypeEntity
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jakarta.servlet.FilterChain
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.slf4j.MDC
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class BackendHardeningTest {

    @Test
    fun `requestIdFilter should propagate valid request id to header, MDC and ApiResponse traceId`() {
        val filter = RequestIdFilter()
        val req = MockHttpServletRequest("GET", "/api/v1/reports/dashboard").apply {
            addHeader(RequestIdFilter.HEADER_NAME, "mobile-req-98765")
        }
        val res = MockHttpServletResponse()
        var capturedTraceId: String? = null

        filter.doFilter(req, res, FilterChain { _, _ ->
            capturedTraceId = ApiResponse.ok("ok").traceId
        })

        assertEquals("mobile-req-98765", res.getHeader(RequestIdFilter.HEADER_NAME))
        assertEquals("mobile-req-98765", capturedTraceId)
        assertNull(MDC.get(RequestIdFilter.MDC_KEY))
    }

    @Test
    fun `requestIdFilter should replace invalid or missing header with safe generated id`() {
        val filter = RequestIdFilter()
        val req = MockHttpServletRequest("GET", "/api/v1/accounts").apply {
            addHeader(RequestIdFilter.HEADER_NAME, "bad\r\ninjection")
        }
        val res = MockHttpServletResponse()

        filter.doFilter(req, res, FilterChain { _, _ -> })

        val generated = res.getHeader(RequestIdFilter.HEADER_NAME)
        assertTrue(!generated.isNullOrBlank() && generated.length == 16)
        assertNotEquals("bad\r\ninjection", generated)
        assertNull(MDC.get(RequestIdFilter.MDC_KEY))
    }

    @Test
    fun `productionSecurityGuard should reject weak or default dev JWT secrets`() {
        val guard = ProductionSecurityGuard(FinanzaProperties())

        assertThrows(IllegalStateException::class.java) { guard.validateJwtSecret("") }
        assertThrows(IllegalStateException::class.java) { guard.validateJwtSecret("too-short-secret") }
        assertThrows(IllegalStateException::class.java) {
            guard.validateJwtSecret("FinanzaDevSecretKey2026ChangeInProductionMin32Bytes!")
        }

        // Clave fuerte de 32+ bytes en producción debe pasar sin errores
        guard.validateJwtSecret("prod-akafyn-2026-ultra-strong-random-key-9f4e2a1b")
    }

    @Test
    fun `rateLimitingFilter should throttle report exports with Retry-After header`() {
        val props = FinanzaProperties(
            security = FinanzaProperties.SecurityProps(
                rateLimit = FinanzaProperties.RateLimitProps(
                    authRequestsPerMinute = 20,
                    passwordResetRequestsPerMinute = 5,
                    exportRequestsPerMinute = 2
                )
            )
        )
        val handlers = FinanzaSecurityHandlers(jacksonObjectMapper().findAndRegisterModules())
        val filter = RateLimitingFilter(props, handlers)

        repeat(2) {
            val req = MockHttpServletRequest("GET", "/api/v1/reports/export/pdf").apply {
                addHeader("X-Forwarded-For", "190.12.44.10")
            }
            val res = MockHttpServletResponse()
            filter.doFilter(req, res, FilterChain { _, response ->
                (response as MockHttpServletResponse).status = 200
            })
            assertEquals(200, res.status)
        }

        val blockedReq = MockHttpServletRequest("GET", "/api/v1/reports/export/pdf").apply {
            addHeader("X-Forwarded-For", "190.12.44.10")
        }
        val blockedRes = MockHttpServletResponse()
        filter.doFilter(blockedReq, blockedRes, FilterChain { _, _ -> })

        assertEquals(429, blockedRes.status)
        assertEquals("60", blockedRes.getHeader("Retry-After"))
        assertEquals(1, filter.bucketCount())
    }

    @Test
    fun `databaseHousekeepingService should purge expired records with expected retention windows`() {
        val idempRepo: IdempotencyRepository = mockk()
        val refreshRepo: RefreshTokenRepository = mockk()
        val resetRepo: PasswordResetCodeRepository = mockk()
        val notifRepo: NotificationRepository = mockk()
        val service = DatabaseHousekeepingService(idempRepo, refreshRepo, resetRepo, notifRepo)

        val now = Instant.parse("2026-12-05T08:15:00Z")
        every { idempRepo.deleteExpired(now) } returns 12
        every { refreshRepo.deleteExpiredOrRevokedBefore(now.minus(Duration.ofDays(30))) } returns 7
        every { resetRepo.deleteExpiredOrFinishedBefore(now.minus(Duration.ofDays(7))) } returns 3
        every { notifRepo.deleteReadBefore(now.minus(Duration.ofDays(90))) } returns 15

        val summary = service.runCleanup(now)

        assertEquals(12, summary.deletedIdempotencyKeys)
        assertEquals(7, summary.deletedRefreshTokens)
        assertEquals(3, summary.deletedPasswordResetCodes)
        assertEquals(15, summary.deletedReadNotifications)
        assertEquals(37, summary.totalDeleted)
        verify(exactly = 1) { idempRepo.deleteExpired(now) }
        verify(exactly = 1) { refreshRepo.deleteExpiredOrRevokedBefore(now.minus(Duration.ofDays(30))) }
        verify(exactly = 1) { resetRepo.deleteExpiredOrFinishedBefore(now.minus(Duration.ofDays(7))) }
        verify(exactly = 1) { notifRepo.deleteReadBefore(now.minus(Duration.ofDays(90))) }
    }

    @Test
    fun `buildBalanceEvolution should reconstruct exact daily balances using period txs and post-period delta`() {
        val service = DashboardReportService(
            userRepository = mockk(),
            accountService = mockk(),
            savingsGoalService = mockk(),
            transactionService = mockk(),
            transactionRepository = mockk(),
            transactionTypeRepository = mockk(),
            categoryRepository = mockk(),
            exchangeRateService = mockk()
        )
        val zone = ZoneId.of("America/Lima")
        val incomeType = TransactionTypeEntity(1, TransactionTypeCode.INCOME, "Ingreso", 1, true)
        val expenseType = TransactionTypeEntity(2, TransactionTypeCode.EXPENSE, "Gasto", -1, true)
        val transferOut = TransactionTypeEntity(3, TransactionTypeCode.TRANSFER_OUT, "Transferencia salida", -1, false)
        val typesById = mapOf(1.toShort() to incomeType, 2.toShort() to expenseType, 3.toShort() to transferOut)

        val d1 = LocalDate.of(2026, 12, 1)
        val d2 = LocalDate.of(2026, 12, 2)
        val d3 = LocalDate.of(2026, 12, 3)

        val periodTxs = listOf(
            // Día 2: +200 ingreso y transferencia interna (ignorada)
            TransactionEntity(
                id = 1L, userId = 1L, accountId = 1L, transactionTypeId = 1,
                referenceCode = "r1", amount = BigDecimal("200.00"), currency = "PEN",
                exchangeRateToBase = BigDecimal.ONE, baseAmount = BigDecimal("200.00"),
                description = "Pago", status = TransactionStatus.CONFIRMED,
                transactionDate = d2.atTime(10, 0).atZone(zone).toInstant(),
                createdBy = 1L
            ),
            TransactionEntity(
                id = 2L, userId = 1L, accountId = 1L, transactionTypeId = 3,
                referenceCode = "r2", amount = BigDecimal("90.00"), currency = "PEN",
                exchangeRateToBase = BigDecimal.ONE, baseAmount = BigDecimal("90.00"),
                description = "Transfer", status = TransactionStatus.CONFIRMED,
                transactionDate = d2.atTime(12, 0).atZone(zone).toInstant(),
                createdBy = 1L
            ),
            // Día 3: -50 gasto
            TransactionEntity(
                id = 3L, userId = 1L, accountId = 1L, transactionTypeId = 2,
                referenceCode = "r3", amount = BigDecimal("50.00"), currency = "PEN",
                exchangeRateToBase = BigDecimal.ONE, baseAmount = BigDecimal("50.00"),
                description = "Almuerzo", status = TransactionStatus.CONFIRMED,
                transactionDate = d3.atTime(14, 0).atZone(zone).toInstant(),
                createdBy = 1L
            )
        )

        // Saldo actual hoy (día 5): 1100. Después del día 3 hubo un neto de -50 (ej. gasto el día 4),
        // por lo que al cierre del día 3 el saldo era 1150, día 2 era 1200, día 1 era 1000.
        val evolution = service.buildBalanceEvolution(
            currentTotalAccountsBalance = BigDecimal("1100.00"),
            periodConfirmedTxs = periodTxs,
            changesAfterEndDate = BigDecimal("-50.00"),
            typesById = typesById,
            startDate = d1,
            endDate = d3,
            zone = zone
        )

        assertEquals(3, evolution.size)
        assertEquals(0, BigDecimal("1000.00").compareTo(evolution[0].balance))
        assertEquals(0, BigDecimal("1200.00").compareTo(evolution[1].balance))
        assertEquals(0, BigDecimal("1150.00").compareTo(evolution[2].balance))
    }
}
