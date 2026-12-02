package com.finanza.currency.service

import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.util.MoneyUtils
import com.finanza.currency.dto.CreateExchangeRateRequest
import com.finanza.currency.dto.ExchangeRateDto
import com.finanza.currency.entity.ExchangeRateEntity
import com.finanza.currency.repository.ExchangeRateRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant

/**
 * Servicio de gestión y resolución de tasas de cambio entre monedas.
 */
@Service
class ExchangeRateService(
    private val exchangeRateRepository: ExchangeRateRepository
) {

    @Transactional(readOnly = true)
    fun getLatestRates(): List<ExchangeRateDto> =
        exchangeRateRepository.findLatestRates().map { it.toDto() }

    @Transactional(readOnly = true)
    fun resolveRate(fromCurrency: String, toCurrency: String, explicitRate: BigDecimal? = null): BigDecimal {
        val from = MoneyUtils.normalizeCurrency(fromCurrency)
        val to = MoneyUtils.normalizeCurrency(toCurrency)

        if (from == to) {
            return BigDecimal.ONE.setScale(MoneyUtils.RATE_SCALE, MoneyUtils.ROUNDING)
        }

        if (explicitRate != null) {
            if (explicitRate <= BigDecimal.ZERO) {
                throw BusinessRuleException(
                    "La tasa de cambio explícita debe ser mayor a cero",
                    fieldErrors = mapOf("exchangeRate" to "Debe ser > 0")
                )
            }
            return MoneyUtils.normalizeRate(explicitRate)
        }

        val direct = exchangeRateRepository.findTopByBaseCurrencyAndTargetCurrencyOrderByEffectiveAtDesc(from, to)
        if (direct != null) {
            return MoneyUtils.normalizeRate(direct.rate)
        }

        val inverse = exchangeRateRepository.findTopByBaseCurrencyAndTargetCurrencyOrderByEffectiveAtDesc(to, from)
        if (inverse != null && inverse.rate > BigDecimal.ZERO) {
            return BigDecimal.ONE.divide(inverse.rate, MoneyUtils.RATE_SCALE, RoundingMode.HALF_UP)
        }

        throw ResourceNotFoundException("No existe tasa de cambio registrada para $from -> $to")
    }

    @Transactional
    fun registerRate(request: CreateExchangeRateRequest): ExchangeRateDto {
        val base = MoneyUtils.normalizeCurrency(request.baseCurrency)
        val target = MoneyUtils.normalizeCurrency(request.targetCurrency)
        if (base == target) {
            throw BusinessRuleException("La moneda base y destino deben ser distintas")
        }
        val normalizedRate = MoneyUtils.normalizeRate(request.rate)
        if (normalizedRate <= BigDecimal.ZERO) {
            throw BusinessRuleException("La tasa de cambio debe ser mayor a cero")
        }

        val saved = exchangeRateRepository.save(
            ExchangeRateEntity(
                baseCurrency = base,
                targetCurrency = target,
                rate = normalizedRate,
                source = request.source?.trim()?.ifBlank { "USER_MANUAL" } ?: "USER_MANUAL",
                effectiveAt = Instant.now()
            )
        )
        return saved.toDto()
    }

    private fun ExchangeRateEntity.toDto(): ExchangeRateDto = ExchangeRateDto(
        id = requireNotNull(id),
        baseCurrency = baseCurrency,
        targetCurrency = targetCurrency,
        rate = rate,
        source = source,
        effectiveAt = effectiveAt
    )
}
