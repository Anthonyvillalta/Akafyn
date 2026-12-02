package com.finanza.currency.repository

import com.finanza.currency.entity.ExchangeRateEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface ExchangeRateRepository : JpaRepository<ExchangeRateEntity, Long> {

    fun findTopByBaseCurrencyAndTargetCurrencyOrderByEffectiveAtDesc(
        baseCurrency: String,
        targetCurrency: String
    ): ExchangeRateEntity?

    @Query(
        "SELECT e FROM ExchangeRateEntity e " +
            "WHERE e.effectiveAt = (" +
            "  SELECT MAX(e2.effectiveAt) FROM ExchangeRateEntity e2 " +
            "  WHERE e2.baseCurrency = e.baseCurrency AND e2.targetCurrency = e.targetCurrency" +
            ") ORDER BY e.baseCurrency ASC, e.targetCurrency ASC"
    )
    fun findLatestRates(): List<ExchangeRateEntity>
}
