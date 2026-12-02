package com.finanza.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Identidad Visual FINANZA: Azul Real Bancario + Naranja Vibrante sobre Blanco Limpio
val FinanzaRoyalBlueDark = Color(0xFF001F6B)
val FinanzaRoyalBlue = Color(0xFF002ED0)
val FinanzaRoyalBlueMid = Color(0xFF0A4AD9)
val FinanzaRoyalBlueBright = Color(0xFF2B62FF)
val FinanzaIceBlue = Color(0xFFEEF3FC)

val FinanzaSurfaceLight = Color(0xFFF4F6FB)
val FinanzaCardLight = Color(0xFFFFFFFF)
val FinanzaElevatedLight = Color(0xFFEEF3FC)
val FinanzaBorderLight = Color(0xFFE3EAF6)

val FinanzaDeepBlack = Color(0xFF081024)
val FinanzaSurfaceDark = Color(0xFF101B36)
val FinanzaElevatedDark = Color(0xFF18274B)
val FinanzaBorderDark = Color(0xFF253864)

val FinanzaOrange = Color(0xFFFF6B00)
val FinanzaOrangeBright = Color(0xFFFF8A1F)
val FinanzaOrangeMuted = Color(0x26FF6B00)

val FinanzaTextWhite = Color(0xFFF8FAFF)
val FinanzaTextGray = Color(0xFF9FB0D1)
val FinanzaTextDark = Color(0xFF0A1D56)
val FinanzaTextSlate = Color(0xFF5D6C89)

val FinanzaIncomeGreen = Color(0xFF16A34A)
val FinanzaIncomeSoft = Color(0xFFDCFCE7)
val FinanzaExpenseRed = Color(0xFFEF4444)
val FinanzaExpenseSoft = Color(0xFFFEE2E2)
val FinanzaWarningAmber = Color(0xFFF59E0B)
val FinanzaInfoBlue = Color(0xFF0A4AD9)

@Immutable
data class FinanzaExtendedColors(
    val background: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentSoft: Color,
    val brandBlue: Color,
    val brandBlueDark: Color,
    val brandBlueSoft: Color,
    val income: Color,
    val incomeSoft: Color,
    val expense: Color,
    val expenseSoft: Color,
    val warning: Color,
    val info: Color,
    val isDark: Boolean
)

val LightFinanzaColors = FinanzaExtendedColors(
    background = FinanzaSurfaceLight,
    surfaceCard = FinanzaCardLight,
    surfaceElevated = FinanzaElevatedLight,
    borderSubtle = FinanzaBorderLight,
    textPrimary = FinanzaTextDark,
    textSecondary = FinanzaTextSlate,
    accent = FinanzaOrange,
    accentSoft = Color(0x1FFF6B00),
    brandBlue = FinanzaRoyalBlue,
    brandBlueDark = FinanzaRoyalBlueDark,
    brandBlueSoft = FinanzaIceBlue,
    income = FinanzaIncomeGreen,
    incomeSoft = FinanzaIncomeSoft,
    expense = FinanzaExpenseRed,
    expenseSoft = FinanzaExpenseSoft,
    warning = FinanzaWarningAmber,
    info = FinanzaInfoBlue,
    isDark = false
)

val DarkFinanzaColors = FinanzaExtendedColors(
    background = FinanzaDeepBlack,
    surfaceCard = FinanzaSurfaceDark,
    surfaceElevated = FinanzaElevatedDark,
    borderSubtle = FinanzaBorderDark,
    textPrimary = FinanzaTextWhite,
    textSecondary = FinanzaTextGray,
    accent = FinanzaOrangeBright,
    accentSoft = FinanzaOrangeMuted,
    brandBlue = FinanzaRoyalBlueBright,
    brandBlueDark = FinanzaRoyalBlueDark,
    brandBlueSoft = Color(0xFF182A54),
    income = Color(0xFF22C55E),
    incomeSoft = Color(0x2922C55E),
    expense = Color(0xFFF87171),
    expenseSoft = Color(0x29F87171),
    warning = FinanzaWarningAmber,
    info = Color(0xFF60A5FA),
    isDark = true
)

val LocalFinanzaColors = staticCompositionLocalOf { LightFinanzaColors }
