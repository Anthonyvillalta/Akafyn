package com.finanza.recurring.entity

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

enum class RecurringFrequency {
    ONCE,
    DAILY,
    WEEKLY,
    BIWEEKLY,
    SEMI_MONTHLY,
    MONTHLY,
    SEMI_ANNUAL,
    YEARLY
}

enum class RecurringExecutionStatus {
    SUCCESS,
    FAILED,
    SKIPPED
}

@Entity
@Table(name = "transacciones_recurrentes")
class RecurringTransactionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "cuenta_id", nullable = false)
    var accountId: Long,

    @Column(name = "categoria_id", nullable = false)
    var categoryId: Long,

    @Column(name = "tipo_transaccion_id", nullable = false)
    val transactionTypeId: Short,

    @Column(name = "metodo_pago_id")
    var paymentMethodId: Short? = null,

    @Column(name = "titulo", nullable = false, length = 120)
    var title: String,

    @Column(name = "descripcion", length = 200)
    var description: String? = null,

    @Column(name = "monto", nullable = false, precision = 19, scale = 4)
    var amount: BigDecimal,

    @Column(name = "monto_segunda_fecha", precision = 19, scale = 4)
    var secondAmount: BigDecimal? = null,

    @Column(name = "moneda", nullable = false, columnDefinition = "CHAR(3)")
    var currency: String = "PEN",

    @Enumerated(EnumType.STRING)
    @Column(name = "frecuencia", nullable = false, length = 20)
    var frequency: RecurringFrequency,

    @Column(name = "valor_intervalo", nullable = false)
    var intervalValue: Int = 1,

    @Column(name = "dia_primera_fecha")
    var firstDayOfMonth: Int? = null,

    @Column(name = "mes_primera_fecha")
    var firstMonthOfYear: Int? = null,

    @Column(name = "dia_segunda_fecha")
    var secondDayOfMonth: Int? = null,

    @Column(name = "mes_segunda_fecha")
    var secondMonthOfYear: Int? = null,

    @Column(name = "fin_de_mes", nullable = false)
    var endOfMonth: Boolean = false,

    @Column(name = "porcentaje_primera_fecha", precision = 5, scale = 2)
    var firstSplitPercentage: BigDecimal? = null,

    @Column(name = "fecha_inicio", nullable = false)
    var startDate: LocalDate,

    @Column(name = "fecha_fin")
    var endDate: LocalDate? = null,

    @Column(name = "proxima_fecha_ejecucion", nullable = false)
    var nextExecutionDate: LocalDate,

    @Column(name = "activo", nullable = false)
    var active: Boolean = true,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
)

@Entity
@Table(name = "ejecuciones_recurrentes")
class RecurringExecutionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "transaccion_recurrente_id", nullable = false)
    val recurringTransactionId: Long,

    @Column(name = "transaccion_id")
    var transactionId: Long? = null,

    @Column(name = "fecha_programada", nullable = false)
    val scheduledDate: LocalDate,

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_ejecucion", nullable = false, length = 20)
    var executionStatus: RecurringExecutionStatus,

    @Column(name = "mensaje_error", columnDefinition = "TEXT")
    var errorMessage: String? = null,

    @Column(name = "ejecutado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val executedAt: Instant = Instant.now()
)
