package com.finanza.transaction.entity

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

enum class TransactionTypeCode {
    INCOME,
    EXPENSE,
    TRANSFER_OUT,
    TRANSFER_IN,
    SAVINGS_CONTRIBUTION,
    SAVINGS_WITHDRAWAL,
    REVERSAL_CREDIT,
    REVERSAL_DEBIT
}

enum class TransactionStatus {
    CONFIRMED,
    VOIDED
}

@Entity
@Table(name = "tipos_transaccion")
class TransactionTypeEntity(
    @Id
    val id: Short,

    @Enumerated(EnumType.STRING)
    @Column(name = "codigo", nullable = false, unique = true, length = 30)
    val code: TransactionTypeCode,

    @Column(name = "nombre", nullable = false, length = 60)
    val name: String,

    @Column(name = "signo_saldo", nullable = false, columnDefinition = "TINYINT")
    val balanceSign: Byte,

    @Column(name = "cuenta_en_ingresos_gastos", nullable = false)
    val countsInIncomeExpense: Boolean,

    @Column(name = "descripcion", length = 200)
    val description: String? = null
)

@Entity
@Table(name = "metodos_pago")
class PaymentMethodEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Short? = null,

    @Column(name = "codigo", nullable = false, unique = true, length = 30)
    val code: String,

    @Column(name = "nombre", nullable = false, length = 60)
    val name: String,

    @Column(name = "activo", nullable = false)
    val active: Boolean = true,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now()
)

@Entity
@Table(name = "transacciones")
class TransactionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "cuenta_id", nullable = false)
    var accountId: Long,

    @Column(name = "categoria_id")
    var categoryId: Long? = null,

    @Column(name = "tipo_transaccion_id", nullable = false)
    val transactionTypeId: Short,

    @Column(name = "metodo_pago_id")
    var paymentMethodId: Short? = null,

    @Column(name = "transferencia_id")
    val transferId: Long? = null,

    @Column(name = "transaccion_original_id")
    val originalTransactionId: Long? = null,

    @Column(name = "codigo_referencia", nullable = false, unique = true, columnDefinition = "CHAR(36)")
    val referenceCode: String,

    @Column(name = "monto", nullable = false, precision = 19, scale = 4)
    var amount: BigDecimal,

    @Column(name = "moneda", nullable = false, columnDefinition = "CHAR(3)")
    var currency: String,

    @Column(name = "tipo_cambio_a_base", nullable = false, precision = 19, scale = 8)
    var exchangeRateToBase: BigDecimal,

    @Column(name = "monto_base", nullable = false, precision = 19, scale = 4)
    var baseAmount: BigDecimal,

    @Column(name = "descripcion", nullable = false, length = 200)
    var description: String,

    @Column(name = "origen_o_comercio", length = 120)
    var sourceOrMerchant: String? = null,

    @Column(name = "notas", columnDefinition = "TEXT")
    var notes: String? = null,

    @Column(name = "url_comprobante", length = 500)
    var receiptUrl: String? = null,

    @Column(name = "tipo_mime_comprobante", length = 100)
    var receiptMimeType: String? = null,

    @Column(name = "fecha_transaccion", nullable = false, columnDefinition = "DATETIME(6)")
    var transactionDate: Instant,

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    var status: TransactionStatus = TransactionStatus.CONFIRMED,

    @Column(name = "anulado_en", columnDefinition = "DATETIME(6)")
    var voidedAt: Instant? = null,

    @Column(name = "motivo_anulacion", length = 255)
    var voidReason: String? = null,

    @Column(name = "creado_por", nullable = false)
    val createdBy: Long,

    @Column(name = "actualizado_por")
    var updatedBy: Long? = null,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
)
