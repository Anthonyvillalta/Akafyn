package com.finanza.savings.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

enum class SavingsGoalStatus {
    ACTIVE,
    COMPLETED,
    CANCELLED
}

enum class SavingsMovementKind {
    CONTRIBUTION,
    WITHDRAWAL
}

@Entity
@Table(name = "objetivos_ahorro")
class SavingsGoalEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "cuenta_vinculada_id")
    var linkedAccountId: Long? = null,

    @Column(name = "nombre", nullable = false, length = 120)
    var name: String,

    @Column(name = "monto_objetivo", nullable = false, precision = 19, scale = 4)
    var targetAmount: BigDecimal,

    @Column(name = "monto_actual", nullable = false, precision = 19, scale = 4)
    var currentAmount: BigDecimal = BigDecimal.ZERO.setScale(4),

    @Column(name = "moneda", nullable = false, columnDefinition = "CHAR(3)")
    var currency: String = "PEN",

    @Column(name = "fecha_objetivo")
    var targetDate: LocalDate? = null,

    @Column(name = "nombre_icono", nullable = false, length = 50)
    var iconName: String = "savings",

    @Column(name = "color_hex", nullable = false, columnDefinition = "CHAR(7)")
    var colorHex: String = "#FF6B00",

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    var status: SavingsGoalStatus = SavingsGoalStatus.ACTIVE,

    @Column(name = "completado_en", columnDefinition = "DATETIME(6)")
    var completedAt: Instant? = null,

    @Version
    @Column(name = "version", nullable = false)
    var version: Long = 0,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
)

@Entity
@Table(name = "aportes_ahorro")
class SavingsContributionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "objetivo_ahorro_id", nullable = false)
    val savingsGoalId: Long,

    @Column(name = "cuenta_id", nullable = false)
    val accountId: Long,

    @Column(name = "transaccion_id", nullable = false, unique = true)
    val transactionId: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_movimiento", nullable = false, length = 20)
    val movementKind: SavingsMovementKind,

    @Column(name = "monto", nullable = false, precision = 19, scale = 4)
    val amount: BigDecimal,

    @Column(name = "notas", length = 255)
    val notes: String? = null,

    @Column(name = "aportado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val contributedAt: Instant = Instant.now()
)
