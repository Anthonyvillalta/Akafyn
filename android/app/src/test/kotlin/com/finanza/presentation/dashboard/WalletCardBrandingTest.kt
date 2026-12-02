package com.finanza.presentation.dashboard

import com.finanza.core.designsystem.components.resolveWalletBankStyle
import com.finanza.domain.model.Account
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class WalletCardBrandingTest {

    private fun sampleAccount(
        name: String,
        institution: String?,
        type: String = "BANK",
        colorHex: String = "#002ED0"
    ) = Account(
        id = 1L,
        name = name,
        accountType = type,
        institutionName = institution,
        currency = "PEN",
        initialBalance = BigDecimal.ZERO,
        currentBalance = BigDecimal("500.00"),
        allowNegative = false,
        colorHex = colorHex,
        iconName = "account_balance",
        status = "ACTIVE"
    )

    @Test
    fun `detects Peruvian banks and wallets dynamically for leather wallet cards`() {
        assertEquals("BCP", resolveWalletBankStyle(sampleAccount("Cuenta Sueldo", "BCP")).brandTitle)
        assertEquals("Interbank", resolveWalletBankStyle(sampleAccount("Ahorros", "Interbank")).brandTitle)
        assertEquals("BBVA", resolveWalletBankStyle(sampleAccount("Cuenta BBVA", null)).brandTitle)
        assertEquals("Scotiabank", resolveWalletBankStyle(sampleAccount("Tarjeta", "Scotiabank")).brandTitle)
        assertEquals("Yape", resolveWalletBankStyle(sampleAccount("Mi Yape", "Yape", "DIGITAL_WALLET")).brandTitle)
        assertEquals("Plin", resolveWalletBankStyle(sampleAccount("Plin", "Plin", "DIGITAL_WALLET")).brandTitle)
        assertEquals("Efectivo", resolveWalletBankStyle(sampleAccount("Billetera", null, "CASH")).brandTitle)
        assertEquals("Caja Arequipa", resolveWalletBankStyle(sampleAccount("Ahorro", "Caja Arequipa")).brandTitle)
    }
}
