package com.finanza.personaldebt.entity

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

enum class PersonalDebtDirection {
    RECEIVABLE, // Me deben (yo presté)
    PAYABLE     // Debo (me prestaron)
}

enum class PersonalDebtStatus {
    OPEN,
    SETTLED
}

enum class PersonalDebtInterestPeriod {
    NONE,     // Sin interés (0%)
    FIXED,    // Tasa única por todo el plazo (ej. 20% por X días)
    DAILY,    // Interés diario (% por día)
    WEEKLY,   // Interés semanal (% por semana)
    BIWEEKLY, // Interés quincenal (% cada 15 días)
    MONTHLY   // Interés mensual (% por mes)
}

@Entity
@Table(name = "deudas_personales")
class PersonalDebtEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "direccion", nullable = false, length = 20)
    var direction: PersonalDebtDirection,

    @Column(name = "contraparte", nullable = false, length = 100)
    var counterpartyName: String,

    @Column(name = "telefono", length = 30)
    var counterpartyPhone: String? = null,

    @Column(name = "concepto", nullable = false, length = 160)
    var concept: String,

    @Column(name = "moneda", nullable = false, columnDefinition = "CHAR(3)")
    var currency: String = "PEN",

    /** Capital prestado o recibido inicialmente (sin intereses). */
    @Column(name = "monto_original", nullable = false, precision = 19, scale = 4)
    var originalAmount: BigDecimal,

    /** Tasa de interés porcentual según modalidad (ej. 15.0000 = 15%). */
    @Column(name = "tasa_interes", nullable = false, precision = 7, scale = 4)
    var interestRatePct: BigDecimal = BigDecimal.ZERO,

    @Enumerated(EnumType.STRING)
    @Column(name = "modalidad_interes", nullable = false, length = 20)
    var interestPeriod: PersonalDebtInterestPeriod = PersonalDebtInterestPeriod.NONE,

    /** Cantidad de periodos acordados (semanas, quincenas, meses o días). */
    @Column(name = "cantidad_periodos", nullable = false)
    var termCount: Int = 1,

    /** Duración referencial del plazo en días (opcional). */
    @Column(name = "dias_plazo")
    var termDays: Int? = null,

    /** Interés monetario acumulado (ganancia o costo total del préstamo). */
    @Column(name = "monto_interes", nullable = false, precision = 19, scale = 4)
    var interestAmount: BigDecimal = BigDecimal.ZERO,

    /** Capital vivo pendiente que sigue generando interés en renovaciones. */
    @Column(name = "capital_pendiente", precision = 19, scale = 4)
    var remainingPrincipal: BigDecimal? = null,

    /** Fecha de inicio / desembolso del préstamo. */
    @Column(name = "fecha_inicio")
    var startDate: LocalDate? = null,

    /** Saldo pendiente total (capital + intereses - abonos). */
    @Column(name = "saldo_pendiente", nullable = false, precision = 19, scale = 4)
    var remainingAmount: BigDecimal,

    @Column(name = "fecha_vencimiento")
    var dueDate: LocalDate? = null,

    @Column(name = "notas", length = 255)
    var notes: String? = null,

    @Column(name = "cuenta_desembolso_id")
    var disbursementAccountId: Long? = null,

    @Column(name = "transaccion_desembolso_id")
    var disbursementTransactionId: Long? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    var status: PersonalDebtStatus = PersonalDebtStatus.OPEN,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
) {
    fun totalAmountDue(): BigDecimal = originalAmount.add(interestAmount)

    fun effectiveRemainingPrincipal(): BigDecimal =
        (remainingPrincipal ?: remainingAmount.min(originalAmount)).max(BigDecimal.ZERO)

    fun pendingInterestDue(): BigDecimal =
        remainingAmount.subtract(effectiveRemainingPrincipal()).max(BigDecimal.ZERO)
}

@Entity
@Table(name = "deuda_personal_abonos")
class PersonalDebtPaymentEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "deuda_id", nullable = false)
    val debtId: Long,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "cuenta_id")
    val accountId: Long? = null,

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
