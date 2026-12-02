package com.finanza.budget.entity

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

enum class BudgetPeriodType {
    WEEKLY,
    MONTHLY,
    CUSTOM
}

enum class BudgetStatus {
    ACTIVE,
    CLOSED,
    ARCHIVED
}

@Entity
@Table(name = "presupuestos")
class BudgetEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "categoria_id")
    var categoryId: Long? = null,

    @Column(name = "nombre", nullable = false, length = 100)
    var name: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_periodo", nullable = false, length = 20)
    var periodType: BudgetPeriodType,

    @Column(name = "monto_presupuestado", nullable = false, precision = 19, scale = 4)
    var budgetedAmount: BigDecimal,

    @Column(name = "moneda", nullable = false, columnDefinition = "CHAR(3)")
    var currency: String = "PEN",

    @Column(name = "fecha_inicio", nullable = false)
    var startDate: LocalDate,

    @Column(name = "fecha_fin", nullable = false)
    var endDate: LocalDate,

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    var status: BudgetStatus = BudgetStatus.ACTIVE,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
)

@Entity
@Table(name = "alertas_presupuesto")
class BudgetAlertLogEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "presupuesto_id", nullable = false)
    val budgetId: Long,

    @Column(name = "porcentaje_umbral", nullable = false)
    val thresholdPercent: Int,

    @Column(name = "disparado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val triggeredAt: Instant = Instant.now()
)
