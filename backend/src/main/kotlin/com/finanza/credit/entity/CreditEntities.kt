package com.finanza.credit.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

enum class LoanStatus {
    ACTIVE,
    PAID_OFF,
    PAUSED
}

enum class LoanPaymentType {
    INSTALLMENT,
    EXTRA_AMORTIZATION,
    FULL_PAYOFF
}

enum class CreditCardStatus {
    ACTIVE,
    INACTIVE
}

enum class CardPurchaseStatus {
    ACTIVE,
    PAID_OFF
}

@Entity
@Table(name = "prestamos")
class LoanEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "entidad", nullable = false, length = 80)
    var lenderName: String,

    @Column(name = "nombre", nullable = false, length = 120)
    var name: String,

    @Column(name = "tipo_producto", length = 60)
    var productType: String? = null,

    @Column(name = "numero_operacion", length = 60)
    var contractNumber: String? = null,

    @Column(name = "fecha_desembolso")
    var disbursementDate: LocalDate? = null,

    @Column(name = "moneda", nullable = false, columnDefinition = "CHAR(3)")
    var currency: String = "PEN",

    @Column(name = "monto_prestado", nullable = false, precision = 19, scale = 4)
    var principalAmount: BigDecimal,

    @Column(name = "monto_financiado", precision = 19, scale = 4)
    var financedAmount: BigDecimal? = null,

    @Column(name = "seguro_desgravamen", precision = 19, scale = 4)
    var insuranceAmount: BigDecimal? = null,

    @Column(name = "total_cuotas", nullable = false)
    var totalInstallments: Int,

    @Column(name = "cuotas_pagadas", nullable = false)
    var paidInstallments: Int = 0,

    @Column(name = "cuota_mensual", nullable = false, precision = 19, scale = 4)
    var monthlyInstallment: BigDecimal,

    @Column(name = "tea", precision = 7, scale = 4)
    var tea: BigDecimal? = null,

    @Column(name = "tem", precision = 7, scale = 4)
    var tem: BigDecimal? = null,

    @Column(name = "tcea", precision = 7, scale = 4)
    var tcea: BigDecimal? = null,

    @Column(name = "dia_pago", nullable = false)
    var paymentDay: Int,

    @Column(name = "proxima_fecha_pago", nullable = false)
    var nextPaymentDate: LocalDate,

    @Column(name = "saldo_pendiente", nullable = false, precision = 19, scale = 4)
    var remainingBalance: BigDecimal,

    @Column(name = "total_pagado", nullable = false, precision = 19, scale = 4)
    var totalPaid: BigDecimal = BigDecimal.ZERO,

    @Column(name = "color_hex", nullable = false, columnDefinition = "CHAR(7)")
    var colorHex: String = "#0047BA",

    @Column(name = "notas", length = 255)
    var notes: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    var status: LoanStatus = LoanStatus.ACTIVE,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
)

@Entity
@Table(name = "prestamo_pagos")
class LoanPaymentEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "prestamo_id", nullable = false)
    val loanId: Long,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "cuenta_id", nullable = false)
    val accountId: Long,

    @Column(name = "transaccion_id")
    val transactionId: Long? = null,

    @Column(name = "numero_cuota")
    val installmentNumber: Int? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_pago", nullable = false, length = 25)
    val paymentType: LoanPaymentType = LoanPaymentType.INSTALLMENT,

    @Column(name = "monto", nullable = false, precision = 19, scale = 4)
    val amount: BigDecimal,

    @Column(name = "moneda", nullable = false, columnDefinition = "CHAR(3)")
    val currency: String,

    @Column(name = "notas", length = 255)
    val notes: String? = null,

    @Column(name = "pagado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val paidAt: Instant = Instant.now()
)

@Entity
@Table(name = "tarjetas_credito")
class CreditCardEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "emisor", nullable = false, length = 80)
    var issuerName: String,

    @Column(name = "nombre", nullable = false, length = 120)
    var name: String,

    @Column(name = "ultimos_cuatro", columnDefinition = "CHAR(4)")
    var lastFourDigits: String? = null,

    @Column(name = "moneda", nullable = false, columnDefinition = "CHAR(3)")
    var currency: String = "PEN",

    @Column(name = "linea_credito", nullable = false, precision = 19, scale = 4)
    var creditLimit: BigDecimal,

    @Column(name = "deuda_actual", nullable = false, precision = 19, scale = 4)
    var usedAmount: BigDecimal = BigDecimal.ZERO,

    @Column(name = "dia_cierre", nullable = false)
    var closingDay: Int,

    @Column(name = "dia_pago", nullable = false)
    var paymentDueDay: Int,

    @Column(name = "tea", precision = 7, scale = 4)
    var tea: BigDecimal? = null,

    @Column(name = "color_hex", nullable = false, columnDefinition = "CHAR(7)")
    var colorHex: String = "#059669",

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    var status: CreditCardStatus = CreditCardStatus.ACTIVE,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
)

@Entity
@Table(name = "tarjeta_compras")
class CreditCardPurchaseEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "tarjeta_id", nullable = false)
    val cardId: Long,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "categoria_id")
    val categoryId: Long? = null,

    @Column(name = "comercio", nullable = false, length = 120)
    var merchant: String,

    @Column(name = "descripcion", nullable = false, length = 200)
    var description: String,

    @Column(name = "monto_total", nullable = false, precision = 19, scale = 4)
    val totalAmount: BigDecimal,

    @Column(name = "total_cuotas", nullable = false)
    val totalInstallments: Int = 1,

    @Column(name = "cuotas_pagadas", nullable = false)
    var paidInstallments: Int = 0,

    @Column(name = "cuota_mensual", nullable = false, precision = 19, scale = 4)
    val monthlyInstallment: BigDecimal,

    @Column(name = "tea", precision = 7, scale = 4)
    val tea: BigDecimal? = null,

    @Column(name = "saldo_pendiente", nullable = false, precision = 19, scale = 4)
    var remainingBalance: BigDecimal,

    @Column(name = "fecha_compra", nullable = false)
    val purchaseDate: LocalDate,

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    var status: CardPurchaseStatus = CardPurchaseStatus.ACTIVE,

    @Column(name = "notas", length = 255)
    val notes: String? = null,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now()
)

@Entity
@Table(name = "tarjeta_pagos")
class CreditCardPaymentEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "tarjeta_id", nullable = false)
    val cardId: Long,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "cuenta_id", nullable = false)
    val accountId: Long,

    @Column(name = "transaccion_id")
    val transactionId: Long? = null,

    @Column(name = "monto", nullable = false, precision = 19, scale = 4)
    val amount: BigDecimal,

    @Column(name = "moneda", nullable = false, columnDefinition = "CHAR(3)")
    val currency: String,

    @Column(name = "notas", length = 255)
    val notes: String? = null,

    @Column(name = "pagado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val paidAt: Instant = Instant.now()
)
