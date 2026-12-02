package com.finanza.transfer.entity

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

enum class TransferStatus {
    CONFIRMED,
    VOIDED
}

@Entity
@Table(name = "transferencias")
class TransferEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "cuenta_origen_id", nullable = false)
    val sourceAccountId: Long,

    @Column(name = "cuenta_destino_id", nullable = false)
    val destinationAccountId: Long,

    @Column(name = "grupo_transferencia_id", nullable = false, unique = true, columnDefinition = "CHAR(36)")
    val transferGroupId: String,

    @Column(name = "monto_origen", nullable = false, precision = 19, scale = 4)
    val sourceAmount: BigDecimal,

    @Column(name = "moneda_origen", nullable = false, columnDefinition = "CHAR(3)")
    val sourceCurrency: String,

    @Column(name = "monto_destino", nullable = false, precision = 19, scale = 4)
    val destinationAmount: BigDecimal,

    @Column(name = "moneda_destino", nullable = false, columnDefinition = "CHAR(3)")
    val destinationCurrency: String,

    @Column(name = "tipo_cambio", nullable = false, precision = 19, scale = 8)
    val exchangeRate: BigDecimal,

    @Column(name = "descripcion", length = 200)
    val description: String? = null,

    @Column(name = "fecha_transferencia", nullable = false, columnDefinition = "DATETIME(6)")
    val transferDate: Instant,

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    var status: TransferStatus = TransferStatus.CONFIRMED,

    @Column(name = "anulado_en", columnDefinition = "DATETIME(6)")
    var voidedAt: Instant? = null,

    @Column(name = "motivo_anulacion", length = 255)
    var voidReason: String? = null,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
)
