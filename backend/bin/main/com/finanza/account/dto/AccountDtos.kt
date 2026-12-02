package com.finanza.account.dto

import com.finanza.account.entity.AccountStatus
import com.finanza.account.entity.AccountType
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant

data class AccountDto(
    val id: Long,
    val name: String,
    val accountType: AccountType,
    val institutionName: String?,
    val currency: String,
    val initialBalance: BigDecimal,
    val currentBalance: BigDecimal,
    val allowNegative: Boolean,
    val colorHex: String,
    val iconName: String,
    val status: AccountStatus,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class AccountsSummaryDto(
    val baseCurrency: String,
    val totalBalanceInBaseCurrency: BigDecimal,
    val accounts: List<AccountDto>
)

data class CreateAccountRequest(
    @field:NotBlank(message = "El nombre de la cuenta es obligatorio")
    @field:Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres")
    val name: String,

    @field:NotNull(message = "El tipo de cuenta es obligatorio")
    val accountType: AccountType,

    @field:Size(max = 100, message = "La institución no puede exceder 100 caracteres")
    val institutionName: String? = null,

    @field:Size(min = 3, max = 3, message = "La moneda debe tener 3 caracteres ISO-4217")
    val currency: String = "PEN",

    @field:NotNull(message = "El saldo inicial es obligatorio")
    @field:DecimalMin(value = "0.0000", message = "El saldo inicial no puede ser negativo")
    val initialBalance: BigDecimal = BigDecimal.ZERO,

    val allowNegative: Boolean = false,

    @field:Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color HEX inválido")
    val colorHex: String = "#FF6B00",

    @field:Size(max = 50)
    val iconName: String = "account_balance_wallet"
)

data class UpdateAccountRequest(
    @field:NotBlank(message = "El nombre de la cuenta es obligatorio")
    @field:Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres")
    val name: String,

    @field:NotNull(message = "El tipo de cuenta es obligatorio")
    val accountType: AccountType,

    @field:Size(max = 100, message = "La institución no puede exceder 100 caracteres")
    val institutionName: String? = null,

    val allowNegative: Boolean = false,

    @field:Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color HEX inválido")
    val colorHex: String = "#FF6B00",

    @field:Size(max = 50)
    val iconName: String = "account_balance_wallet"
)
