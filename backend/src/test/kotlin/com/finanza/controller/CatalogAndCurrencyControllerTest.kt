package com.finanza.controller

import com.finanza.auth.repository.UserDeviceRepository
import com.finanza.common.exception.GlobalExceptionHandler
import com.finanza.common.health.HealthController
import com.finanza.config.CorsConfig
import com.finanza.config.FinanzaProperties
import com.finanza.config.JacksonConfig
import com.finanza.config.SecurityConfig
import com.finanza.currency.controller.CurrencyController
import com.finanza.currency.dto.ExchangeRateDto
import com.finanza.currency.service.ExchangeRateService
import com.finanza.security.CustomUserDetailsService
import com.finanza.security.FinanzaSecurityHandlers
import com.finanza.security.JwtAuthenticationFilter
import com.finanza.security.JwtService
import com.finanza.security.RateLimitingFilter
import com.finanza.transaction.controller.CatalogController
import com.finanza.transaction.dto.PaymentMethodDto
import com.finanza.transaction.dto.TransactionTypeDto
import com.finanza.transaction.service.CatalogService
import com.finanza.user.repository.UserRepository
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.math.BigDecimal
import java.time.Instant

@WebMvcTest(controllers = [HealthController::class, CatalogController::class, CurrencyController::class])
@ActiveProfiles("test")
@Import(
    SecurityConfig::class,
    CorsConfig::class,
    JacksonConfig::class,
    GlobalExceptionHandler::class,
    JwtService::class,
    JwtAuthenticationFilter::class,
    RateLimitingFilter::class,
    FinanzaSecurityHandlers::class,
    CustomUserDetailsService::class
)
@EnableConfigurationProperties(FinanzaProperties::class)
class CatalogAndCurrencyControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var catalogService: CatalogService

    @MockkBean
    private lateinit var exchangeRateService: ExchangeRateService

    @MockkBean
    private lateinit var userRepository: UserRepository

    @MockkBean
    private lateinit var userDeviceRepository: UserDeviceRepository

    @Test
    fun `health endpoint should remain public and return PEN default currency`() {
        mockMvc.perform(get("/api/v1/health"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.status").value("UP"))
            .andExpect(jsonPath("$.data.defaultCurrency").value("PEN"))
    }

    @Test
    fun `private catalog endpoint should reject unauthenticated access with 401`() {
        mockMvc.perform(get("/api/v1/catalogs/payment-methods"))
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"))
    }

    @Test
    @WithMockUser
    fun `payment methods endpoint should return active methods when authenticated`() {
        every { catalogService.listPaymentMethods() } returns listOf(
            PaymentMethodDto(id = 1, code = "CASH", name = "Efectivo"),
            PaymentMethodDto(id = 5, code = "DIGITAL_WALLET", name = "Billetera Digital (Yape/Plin)")
        )

        mockMvc.perform(get("/api/v1/catalogs/payment-methods"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data[0].code").value("CASH"))
            .andExpect(jsonPath("$.data[1].code").value("DIGITAL_WALLET"))
    }

    @Test
    @WithMockUser
    fun `transaction types endpoint should return signed catalog when authenticated`() {
        every { catalogService.listTransactionTypes() } returns listOf(
            TransactionTypeDto(1, "INCOME", "Ingreso", 1, true),
            TransactionTypeDto(3, "TRANSFER_OUT", "Transferencia Saliente", -1, false)
        )

        mockMvc.perform(get("/api/v1/catalogs/transaction-types"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data[0].balanceSign").value(1))
            .andExpect(jsonPath("$.data[1].countsInIncomeExpense").value(false))
    }

    @Test
    @WithMockUser
    fun `create exchange rate should serialize BigDecimal as plain string and validate input`() {
        every { exchangeRateService.registerRate(any()) } returns ExchangeRateDto(
            id = 10L,
            baseCurrency = "USD",
            targetCurrency = "PEN",
            rate = BigDecimal("3.76000000"),
            source = "USER_MANUAL",
            effectiveAt = Instant.parse("2026-11-17T22:00:00Z")
        )

        mockMvc.perform(
            post("/api/v1/currencies/exchange-rates")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"baseCurrency":"USD","targetCurrency":"PEN","rate":3.76}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.rate").value("3.76000000"))

        mockMvc.perform(
            post("/api/v1/currencies/exchange-rates")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"baseCurrency":"US","targetCurrency":"PEN","rate":0}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.error.fieldErrors.baseCurrency").exists())
            .andExpect(jsonPath("$.error.fieldErrors.rate").exists())
    }
}
