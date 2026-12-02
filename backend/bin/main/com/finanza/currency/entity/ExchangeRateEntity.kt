package com.finanza.currency.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant

@Entity
@Table(name = "tipos_cambio")
class ExchangeRateEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "moneda_origen", nullable = false, columnDefinition = "CHAR(3)")
    val baseCurrency: String,

    @Column(name = "moneda_destino", nullable = false, columnDefinition = "CHAR(3)")
    val targetCurrency: String,

    @Column(name = "tasa", nullable = false, precision = 19, scale = 8)
    val rate: BigDecimal,

    @Column(name = "fuente", nullable = false, length = 50)
    val source: String = "SYSTEM",

    @Column(name = "vigente_desde", nullable = false, columnDefinition = "DATETIME(6)")
    val effectiveAt: Instant = Instant.now(),

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now()
)
