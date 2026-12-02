package com.finanza.unit

import com.finanza.common.exception.BusinessRuleException
import com.finanza.currency.entity.ExchangeRateEntity
import com.finanza.currency.repository.ExchangeRateRepository
import com.finanza.currency.service.ExchangeRateService
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class ExchangeRateServiceTest {

    private val repo: ExchangeRateRepository = mockk()
    private val service = ExchangeRateService(repo)

    @Test
    fun `should return 1 when source and target currencies are identical`() {
        val rate = service.resolveRate("PEN", "pen")
        assertEquals(BigDecimal("1.00000000"), rate)
    }

    @Test
    fun `should return explicit rate when provided`() {
        val rate = service.resolveRate("USD", "PEN", BigDecimal("3.785"))
        assertEquals(BigDecimal("3.78500000"), rate)
    }

    @Test
    fun `should compute inverse rate when only reverse pair exists`() {
        every { repo.findTopByBaseCurrencyAndTargetCurrencyOrderByEffectiveAtDesc("PEN", "USD") } returns null
        every { repo.findTopByBaseCurrencyAndTargetCurrencyOrderByEffectiveAtDesc("USD", "PEN") } returns
            ExchangeRateEntity(baseCurrency = "USD", targetCurrency = "PEN", rate = BigDecimal("4.00000000"))

        val rate = service.resolveRate("PEN", "USD")
        assertEquals(BigDecimal("0.25000000"), rate)
    }

    @Test
    fun `should reject non-positive explicit rate`() {
        assertThrows(BusinessRuleException::class.java) {
            service.resolveRate("USD", "PEN", BigDecimal.ZERO)
        }
    }
}
