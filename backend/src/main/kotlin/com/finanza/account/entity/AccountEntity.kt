package com.finanza.account.entity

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

enum class AccountType {
    CASH,
    SAVINGS,
    CHECKING,
    BANK,
    DIGITAL_WALLET,
    OTHER
}

enum class AccountStatus {
    ACTIVE,
    INACTIVE
}

@Entity
@Table(name = "cuentas")
class AccountEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "nombre", nullable = false, length = 100)
    var name: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_cuenta", nullable = false, length = 30)
    var accountType: AccountType,

    @Column(name = "nombre_institucion", length = 100)
    var institutionName: String? = null,

    @Column(name = "moneda", nullable = false, columnDefinition = "CHAR(3)")
    var currency: String = "PEN",

    @Column(name = "saldo_inicial", nullable = false, precision = 19, scale = 4)
    val initialBalance: BigDecimal,

    @Column(name = "saldo_actual", nullable = false, precision = 19, scale = 4)
    var currentBalance: BigDecimal,

    @Column(name = "permite_saldo_negativo", nullable = false)
    var allowNegative: Boolean = false,

    @Column(name = "color_hex", nullable = false, columnDefinition = "CHAR(7)")
    var colorHex: String = "#FF6B00",

    @Column(name = "nombre_icono", nullable = false, length = 50)
    var iconName: String = "account_balance_wallet",

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    var status: AccountStatus = AccountStatus.ACTIVE,

    @Version
    @Column(name = "version", nullable = false)
    var version: Long = 0,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
)
