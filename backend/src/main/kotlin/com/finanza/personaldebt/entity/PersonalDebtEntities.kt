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
    RECEIVABLE, // Me deben
    PAYABLE     // Debo
}

enum class PersonalDebtStatus {
    OPEN,
    SETTLED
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

    @Column(name = "monto_original", nullable = false, precision = 19, scale = 4)
    var originalAmount: BigDecimal,

    @Column(name = "saldo_pendiente", nullable = false, precision = 19, scale = 4)
    var remainingAmount: BigDecimal,

    @Column(name = "fecha_vencimiento")
    var dueDate: LocalDate? = null,

    @Column(name = "notas", length = 255)
    var notes: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    var status: PersonalDebtStatus = PersonalDebtStatus.OPEN,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
)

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
