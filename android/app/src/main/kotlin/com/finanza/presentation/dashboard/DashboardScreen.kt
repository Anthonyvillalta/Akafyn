package com.finanza.presentation.dashboard

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.common.DateTimeUtils
import com.finanza.core.common.UiState
import com.finanza.core.designsystem.components.FinanzaCard
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.components.FinanzaTextField
import com.finanza.core.designsystem.components.resolveWalletBankStyle
import com.finanza.core.designsystem.components.charts.ChartLinePoint
import com.finanza.core.designsystem.components.charts.ChartSlice
import com.finanza.core.designsystem.components.charts.FinanzaDonutChart
import com.finanza.core.designsystem.components.charts.FinanzaLineChart
import com.finanza.core.designsystem.components.charts.sampleLineChartPoints
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaIceBlue
import com.finanza.core.designsystem.theme.FinanzaRoyalBlue
import com.finanza.core.designsystem.theme.FinanzaRoyalBlueDark
import com.finanza.core.designsystem.theme.FinanzaRoyalBlueMid
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.Account
import com.finanza.domain.model.DashboardSummary
import com.finanza.domain.model.ReportPeriodOption
import com.finanza.domain.model.SavingsGoal
import com.finanza.domain.model.TransactionItem
import com.finanza.presentation.onboarding.GuidedTourTarget
import com.finanza.presentation.onboarding.SetupChecklistCard
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    onQuickRegister: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenPay: () -> Unit = {},
    onOpenSavings: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMovements: () -> Unit,
    onOpenStatistics: () -> Unit = onOpenMovements,
    onOpenProfile: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenPersonalDebts: () -> Unit = {},
    isTourActive: Boolean = false,
    showSetupChecklist: Boolean = false,
    onRegisterTourBounds: (GuidedTourTarget, Rect) -> Unit = { _, _ -> },
    onReplayTour: () -> Unit = {},
    onDismissChecklist: () -> Unit = {},
    onDashboardContentReady: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    var showCustomDialog by remember { mutableStateOf(false) }
    var balanceVisible by rememberSaveable { mutableStateOf(true) }

    if (showCustomDialog) {
        var start by remember { mutableStateOf(state.customStartDate) }
        var end by remember { mutableStateOf(state.customEndDate) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            containerColor = colors.surfaceCard,
            title = { Text("Período personalizado", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FinanzaTextField(value = start, onValueChange = { start = it }, label = "Inicio (YYYY-MM-DD)")
                    FinanzaTextField(value = end, onValueChange = { end = it }, label = "Fin (YYYY-MM-DD)")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showCustomDialog = false
                    viewModel.applyCustomRange(start.trim(), end.trim())
                }) {
                    Text("Aplicar", color = colors.brandBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            }
        )
    }

    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        // Iconos blancos sobre el encabezado azul medianoche (como la Imagen 1)
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = false
        }
    }

    val content = state.contentState
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Franja fija de barra de estado en el mismo Azul Medianoche del Hero para evitar solapamientos al deslizar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF02113B))
                .statusBarsPadding()
        )

        if (content !is UiState.Success) {
            DashboardMidnightBalanceHero(
                userName = state.userName,
                balanceFormatted = "S/ 0.00",
                balanceVisible = true,
                trendBadgeText = "Cargando resumen...",
                accounts = emptyList(),
                unreadNotifications = state.unreadNotifications,
                onToggleVisibility = {},
                onOpenAccounts = onOpenAccounts,
                onOpenNotifications = onOpenNotifications,
                onOpenProfile = onOpenProfile
            )
            when (content) {
                is UiState.Loading -> FinanzaLoadingState()
                is UiState.Error -> FinanzaErrorState(message = content.message, onRetry = viewModel::loadDashboard)
                else -> Unit
            }
            return@Column
        }

        val summary = content.data
        val currency = summary.baseCurrency
        val listState = rememberLazyListState()
        val trendBadgeText = remember(summary.totalAccountsBalance, summary.totalIncome, summary.totalExpense, currency) {
            buildMonthlyTrendBadgeText(
                totalBalance = summary.totalAccountsBalance,
                totalIncome = summary.totalIncome,
                totalExpense = summary.totalExpense,
                currency = currency
            )
        }

        LaunchedEffect(Unit) {
            onDashboardContentReady()
        }

        LaunchedEffect(isTourActive) {
            if (isTourActive) {
                listState.animateScrollToItem(0)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds(),
            contentPadding = PaddingValues(top = 0.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Midnight Glass full-bleed con balance centrado en dos tonos, badge mensual y abanico de tarjetas translúcidas
            item {
                DashboardMidnightBalanceHero(
                    userName = state.userName,
                    balanceFormatted = if (balanceVisible) {
                        CurrencyFormatter.format(summary.totalAccountsBalance, currency)
                    } else {
                        "${CurrencyFormatter.symbolFor(currency)} ••••••"
                    },
                    balanceVisible = balanceVisible,
                    trendBadgeText = trendBadgeText,
                    accounts = summary.accounts,
                    unreadNotifications = state.unreadNotifications,
                    onToggleVisibility = { balanceVisible = !balanceVisible },
                    onOpenAccounts = onOpenAccounts,
                    onOpenNotifications = onOpenNotifications,
                    onOpenProfile = onOpenProfile,
                    modifier = Modifier.onGloballyPositioned {
                        onRegisterTourBounds(GuidedTourTarget.BALANCE_CARD, it.boundsInRoot())
                    }
                )
            }

            // 2. Cuadrícula de 4 Accesos Rápidos en armonía Midnight Glass con el Hero de Saldo disponible
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .onGloballyPositioned {
                            onRegisterTourBounds(GuidedTourTarget.QUICK_ACTIONS, it.boundsInRoot())
                        },
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickBankTile(
                        icon = Icons.Rounded.SwapHoriz,
                        label = "Transferir",
                        onClick = onOpenTransfers,
                        modifier = Modifier.weight(1f)
                    )
                    QuickBankTile(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        label = "Pagar",
                        onClick = onOpenPay,
                        modifier = Modifier.weight(1f)
                    )
                    QuickBankTile(
                        icon = Icons.Rounded.CreditCard,
                        label = "Mis cuentas",
                        onClick = onOpenAccounts,
                        modifier = Modifier.weight(1f)
                    )
                    QuickBankTile(
                        icon = Icons.Rounded.Payments,
                        label = "Registrar",
                        onClick = onQuickRegister,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2.5 Checklist interactiva de primeros pasos (se oculta automáticamente durante el tour o al completar los 3 pasos)
            if (showSetupChecklist && !isTourActive) {
                item {
                    SetupChecklistCard(
                        hasAccount = summary.accounts.isNotEmpty(),
                        hasTransaction = summary.recentTransactions.isNotEmpty(),
                        hasSavingsGoal = summary.savingsGoals.isNotEmpty(),
                        onCreateAccount = onOpenAccounts,
                        onCreateTransaction = onQuickRegister,
                        onCreateSavingsGoal = onOpenSavings,
                        onReplayTour = onReplayTour,
                        onDismiss = onDismissChecklist,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 3. Tarjeta Bento blanca moderna de Metas de ahorro ("Organiza tus finanzas") con anillo de progreso
            item {
                OrganizeFinancesPromoBanner(
                    goals = summary.savingsGoals,
                    totalSavedFormatted = if (balanceVisible) {
                        CurrencyFormatter.format(summary.totalSavingsBalance, currency)
                    } else {
                        "${CurrencyFormatter.symbolFor(currency)} ••••"
                    },
                    onCreateGoal = onOpenSavings,
                    modifier = Modifier
                        .padding(horizontal = 18.dp)
                        .onGloballyPositioned {
                            onRegisterTourBounds(GuidedTourTarget.SAVINGS_BANNER, it.boundsInRoot())
                        }
                )
            }

            // 3.5 Accesos inteligentes v2.0: Calendario 30d, Salud mensual & Deudas personales
            item {
                FinancialIntelligenceStrip(
                    onOpenCalendar = onOpenCalendar,
                    onOpenInsights = onOpenInsights,
                    onOpenPersonalDebts = onOpenPersonalDebts,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }

        // 4. Tarjeta Bento blanca moderna "Ingresos y gastos" con anillo dual interactivo y balance neto
        item {
            val totalIncomeVal = summary.totalIncome.toDouble().coerceAtLeast(0.0)
            val totalExpenseVal = summary.totalExpense.toDouble().coerceAtLeast(0.0)
            val totalFlow = totalIncomeVal + totalExpenseVal
            val incomeShare = if (totalFlow > 0.0) (totalIncomeVal / totalFlow).toFloat().coerceIn(0f, 1f) else 0f
            val expenseShare = if (totalFlow > 0.0) (totalExpenseVal / totalFlow).toFloat().coerceIn(0f, 1f) else 0f
            val netAmount = summary.totalIncome.subtract(summary.totalExpense)
            val masked = "${CurrencyFormatter.symbolFor(currency)} ••••"

            IncomeExpenseCard(
                totalIncome = if (balanceVisible) CurrencyFormatter.format(summary.totalIncome, currency) else masked,
                totalExpense = if (balanceVisible) CurrencyFormatter.format(summary.totalExpense, currency) else masked,
                netBalance = if (balanceVisible) CurrencyFormatter.format(netAmount, currency, showSign = true) else masked,
                balanceVisible = balanceVisible,
                netSign = netAmount.signum(),
                incomeShare = incomeShare,
                expenseShare = expenseShare,
                selectedPeriod = state.selectedPeriod,
                onSelectPeriod = { option ->
                    if (option == ReportPeriodOption.CUSTOM) {
                        showCustomDialog = true
                    } else {
                        viewModel.selectPeriod(option)
                    }
                },
                modifier = Modifier.padding(horizontal = 18.dp)
            )
        }

        // 5. Tarjeta Bento blanca moderna "Evolución del saldo" con curva azul cobalto interactiva
        item {
            BalanceEvolutionCard(
                points = summary.balanceEvolution.map { ChartLinePoint(it.label, it.balance.toFloat()) },
                currency = currency,
                balanceVisible = balanceVisible,
                onViewDetail = onOpenStatistics,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
        }

        // 6. Tarjeta Bento blanca moderna "Mis cuentas" con carrusel metálico y distribución de liquidez
        if (summary.accounts.isNotEmpty()) {
            item {
                DashboardMyAccountsBentoCard(
                    accounts = summary.accounts,
                    baseCurrency = currency,
                    totalAccountsBalance = summary.totalAccountsBalance,
                    balanceVisible = balanceVisible,
                    onOpenAccounts = onOpenAccounts,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }
        }

        // 7. Tarjeta Bento blanca moderna "Gastos por categoría" (Donut interactivo + filas a ancho completo)
        if (summary.expensesByCategory.isNotEmpty()) {
            item {
                val maskedExp = "${CurrencyFormatter.symbolFor(currency)} ••••"
                val categorySlices = summary.expensesByCategory.map {
                    ChartSlice(
                        label = it.categoryName,
                        value = it.amount.toFloat(),
                        color = parseSafeColor(it.colorHex, Color(0xFF0047BA)),
                        formattedValue = if (balanceVisible) CurrencyFormatter.format(it.amount, currency) else maskedExp,
                        subtitle = if (it.transactionCount == 1) "1 movimiento" else "${it.transactionCount} movimientos"
                    )
                }
                ExpensesByCategoryCard(
                    slices = categorySlices,
                    totalExpenseFormatted = if (balanceVisible) CurrencyFormatter.format(summary.totalExpense, currency) else maskedExp,
                    balanceVisible = balanceVisible,
                    onViewDetail = onOpenStatistics,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }
        }

        // 8. Tarjeta Bento blanca moderna "Objetivos de ahorro" con resumen Midnight Glass y progreso animado
        if (summary.savingsGoals.isNotEmpty()) {
            item {
                DashboardSavingsGoalsBentoCard(
                    goals = summary.savingsGoals,
                    baseCurrency = currency,
                    totalSavingsBalance = summary.totalSavingsBalance,
                    balanceVisible = balanceVisible,
                    onOpenSavings = onOpenSavings,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }
        }

        // 9. Tarjeta Bento blanca moderna "Últimos movimientos" con filtros rápidos y agrupación por día
        item {
            RecentMovementsCard(
                transactions = summary.recentTransactions.take(12),
                balanceVisible = balanceVisible,
                onOpenMovements = onOpenMovements,
                onQuickRegister = onQuickRegister,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
        }
    }
    }
}

private fun buildMonthlyTrendBadgeText(
    totalBalance: BigDecimal,
    totalIncome: BigDecimal,
    totalExpense: BigDecimal,
    currency: String
): String {
    val net = totalIncome.subtract(totalExpense)
    val prevBalance = totalBalance.subtract(net)
    return when {
        prevBalance > BigDecimal.ZERO && net.compareTo(BigDecimal.ZERO) != 0 -> {
            val pct = net.abs()
                .multiply(BigDecimal("100"))
                .divide(prevBalance, 2, java.math.RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
            if (net > BigDecimal.ZERO) "↗ $pct% este mes" else "↘ $pct% este mes"
        }
        totalIncome > BigDecimal.ZERO -> {
            val retention = net
                .multiply(BigDecimal("100"))
                .divide(totalIncome, 1, java.math.RoundingMode.HALF_UP)
            if (retention >= BigDecimal.ZERO) {
                "↗ ${retention.stripTrailingZeros().toPlainString()}% ahorro este mes"
            } else {
                "↘ ${CurrencyFormatter.format(net.abs(), currency)} este mes"
            }
        }
        totalExpense > BigDecimal.ZERO -> "↘ ${CurrencyFormatter.format(totalExpense, currency)} este mes"
        else -> "Tu resumen de este mes"
    }
}

/**
 * Hero principal estilo banca moderna (Midnight-to-Cobalt Glass):
 * - Fondo degradado Azul Medianoche -> Azul Real luminoso con esquinas inferiores curvas.
 * - Barra superior minimalista: Avatar circular (Perfil) a la izquierda + Campana translúcida a la derecha.
 * - Balance centrado de gran escala con decimales atenuados + píldora translúcida de tendencia mensual.
 * - Abanico inferior de 3 tarjetas translúcidas apiladas dinámicas (tocarlas abre Mis cuentas).
 */
@Composable
private fun DashboardMidnightBalanceHero(
    userName: String,
    balanceFormatted: String,
    balanceVisible: Boolean,
    trendBadgeText: String,
    accounts: List<Account>,
    unreadNotifications: Long,
    onToggleVisibility: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cleanName = userName.ifBlank { "Akafyn" }
    val initials = remember(cleanName) {
        cleanName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "FN" }
    }
    val activeAccounts = remember(accounts) {
        val active = accounts.filter { it.status == "ACTIVE" }
        active.ifEmpty { accounts }
    }
    val primaryAccount = activeAccounts.firstOrNull()
    val primaryStyle = remember(primaryAccount) {
        primaryAccount?.let { resolveWalletBankStyle(it) }
    }
    val heroShape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)

    // Separa enteros (blanco puro) y decimales (.10 atenuados) como en la referencia
    val balanceAnnotated = remember(balanceFormatted, balanceVisible) {
        val dotIndex = if (balanceVisible) balanceFormatted.lastIndexOf('.') else -1
        buildAnnotatedString {
            if (dotIndex > 0) {
                withStyle(SpanStyle(color = Color.White)) {
                    append(balanceFormatted.substring(0, dotIndex))
                }
                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.46f))) {
                    append(balanceFormatted.substring(dotIndex))
                }
            } else {
                withStyle(SpanStyle(color = Color.White)) {
                    append(balanceFormatted)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = heroShape,
                ambientColor = FinanzaRoyalBlueDark.copy(alpha = 0.28f),
                spotColor = FinanzaRoyalBlueDark.copy(alpha = 0.34f)
            )
            .clip(heroShape)
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF02113B),
                        0.36f to Color(0xFF03236B),
                        0.74f to Color(0xFF0047BA),
                        1.00f to Color(0xFF1F74E6)
                    )
                )
            )
    ) {
        // Resplandor atmosférico azul luminoso detrás de las tarjetas translúcidas
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF4CA2FF).copy(alpha = 0.42f),
                        Color(0xFF1B68E0).copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.50f, size.height * 0.88f),
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * 0.50f, size.height * 0.88f)
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Barra superior minimalista: Avatar circular (Perfil) + Campana translúcida (Notificaciones)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile),
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.34f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenNotifications),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notificaciones",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            if (unreadNotifications > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(8.5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF22C55E))
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Etiqueta centrada "Saldo disponible" + ojo sutil de privacidad
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onToggleVisibility)
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Saldo disponible",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.72f),
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (balanceVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = if (balanceVisible) "Ocultar saldo" else "Mostrar saldo",
                    tint = Color.White.copy(alpha = 0.56f),
                    modifier = Modifier.size(15.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 3. Monto principal centrado de gran escala con decimales translúcidos
            Text(
                text = balanceAnnotated,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.2).sp,
                    fontFeatureSettings = "tnum"
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Píldora translúcida centrada de variación mensual
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Text(
                    text = trendBadgeText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            // 5. Abanico inferior de 3 tarjetas translúcidas apiladas dinámicas (tocarlas abre Mis cuentas)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp)
                    .clickable(onClick = onOpenAccounts)
            ) {
                // Tarjeta trasera (capa 3)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 42.dp)
                        .height(114.dp)
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.11f),
                                    Color.White.copy(alpha = 0.03f)
                                )
                            )
                        )
                )

                // Tarjeta intermedia (capa 2)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, start = 28.dp, end = 28.dp)
                        .height(100.dp)
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.18f),
                                    Color.White.copy(alpha = 0.06f)
                                )
                            )
                        )
                )

                // Tarjeta frontal de vidrio azul translúcido con la cuenta real del usuario
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 28.dp, start = 16.dp, end = 16.dp)
                        .height(86.dp),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF4F96E8).copy(alpha = 0.62f),
                                        Color(0xFF6BB0F5).copy(alpha = 0.50f),
                                        Color(0xFF84C1FB).copy(alpha = 0.44f)
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(700f, 260f)
                                )
                            )
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (primaryAccount != null) {
                                        "•••• ${primaryAccount.name}"
                                    } else {
                                        "•••• Agrega tu cuenta"
                                    },
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (primaryAccount != null) {
                                    Spacer(modifier = Modifier.width(12.dp))
                                    val extraCount = (activeAccounts.size - 1).coerceAtLeast(0)
                                    Text(
                                        text = if (extraCount > 0) "${primaryAccount.currency} • +$extraCount" else primaryAccount.currency,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.72f),
                                        maxLines = 1
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = (primaryStyle?.brandTitle ?: "AKAFYN").uppercase(),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontStyle = FontStyle.Italic,
                                letterSpacing = 0.6.sp,
                                color = Color.White.copy(alpha = 0.60f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickBankTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 110),
        label = "quickTileScale"
    )

    Surface(
        modifier = modifier
            .height(94.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (isPressed) 2.dp else 8.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = Color(0xFF03236B).copy(alpha = 0.09f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.12f)
            )
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE3ECFA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Medallón circular Midnight-to-Cobalt Glass (eco directo del Hero Saldo disponible)
            Surface(
                modifier = Modifier
                    .size(46.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        ambientColor = Color(0xFF0047BA).copy(alpha = 0.28f),
                        spotColor = Color(0xFF0047BA).copy(alpha = 0.34f)
                    ),
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to Color(0xFF02113B),
                                    0.45f to Color(0xFF03236B),
                                    1.00f to Color(0xFF1F74E6)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // Resplandor inferior azul luminoso idéntico al del Hero principal
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF4CA2FF).copy(alpha = 0.45f), Color.Transparent),
                                center = Offset(size.width * 0.50f, size.height * 0.92f),
                                radius = size.width * 0.65f
                            ),
                            radius = size.width * 0.65f,
                            center = Offset(size.width * 0.50f, size.height * 0.92f)
                        )
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Text(
                text = label,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 11.sp,
                color = Color(0xFF061B4E),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OrganizeFinancesPromoBanner(
    goals: List<SavingsGoal>,
    totalSavedFormatted: String,
    onCreateGoal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 110),
        label = "organizeBannerScale"
    )
    val cardShape = RoundedCornerShape(26.dp)

    val hasGoals = goals.isNotEmpty()
    val totalTarget = remember(goals) { goals.fold(BigDecimal.ZERO) { acc, g -> acc.add(g.targetAmount) } }
    val totalCurrent = remember(goals) { goals.fold(BigDecimal.ZERO) { acc, g -> acc.add(g.currentAmount) } }
    val overallProgress = if (totalTarget > BigDecimal.ZERO) {
        totalCurrent.divide(totalTarget, 4, java.math.RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    } else 0.34f
    val overallPct = (overallProgress * 100f).toInt().coerceIn(0, 100)
    val featuredGoal = goals.firstOrNull { it.status != "COMPLETED" } ?: goals.firstOrNull()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (isPressed) 3.dp else 8.dp,
                shape = cardShape,
                ambientColor = Color(0xFF03236B).copy(alpha = 0.08f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.11f)
            )
            .clip(cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onCreateGoal
            ),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE3ECFA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Anillo escultórico de avance Midnight-to-Azure
                Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 5.5.dp.toPx()
                        val inset = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(
                            color = Color(0xFFEAF2FF),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(Color(0xFF03236B), Color(0xFF0047BA), Color(0xFF4CA2FF), Color(0xFF03236B))
                            ),
                            startAngle = -90f,
                            sweepAngle = (overallProgress * 360f).coerceAtLeast(18f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    if (hasGoals) {
                        Text(
                            text = "$overallPct%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color(0xFF061B4E)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = Color(0xFF0047BA),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "METAS DE AHORRO",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = Color(0xFF1F74E6)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (hasGoals) "Tus metas de ahorro" else "Organiza tus finanzas",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        color = Color(0xFF061B4E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (hasGoals) {
                            val label = if (goals.size == 1) "1 meta" else "${goals.size} metas"
                            "$label • Ahorrado: $totalSavedFormatted"
                        } else {
                            "Separa tu dinero en metas y cumple cada objetivo."
                        },
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        lineHeight = 15.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Botón circular Midnight-to-Cobalt (mismo lenguaje que los medallones rápidos)
                Surface(
                    modifier = Modifier
                        .size(42.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = Color(0xFF0047BA).copy(alpha = 0.28f),
                            spotColor = Color(0xFF0047BA).copy(alpha = 0.34f)
                        ),
                    shape = CircleShape,
                    color = Color.Transparent
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF02113B), Color(0xFF03236B), Color(0xFF1F74E6))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (hasGoals) Icons.AutoMirrored.Rounded.KeyboardArrowRight else Icons.Rounded.Add,
                            contentDescription = if (hasGoals) "Ver metas" else "Crear meta",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (featuredGoal != null) {
                val featProgress = (featuredGoal.progressPercentage.toFloat() / 100f).coerceIn(0f, 1f)
                val featPct = featuredGoal.progressPercentage.setScale(0, java.math.RoundingMode.HALF_UP)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF4F8FF),
                    border = BorderStroke(1.dp, Color(0xFFE6EEFB))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = featuredGoal.name,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF061B4E),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "$featPct%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color(0xFF0047BA)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFDCE8FC))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = featProgress.coerceAtLeast(if (featProgress > 0f) 0.04f else 0f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(listOf(Color(0xFF03236B), Color(0xFF1F74E6)))
                                    )
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Emergencia", "Viaje", "Auto").forEach { idea ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFF2F6FE),
                            border = BorderStroke(1.dp, Color(0xFFE2ECFC))
                        ) {
                            Text(
                                text = idea,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF03236B),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Crear meta >",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F74E6),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun IncomeExpenseCard(
    totalIncome: String,
    totalExpense: String,
    netBalance: String,
    balanceVisible: Boolean,
    netSign: Int,
    incomeShare: Float,
    expenseShare: Float,
    selectedPeriod: ReportPeriodOption,
    onSelectPeriod: (ReportPeriodOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    var expanded by remember { mutableStateOf(false) }

    val pillLabel = when (selectedPeriod) {
        ReportPeriodOption.THIS_WEEK -> "Semana"
        ReportPeriodOption.THIS_MONTH -> "Este mes"
        ReportPeriodOption.LAST_3_MONTHS -> "3 meses"
        ReportPeriodOption.THIS_YEAR -> "Este año"
        ReportPeriodOption.CUSTOM -> "Fechas"
    }

    val hasFlow = incomeShare > 0.001f || expenseShare > 0.001f
    val incomePct = (incomeShare * 100f).toInt().coerceIn(0, 100)
    val expensePct = (expenseShare * 100f).toInt().coerceIn(0, 100)

    // Texto central del anillo: % libre/retenido si hay superávit, o % de gasto
    val (ringCenterValue, ringCenterLabel, ringCenterColor) = when {
        !hasFlow -> Triple("0%", "sin flujo", colors.textSecondary)
        incomeShare > 0.001f && netSign >= 0 -> {
            val savedPct = (((incomeShare - expenseShare) / incomeShare) * 100f).toInt().coerceIn(0, 100)
            Triple("$savedPct%", "libre", Color(0xFF061B4E))
        }
        incomeShare <= 0.001f -> Triple("100%", "gastos", Color(0xFFE11D48))
        else -> Triple("$expensePct%", "gastos", Color(0xFFE11D48))
    }

    val netValueColor = when {
        netSign > 0 -> Color(0xFF059669)
        netSign < 0 -> Color(0xFFE11D48)
        else -> Color(0xFF061B4E)
    }

    val netAnnotated = remember(netBalance, balanceVisible, netValueColor) {
        val dotIndex = if (balanceVisible) netBalance.lastIndexOf('.') else -1
        buildAnnotatedString {
            if (dotIndex > 0) {
                withStyle(SpanStyle(color = netValueColor)) {
                    append(netBalance.substring(0, dotIndex))
                }
                withStyle(SpanStyle(color = netValueColor.copy(alpha = 0.56f))) {
                    append(netBalance.substring(dotIndex))
                }
            } else {
                withStyle(SpanStyle(color = netValueColor)) {
                    append(netBalance)
                }
            }
        }
    }

    val cardShape = RoundedCornerShape(26.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = cardShape,
                ambientColor = Color(0xFF03236B).copy(alpha = 0.08f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.11f)
            ),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE3ECFA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            // 1. Encabezado limpio estilo editorial neo-banco + selector en píldora azul hielo
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FLUJO FINANCIERO",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = Color(0xFF1F74E6)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Ingresos y gastos",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        color = Color(0xFF061B4E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { expanded = true },
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFF2F6FE),
                        border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = pillLabel,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.sp,
                                color = Color(0xFF03236B),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Cambiar período",
                                tint = Color(0xFF03236B),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        containerColor = colors.surfaceCard
                    ) {
                        ReportPeriodOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (option == ReportPeriodOption.THIS_WEEK) "Esta semana" else option.label,
                                        color = if (option == selectedPeriod) colors.brandBlue else colors.textPrimary,
                                        fontWeight = if (option == selectedPeriod) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    expanded = false
                                    onSelectPeriod(option)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 2. Bloque analítico central: Anillo dual escultórico (izq) + Métricas limpias (der)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(98.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 9.dp.toPx()
                        val inset = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        val topLeft = Offset(inset, inset)

                        // Pista base azul hielo suave
                        drawArc(
                            color = Color(0xFFEAF2FF),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )

                        if (hasFlow) {
                            val bothPresent = incomeShare > 0.001f && expenseShare > 0.001f
                            val gapDeg = if (bothPresent) 12f else 0f
                            val availDeg = 360f - (if (bothPresent) gapDeg * 2f else 0f)

                            if (incomeShare > 0.001f) {
                                val incSweep = (incomeShare * availDeg).coerceAtLeast(8f)
                                drawArc(
                                    color = Color(0xFF10B981),
                                    startAngle = -90f,
                                    sweepAngle = incSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }

                            if (expenseShare > 0.001f) {
                                val incSweep = if (bothPresent) (incomeShare * availDeg).coerceAtLeast(8f) else 0f
                                val expStart = -90f + incSweep + gapDeg
                                val expSweep = (expenseShare * availDeg).coerceAtLeast(8f)
                                drawArc(
                                    color = Color(0xFFF43F5E),
                                    startAngle = expStart,
                                    sweepAngle = expSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = ringCenterValue,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = ringCenterColor,
                            maxLines = 1
                        )
                        Text(
                            text = ringCenterLabel,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IncomeExpenseMetricRow(
                        label = "Ingresos",
                        amount = totalIncome,
                        percentText = if (hasFlow) "↗ $incomePct%" else null,
                        barColors = listOf(Color(0xFF34D399), Color(0xFF059669)),
                        pillBg = Color(0xFFE6F9F0),
                        pillFg = Color(0xFF059669)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0xFFEEF3FB))
                    )
                    IncomeExpenseMetricRow(
                        label = "Gastos",
                        amount = totalExpense,
                        percentText = if (hasFlow) "↘ $expensePct%" else null,
                        barColors = listOf(Color(0xFFFB7185), Color(0xFFE11D48)),
                        pillBg = Color(0xFFFFF0F3),
                        pillFg = Color(0xFFE11D48)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Franja inferior limpia de Balance neto (en armonía Midnight Glass)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFF4F8FF),
                border = BorderStroke(1.dp, Color(0xFFE5EEFB))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF02113B), Color(0xFF03236B), Color(0xFF1F74E6))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Balance neto",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF061B4E)
                        )
                    }

                    Text(
                        text = netAnnotated,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun IncomeExpenseMetricRow(
    label: String,
    amount: String,
    percentText: String?,
    barColors: List<Color>,
    pillBg: Color,
    pillFg: Color
) {
    val colors = FinanzaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(barColors))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary,
                    maxLines = 1
                )
                if (percentText != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = pillBg
                    ) {
                        Text(
                            text = percentText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = pillFg,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    fontFeatureSettings = "tnum"
                ),
                color = Color(0xFF061B4E),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BalanceEvolutionCard(
    points: List<ChartLinePoint>,
    currency: String,
    balanceVisible: Boolean,
    onViewDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    val plotted = remember(points) { sampleLineChartPoints(points, maxPoints = 45) }
    var selectedIndex by remember(plotted) {
        mutableStateOf((plotted.lastIndex).coerceAtLeast(0))
    }

    val safeIndex = selectedIndex.coerceIn(0, (plotted.lastIndex).coerceAtLeast(0))
    val activePoint = plotted.getOrNull(safeIndex)
    val firstValue = plotted.firstOrNull()?.value ?: 0f
    val activeValue = activePoint?.value ?: 0f
    val delta = activeValue - firstValue

    val pctSuffix = remember(firstValue, delta) {
        if (abs(firstValue) > 0.005f && abs(delta) > 0.005f) {
            val pct = (delta / abs(firstValue)) * 100f
            val sign = if (pct >= 0f) "+" else ""
            String.format(Locale.US, " (%s%.1f%%)", sign, pct)
        } else {
            ""
        }
    }

    val maskedAmount = remember(currency) { "${CurrencyFormatter.symbolFor(currency)} ••••" }
    val activeAmountText = if (balanceVisible) {
        CurrencyFormatter.format(BigDecimal.valueOf(activeValue.toDouble()), currency)
    } else {
        maskedAmount
    }
    val deltaText = CurrencyFormatter.format(BigDecimal.valueOf(delta.toDouble()), currency, showSign = true)
    val (deltaBg, deltaFg, deltaLabel) = when {
        delta > 0.005f -> Triple(
            Color(0xFFE6F9F0),
            Color(0xFF059669),
            if (balanceVisible) "↗ $deltaText$pctSuffix" else "↗ ••••"
        )
        delta < -0.005f -> Triple(
            Color(0xFFFFF0F3),
            Color(0xFFE11D48),
            if (balanceVisible) "↘ $deltaText$pctSuffix" else "↘ ••••"
        )
        else -> Triple(Color(0xFFEEF4FF), Color(0xFF1F74E6), "• Sin variación")
    }

    val activeAmountAnnotated = remember(activeAmountText, balanceVisible) {
        twoToneAmountString(activeAmountText, Color(0xFF061B4E), 0.38f, balanceVisible)
    }

    val minIndexed = remember(plotted) {
        plotted.withIndex().minByOrNull { it.value.value }
    }
    val maxIndexed = remember(plotted) {
        var best: IndexedValue<ChartLinePoint>? = null
        plotted.forEachIndexed { idx, pt ->
            if (best == null || pt.value >= best!!.value.value) {
                best = IndexedValue(idx, pt)
            }
        }
        best
    }

    val cardShape = RoundedCornerShape(28.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = cardShape,
                ambientColor = Color(0xFF03236B).copy(alpha = 0.09f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.12f)
            ),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2ECFA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            // 1. Encabezado neo-banco con medallón Midnight Glass + píldora "Ver detalle >"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .shadow(
                            elevation = 5.dp,
                            shape = CircleShape,
                            ambientColor = Color(0xFF0047BA).copy(alpha = 0.28f),
                            spotColor = Color(0xFF0047BA).copy(alpha = 0.30f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoGraph,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(11.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TENDENCIA PATRIMONIAL",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = Color(0xFF1F74E6)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "Evolución del saldo",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        color = Color(0xFF061B4E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onViewDetail),
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFF2F6FE),
                    border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ver detalle",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            color = Color(0xFF03236B),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Ver detalle de estadísticas",
                            tint = Color(0xFF03236B),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (plotted.isNotEmpty() && activePoint != null) {
                Spacer(modifier = Modifier.height(16.dp))

                // 2. KPI editorial grande en dos tonos + cinta limpia de variación y fecha
                Text(
                    text = activeAmountAnnotated,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.9).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(7.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = deltaBg
                    ) {
                        Text(
                            text = deltaLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = deltaFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.5.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF38BDF8))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Al ${activePoint.label}",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Curva luminosa en lente de cristal con tooltip flotante Midnight Glass y arrastre háptico
            FinanzaLineChart(
                points = plotted,
                selectedIndex = safeIndex,
                onSelectIndex = { selectedIndex = it },
                tooltipTextProvider = { pt ->
                    val amt = if (balanceVisible) {
                        CurrencyFormatter.format(BigDecimal.valueOf(pt.value.toDouble()), currency)
                    } else {
                        maskedAmount
                    }
                    "${pt.label} · $amt"
                }
            )

            // 4. Dos mini-tarjetas Bento interactivas (Mínimo y Máximo) con salto directo en la curva
            if (minIndexed != null && maxIndexed != null) {
                Spacer(modifier = Modifier.height(14.dp))
                val minFormatted = if (balanceVisible) {
                    CurrencyFormatter.format(BigDecimal.valueOf(minIndexed.value.value.toDouble()), currency)
                } else {
                    maskedAmount
                }
                val maxFormatted = if (balanceVisible) {
                    CurrencyFormatter.format(BigDecimal.valueOf(maxIndexed.value.value.toDouble()), currency)
                } else {
                    maskedAmount
                }
                val distinctExtremes = minIndexed.index != maxIndexed.index

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BalanceExtremeBentoTile(
                        label = "Mínimo",
                        dateLabel = minIndexed.value.label,
                        amount = minFormatted,
                        balanceVisible = balanceVisible,
                        icon = Icons.Rounded.SouthWest,
                        iconBg = Color(0xFFE9EFFA),
                        iconTint = Color(0xFF475569),
                        dateTint = Color(0xFF64748B),
                        isSelected = distinctExtremes && safeIndex == minIndexed.index,
                        onClick = { selectedIndex = minIndexed.index },
                        modifier = Modifier.weight(1f)
                    )

                    BalanceExtremeBentoTile(
                        label = "Máximo",
                        dateLabel = maxIndexed.value.label,
                        amount = maxFormatted,
                        balanceVisible = balanceVisible,
                        icon = Icons.Rounded.NorthEast,
                        iconBg = Color(0xFFE3EEFF),
                        iconTint = Color(0xFF1F74E6),
                        dateTint = Color(0xFF1F74E6),
                        isSelected = distinctExtremes && safeIndex == maxIndexed.index,
                        onClick = { selectedIndex = maxIndexed.index },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun twoToneAmountString(
    formatted: String,
    primaryColor: Color,
    decimalAlpha: Float,
    balanceVisible: Boolean
) = buildAnnotatedString {
    val dotIndex = if (balanceVisible) formatted.lastIndexOf('.') else -1
    if (dotIndex > 0) {
        withStyle(SpanStyle(color = primaryColor)) {
            append(formatted.substring(0, dotIndex))
        }
        withStyle(SpanStyle(color = primaryColor.copy(alpha = decimalAlpha))) {
            append(formatted.substring(dotIndex))
        }
    } else {
        withStyle(SpanStyle(color = primaryColor)) {
            append(formatted)
        }
    }
}

@Composable
private fun BalanceExtremeBentoTile(
    label: String,
    dateLabel: String,
    amount: String,
    balanceVisible: Boolean,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    dateTint: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    val tileShape = RoundedCornerShape(18.dp)
    val amountAnnotated = remember(amount, balanceVisible) {
        twoToneAmountString(amount, Color(0xFF061B4E), 0.45f, balanceVisible)
    }

    Surface(
        modifier = modifier
            .then(
                if (isSelected) {
                    Modifier.shadow(
                        elevation = 6.dp,
                        shape = tileShape,
                        ambientColor = Color(0xFF1F74E6).copy(alpha = 0.16f),
                        spotColor = Color(0xFF1F74E6).copy(alpha = 0.20f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(tileShape)
            .clickable(onClick = onClick),
        shape = tileShape,
        color = if (isSelected) Color.White else Color(0xFFF5F8FF),
        border = BorderStroke(
            width = if (isSelected) 1.4.dp else 1.dp,
            color = if (isSelected) Color(0xFF1F74E6) else Color(0xFFE5EEFB)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary,
                        maxLines = 1
                    )
                }
                Text(
                    text = dateLabel,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = dateTint,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = amountAnnotated,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExpensesByCategoryCard(
    slices: List<ChartSlice>,
    totalExpenseFormatted: String,
    balanceVisible: Boolean,
    onViewDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    var selectedIdx by remember(slices) { mutableStateOf<Int?>(null) }
    val visibleSlices = remember(slices) { slices.take(5) }
    val totalVal = remember(slices) { slices.sumOf { it.value.toDouble() }.toFloat() }
    val selectedSlice = selectedIdx?.let { visibleSlices.getOrNull(it) }
    val topSlice = visibleSlices.firstOrNull()

    val heroAmountText = selectedSlice?.formattedValue ?: totalExpenseFormatted
    val heroAmountAnnotated = remember(heroAmountText, balanceVisible) {
        twoToneAmountString(heroAmountText, Color(0xFF061B4E), 0.38f, balanceVisible)
    }
    val heroCaption = if (selectedSlice != null) {
        val sub = selectedSlice.subtitle?.let { " · $it" } ?: ""
        "${selectedSlice.label}$sub"
    } else if (slices.size == 1) {
        "1 categoría con gastos"
    } else {
        "${slices.size} categorías con gastos"
    }

    val badgeColor = selectedSlice?.color ?: topSlice?.color ?: Color(0xFF1F74E6)
    val badgeText = when {
        selectedSlice != null && totalVal > 0f -> {
            val pct = ((selectedSlice.value / totalVal) * 100f).roundToInt().coerceIn(0, 100)
            "$pct% del total"
        }
        topSlice != null -> "Mayor: ${topSlice.label}"
        else -> null
    }

    val cardShape = RoundedCornerShape(28.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = cardShape,
                ambientColor = Color(0xFF03236B).copy(alpha = 0.09f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.12f)
            ),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2ECFA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            // 1. Encabezado editorial neo-banco con medallón Midnight Glass + píldora suave "Detalle >"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .shadow(
                            elevation = 5.dp,
                            shape = CircleShape,
                            ambientColor = Color(0xFF0047BA).copy(alpha = 0.28f),
                            spotColor = Color(0xFF0047BA).copy(alpha = 0.30f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DonutLarge,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(11.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DISTRIBUCIÓN DE GASTOS",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = Color(0xFF1F74E6)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "Gastos por categoría",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        color = Color(0xFF061B4E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onViewDetail),
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFF2F6FE),
                    border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Detalle",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            color = Color(0xFF03236B),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Ver detalle de gastos por categoría",
                            tint = Color(0xFF03236B),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Franja KPI interactiva (Total gastos o rubro seleccionado) + píldora destacada
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = heroAmountAnnotated,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.7).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(badgeColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = heroCaption,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (badgeText != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = badgeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Gráfico Donut interactivo en lente de cristal + filas Bento completas
            FinanzaDonutChart(
                slices = slices,
                centerTitle = "Total gastos",
                centerSubtitle = totalExpenseFormatted,
                selectedIndex = selectedIdx,
                onSelectIndex = { selectedIdx = it }
            )
        }
    }
}

private fun dashboardAccountTypeLabel(type: String): String = when (type) {
    "BANK" -> "Banco"
    "SAVINGS" -> "Ahorros"
    "CHECKING" -> "Corriente"
    "DIGITAL_WALLET" -> "Billetera"
    "CASH" -> "Efectivo"
    else -> "Cuenta"
}

private fun dashboardAccountTypeIcon(type: String): ImageVector = when (type) {
    "BANK" -> Icons.Rounded.AccountBalance
    "SAVINGS" -> Icons.Rounded.Savings
    "CHECKING" -> Icons.Rounded.CreditCard
    "DIGITAL_WALLET" -> Icons.Rounded.Smartphone
    "CASH" -> Icons.Rounded.Payments
    else -> Icons.Rounded.AccountBalanceWallet
}

@Composable
private fun DashboardMyAccountsBentoCard(
    accounts: List<Account>,
    baseCurrency: String,
    totalAccountsBalance: BigDecimal,
    balanceVisible: Boolean,
    onOpenAccounts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    val cardShape = RoundedCornerShape(28.dp)
    val sortedAccounts = remember(accounts) {
        accounts.sortedWith(
            compareByDescending<Account> { it.status == "ACTIVE" }
                .thenByDescending { it.currentBalance }
        )
    }
    val positiveSameBase = remember(sortedAccounts, baseCurrency) {
        sortedAccounts.filter {
            it.status == "ACTIVE" &&
                it.currency.equals(baseCurrency, ignoreCase = true) &&
                it.currentBalance > BigDecimal.ZERO
        }
    }
    val positiveTotal = remember(positiveSameBase) {
        positiveSameBase.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.currentBalance) }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = cardShape,
                ambientColor = Color(0xFF03236B).copy(alpha = 0.09f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.12f)
            ),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2ECFA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp)
        ) {
            // 1. Encabezado editorial neo-banco con medallón Midnight Glass + píldora "Ver todas >"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .shadow(
                            elevation = 5.dp,
                            shape = CircleShape,
                            ambientColor = Color(0xFF0047BA).copy(alpha = 0.28f),
                            spotColor = Color(0xFF0047BA).copy(alpha = 0.30f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(11.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PATRIMONIO ACTIVO",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = Color(0xFF1F74E6)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Mis cuentas",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp,
                            color = Color(0xFF061B4E),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFEEF4FF)
                        ) {
                            Text(
                                text = sortedAccounts.size.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color(0xFF0047BA),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenAccounts),
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFF2F6FE),
                    border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ver todas",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            color = Color(0xFF03236B),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Ver todas las cuentas",
                            tint = Color(0xFF03236B),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Carrusel fluido de tarjetas metálicas con identidad bancaria + tarjeta "+ Nueva"
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(sortedAccounts, key = { it.id }) { account ->
                    val sharePct = if (
                        account.status == "ACTIVE" &&
                        account.currency.equals(baseCurrency, ignoreCase = true) &&
                        account.currentBalance > BigDecimal.ZERO &&
                        positiveTotal > BigDecimal.ZERO
                    ) {
                        ((account.currentBalance.toDouble() / positiveTotal.toDouble()) * 100.0)
                            .roundToInt()
                            .coerceIn(1, 100)
                    } else {
                        null
                    }
                    DashboardAccountCard(
                        account = account,
                        sharePercent = sharePct,
                        balanceVisible = balanceVisible,
                        onClick = onOpenAccounts
                    )
                }

                item(key = "add_account_shortcut") {
                    DashboardAddAccountCardTile(onClick = onOpenAccounts)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Franja inferior de distribución de liquidez o consolidado rápido
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFF4F8FF),
                border = BorderStroke(1.dp, Color(0xFFE5EEFB))
            ) {
                if (positiveSameBase.size >= 2 && positiveTotal > BigDecimal.ZERO) {
                    val topAccounts = positiveSameBase.take(4)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFE4EEFC)),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            topAccounts.forEach { acc ->
                                val share = (acc.currentBalance.toDouble() / positiveTotal.toDouble())
                                    .toFloat()
                                    .coerceAtLeast(0.06f)
                                val bankStyle = resolveWalletBankStyle(acc)
                                Box(
                                    modifier = Modifier
                                        .weight(share)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(Brush.horizontalGradient(bankStyle.gradientColors.take(2)))
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            topAccounts.take(3).forEach { acc ->
                                val pct = ((acc.currentBalance.toDouble() / positiveTotal.toDouble()) * 100.0)
                                    .roundToInt()
                                    .coerceIn(1, 100)
                                val bankStyle = resolveWalletBankStyle(acc)
                                Row(
                                    modifier = Modifier.weight(1f, fill = false),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.5.dp)
                                            .clip(CircleShape)
                                            .background(bankStyle.gradientColors.first())
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "${acc.name} · $pct%",
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF061B4E),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val activeCount = sortedAccounts.count { it.status == "ACTIVE" }
                    val totalText = if (balanceVisible) {
                        CurrencyFormatter.format(totalAccountsBalance, baseCurrency)
                    } else {
                        "${CurrencyFormatter.symbolFor(baseCurrency)} ••••"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (activeCount == 1) "1 cuenta activa consolidada" else "$activeCount cuentas activas consolidadas",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary
                        )
                        Text(
                            text = totalText,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color(0xFF061B4E)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardAddAccountCardTile(
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        modifier = Modifier
            .width(126.dp)
            .height(142.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = Color(0xFFF5F8FF),
        border = BorderStroke(1.2.dp, Color(0xFFDCE7FA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(
                        elevation = 5.dp,
                        shape = CircleShape,
                        ambientColor = Color(0xFF0047BA).copy(alpha = 0.24f),
                        spotColor = Color(0xFF0047BA).copy(alpha = 0.28f)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Agregar cuenta",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Nueva\ncuenta",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF03236B),
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun DashboardAccountCard(
    account: Account,
    sharePercent: Int?,
    balanceVisible: Boolean,
    onClick: () -> Unit
) {
    val style = remember(account) { resolveWalletBankStyle(account) }
    val isActive = account.status == "ACTIVE"
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 110),
        label = "accountMiniCardScale"
    )

    val balanceText = if (balanceVisible) {
        CurrencyFormatter.format(account.currentBalance, account.currency)
    } else {
        "${CurrencyFormatter.symbolFor(account.currency)} ••••••"
    }
    val balanceAnnotated = remember(balanceText, balanceVisible) {
        twoToneAmountString(balanceText, Color.White, 0.54f, balanceVisible)
    }

    val subtitleLabel = if (account.name.equals(style.brandTitle, ignoreCase = true)) {
        account.institutionName?.takeIf {
            it.isNotBlank() && !it.equals(style.brandTitle, ignoreCase = true)
        } ?: dashboardAccountTypeLabel(account.accountType)
    } else {
        account.name
    }

    val cardShape = RoundedCornerShape(24.dp)

    Surface(
        modifier = Modifier
            .width(222.dp)
            .height(142.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (isActive) 1f else 0.72f
            }
            .shadow(
                elevation = if (isPressed) 3.dp else 9.dp,
                shape = cardShape,
                ambientColor = style.gradientColors.last().copy(alpha = 0.28f),
                spotColor = style.gradientColors.last().copy(alpha = 0.36f)
            )
            .clip(cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        shape = cardShape,
        color = style.gradientColors.first(),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(style.gradientColors))
        ) {
            // Reflejo metálico, brillo radial y ondas sutiles de cristal
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cw = size.width
                val ch = size.height

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(cw * 0.86f, ch * 0.14f),
                        radius = cw * 0.58f
                    ),
                    radius = cw * 0.58f,
                    center = Offset(cw * 0.86f, ch * 0.14f)
                )

                val diagonalSheen = Path().apply {
                    moveTo(cw * 0.42f, 0f)
                    lineTo(cw * 0.66f, 0f)
                    lineTo(cw * 0.40f, ch)
                    lineTo(cw * 0.16f, ch)
                    close()
                }
                drawPath(
                    path = diagonalSheen,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)
                    )
                )

                val accentArc = Path().apply {
                    moveTo(cw * 0.58f, ch)
                    cubicTo(cw * 0.72f, ch * 0.70f, cw * 0.86f, ch * 0.50f, cw, ch * 0.40f)
                }
                drawPath(
                    path = accentArc,
                    color = style.primaryEmblemColor.copy(alpha = 0.42f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Fila superior: ícono translúcido del tipo + banco + píldora de peso % o moneda
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.17f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = dashboardAccountTypeIcon(account.accountType),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = style.brandTitle,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = dashboardAccountTypeLabel(account.accountType),
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.74f),
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.26f))
                    ) {
                        Text(
                            text = if (sharePercent != null) "$sharePercent%" else account.currency,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                        )
                    }
                }

                // Fila inferior: nombre de cuenta + monto en dos tonos + chip metálico dorado
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = subtitleLabel,
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.80f),
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = balanceAnnotated,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 21.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (isActive) {
                        Column(horizontalAlignment = Alignment.End) {
                            Canvas(modifier = Modifier.size(width = 24.dp, height = 17.dp)) {
                                drawRoundRect(
                                    brush = Brush.linearGradient(
                                        listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFFF59E0B))
                                    ),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                                drawLine(
                                    color = Color.Black.copy(alpha = 0.24f),
                                    start = Offset(0f, size.height / 2f),
                                    end = Offset(size.width, size.height / 2f),
                                    strokeWidth = 0.8.dp.toPx()
                                )
                                drawLine(
                                    color = Color.Black.copy(alpha = 0.24f),
                                    start = Offset(size.width * 0.38f, 0f),
                                    end = Offset(size.width * 0.38f, size.height),
                                    strokeWidth = 0.8.dp.toPx()
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = account.currency,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.30f)
                        ) {
                            Text(
                                text = "Inactiva",
                                fontSize = 9.5.sp,
                                color = Color.White.copy(alpha = 0.90f),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardSavingsGoalsBentoCard(
    goals: List<SavingsGoal>,
    baseCurrency: String,
    totalSavingsBalance: BigDecimal,
    balanceVisible: Boolean,
    onOpenSavings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(28.dp)
    val sortedGoals = remember(goals) {
        goals.sortedWith(
            compareBy<SavingsGoal> { it.status == "COMPLETED" || it.progressPercentage >= BigDecimal(100) }
                .thenByDescending { it.progressPercentage }
                .thenByDescending { it.currentAmount }
        )
    }
    val visibleGoals = remember(sortedGoals) { sortedGoals.take(3) }
    val completedCount = remember(sortedGoals) {
        sortedGoals.count { it.status == "COMPLETED" || it.progressPercentage >= BigDecimal(100) }
    }
    val activeCount = (sortedGoals.size - completedCount).coerceAtLeast(0)

    val sameCurrencyTarget = remember(sortedGoals, baseCurrency) {
        val matching = sortedGoals.filter { it.currency.equals(baseCurrency, ignoreCase = true) }
        val source = if (matching.isNotEmpty()) matching else sortedGoals
        source.fold(BigDecimal.ZERO) { acc, g -> acc.add(g.targetAmount) }
    }
    val sameCurrencyCurrent = remember(sortedGoals, baseCurrency) {
        val matching = sortedGoals.filter { it.currency.equals(baseCurrency, ignoreCase = true) }
        val source = if (matching.isNotEmpty()) matching else sortedGoals
        source.fold(BigDecimal.ZERO) { acc, g -> acc.add(g.currentAmount) }
    }
    val overallProgressTarget = if (sameCurrencyTarget > BigDecimal.ZERO) {
        sameCurrencyCurrent.divide(sameCurrencyTarget, 4, RoundingMode.HALF_UP)
            .toFloat()
            .coerceIn(0f, 1f)
    } else 0f
    val overallProgressAnim by animateFloatAsState(
        targetValue = overallProgressTarget,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "dashboardSavingsOverallRing"
    )
    val overallPct = (overallProgressTarget * 100f).roundToInt().coerceIn(0, 100)

    val maskedBase = remember(baseCurrency) { "${CurrencyFormatter.symbolFor(baseCurrency)} ••••" }
    val totalSavedText = if (balanceVisible) {
        CurrencyFormatter.format(totalSavingsBalance, baseCurrency)
    } else {
        maskedBase
    }
    val totalSavedAnnotated = remember(totalSavedText, balanceVisible) {
        twoToneAmountString(totalSavedText, Color.White, 0.56f, balanceVisible)
    }
    val targetTotalText = if (balanceVisible) {
        CurrencyFormatter.format(sameCurrencyTarget, baseCurrency)
    } else {
        maskedBase
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = cardShape,
                ambientColor = Color(0xFF03236B).copy(alpha = 0.09f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.12f)
            ),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2ECFA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            // 1. Encabezado editorial neo-banco con medallón Midnight Glass + píldora "Gestionar >"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .shadow(
                            elevation = 5.dp,
                            shape = CircleShape,
                            ambientColor = Color(0xFF0047BA).copy(alpha = 0.28f),
                            spotColor = Color(0xFF0047BA).copy(alpha = 0.30f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Savings,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(11.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PLAN DE AHORRO",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = Color(0xFF1F74E6)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Objetivos de ahorro",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp,
                            color = Color(0xFF061B4E),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFEEF4FF)
                        ) {
                            Text(
                                text = sortedGoals.size.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color(0xFF0047BA),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenSavings),
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFF2F6FE),
                    border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Gestionar",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            color = Color(0xFF03236B),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Gestionar objetivos de ahorro",
                            tint = Color(0xFF03236B),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(15.dp))

            // 2. Tarjeta resumen consolidado Midnight Glass (total acumulado + anillo orbital global)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenSavings),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF02113B),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF02113B),
                                    Color(0xFF03236B),
                                    Color(0xFF0047BA),
                                    Color(0xFF1F74E6)
                                )
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF4CA2FF).copy(alpha = 0.32f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.90f, size.height * 0.22f),
                                radius = size.width * 0.52f
                            ),
                            center = Offset(size.width * 0.90f, size.height * 0.22f),
                            radius = size.width * 0.52f
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TOTAL ACUMULADO",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.0.sp,
                                color = Color(0xFFBAE6FD)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = totalSavedAnnotated,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Meta $targetTotalText",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
                                        .size(3.5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF7DD3FC).copy(alpha = 0.75f))
                                )
                                val statusSummary = when {
                                    completedCount > 0 && activeCount > 0 -> "$activeCount activas · $completedCount listas"
                                    completedCount > 0 -> if (completedCount == 1) "1 cumplida" else "$completedCount cumplidas"
                                    else -> if (activeCount == 1) "1 activa" else "$activeCount activas"
                                }
                                Text(
                                    text = statusSummary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFBAE6FD),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Box(
                            modifier = Modifier.size(58.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 5.5.dp.toPx()
                                val inset = stroke / 2f
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                drawArc(
                                    color = Color.White.copy(alpha = 0.16f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                if (overallProgressAnim > 0.005f) {
                                    drawArc(
                                        brush = Brush.sweepGradient(
                                            colors = listOf(
                                                Color(0xFF38BDF8),
                                                Color(0xFF7DD3FC),
                                                Color.White,
                                                Color(0xFF38BDF8)
                                            )
                                        ),
                                        startAngle = -90f,
                                        sweepAngle = (overallProgressAnim * 360f).coerceAtLeast(12f),
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Text(
                                text = "$overallPct%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Tarjetas individuales de objetivos (máximo 3 destacadas)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                visibleGoals.forEach { goal ->
                    DashboardSavingsGoalTile(
                        goal = goal,
                        balanceVisible = balanceVisible,
                        onClick = onOpenSavings
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Pie interactivo para ver metas restantes o crear/aportar a una meta
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenSavings),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFF4F8FF),
                border = BorderStroke(1.dp, Color(0xFFE5EEFB))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        val footerText = if (sortedGoals.size > 3) {
                            val extra = sortedGoals.size - 3
                            if (extra == 1) "Ver 1 objetivo más o aportar" else "Ver $extra objetivos más o aportar"
                        } else {
                            "Aportar o crear un nuevo objetivo"
                        }
                        Text(
                            text = footerText,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF03236B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color(0xFF1F74E6),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardSavingsGoalTile(
    goal: SavingsGoal,
    balanceVisible: Boolean,
    onClick: () -> Unit
) {
    val colors = FinanzaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "savingsTileScale"
    )

    val isCompleted = goal.status == "COMPLETED" || goal.progressPercentage >= BigDecimal(100)
    val progressTarget = (goal.progressPercentage.toFloat() / 100f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "savingsGoalBarAnim"
    )
    val pctInt = goal.progressPercentage.setScale(0, RoundingMode.HALF_UP).toInt().coerceIn(0, 100)
    val accent = if (isCompleted) Color(0xFF059669) else parseSafeColor(goal.colorHex, Color(0xFF0047BA))
    val maskedGoal = remember(goal.currency) { "${CurrencyFormatter.symbolFor(goal.currency)} ••••" }

    val currentFormatted = if (balanceVisible) {
        CurrencyFormatter.format(goal.currentAmount, goal.currency)
    } else {
        maskedGoal
    }
    val targetFormatted = if (balanceVisible) {
        CurrencyFormatter.format(goal.targetAmount, goal.currency)
    } else {
        maskedGoal
    }
    val remainingFormatted = if (balanceVisible) {
        CurrencyFormatter.format(goal.remainingAmount.coerceAtLeast(BigDecimal.ZERO), goal.currency)
    } else {
        maskedGoal
    }
    val targetBadge = remember(goal.targetDate, isCompleted) {
        formatSavingsTargetBadge(goal.targetDate, isCompleted)
    }
    val tileShape = RoundedCornerShape(20.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(tileShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        shape = tileShape,
        color = Color(0xFFF7FAFF),
        border = BorderStroke(
            width = 1.dp,
            color = if (isCompleted) Color(0xFF059669).copy(alpha = 0.24f) else Color(0xFFE4EEFC)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Anillo de progreso circular con acento de la meta
                Box(
                    modifier = Modifier.size(46.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 4.6.dp.toPx()
                        val inset = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawCircle(
                            color = accent.copy(alpha = 0.08f),
                            radius = size.minDimension / 2f - stroke
                        )
                        drawArc(
                            color = accent.copy(alpha = 0.16f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        if (animatedProgress > 0.005f) {
                            drawArc(
                                color = accent,
                                startAngle = -90f,
                                sweepAngle = (animatedProgress * 360f).coerceAtLeast(10f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Meta cumplida",
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = "$pctInt%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color(0xFF061B4E)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.name,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.2).sp,
                        color = Color(0xFF061B4E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isCompleted) Color(0xFFECFDF5) else accent.copy(alpha = 0.11f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = targetBadge,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = currentFormatted,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.2).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color(0xFF061B4E),
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "de $targetFormatted",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textSecondary,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(11.dp))

            // Barra de avance animada estilo cápsula
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.13f))
            ) {
                if (animatedProgress > 0.005f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = animatedProgress.coerceAtLeast(0.04f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(accent, accent.copy(alpha = 0.72f))
                                )
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isCompleted || goal.remainingAmount <= BigDecimal.ZERO) {
                        "¡Objetivo alcanzado!"
                    } else {
                        "Faltan $remainingFormatted"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = if (isCompleted) FontWeight.Bold else FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isCompleted) Color(0xFF059669) else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isCompleted) "Ver detalle" else "Aportar",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0047BA)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color(0xFF0047BA),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

private fun formatSavingsTargetBadge(targetDate: String?, isCompleted: Boolean): String {
    if (isCompleted) return "Cumplida"
    if (targetDate.isNullOrBlank()) return "En progreso"
    return runCatching {
        val target = LocalDate.parse(targetDate)
        val today = LocalDate.now()
        val days = ChronoUnit.DAYS.between(today, target)
        when {
            days < 0 -> "Meta vencida"
            days == 0L -> "Vence hoy"
            days == 1L -> "Falta 1 día"
            days <= 45L -> "Faltan $days días"
            else -> "Meta ${DateTimeUtils.formatLocalDate(targetDate).replace(".", "")}"
        }
    }.getOrElse { "En progreso" }
}

private enum class RecentMovementsFilter(val label: String) {
    ALL("Todos"),
    INCOME("Ingresos"),
    EXPENSE("Gastos")
}

@Composable
private fun RecentMovementsCard(
    transactions: List<TransactionItem>,
    balanceVisible: Boolean,
    onOpenMovements: () -> Unit,
    onQuickRegister: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    val cardShape = RoundedCornerShape(28.dp)
    var activeFilter by rememberSaveable { mutableStateOf(RecentMovementsFilter.ALL) }

    val filteredTransactions = remember(transactions, activeFilter) {
        when (activeFilter) {
            RecentMovementsFilter.ALL -> transactions
            RecentMovementsFilter.INCOME -> transactions.filter {
                it.typeCode != "TRANSFER_IN" && it.typeCode != "TRANSFER_OUT" && it.balanceSign > 0
            }
            RecentMovementsFilter.EXPENSE -> transactions.filter {
                it.typeCode != "TRANSFER_IN" && it.typeCode != "TRANSFER_OUT" && it.balanceSign < 0
            }
        }.take(6)
    }

    val groupedByDay = remember(filteredTransactions) {
        filteredTransactions.groupBy { tx ->
            DateTimeUtils.extractLocalDate(tx.transactionDate)
        }.entries.toList()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = cardShape,
                ambientColor = Color(0xFF03236B).copy(alpha = 0.09f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.12f)
            ),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2ECFA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            // 1. Encabezado editorial neo-banco con medallón Midnight Glass + píldora "Ver todos >"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .shadow(
                            elevation = 5.dp,
                            shape = CircleShape,
                            ambientColor = Color(0xFF0047BA).copy(alpha = 0.28f),
                            spotColor = Color(0xFF0047BA).copy(alpha = 0.30f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(11.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ACTIVIDAD RECIENTE",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = Color(0xFF1F74E6)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Últimos movimientos",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp,
                            color = Color(0xFF061B4E),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (transactions.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(7.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFEEF4FF)
                            ) {
                                Text(
                                    text = filteredTransactions.size.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color(0xFF0047BA),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenMovements),
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFF2F6FE),
                    border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ver todos",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            color = Color(0xFF03236B),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Ver todos los movimientos",
                            tint = Color(0xFF03236B),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (transactions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))

                // 2. Filtro segmentado compacto (Todos / Ingresos / Gastos)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF3F7FF),
                    border = BorderStroke(1.dp, Color(0xFFE3ECFA))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RecentMovementsFilter.entries.forEach { filter ->
                            val selected = activeFilter == filter
                            val activeBgColor = when (filter) {
                                RecentMovementsFilter.ALL -> Color(0xFF03236B)
                                RecentMovementsFilter.INCOME -> Color(0xFF059669)
                                RecentMovementsFilter.EXPENSE -> Color(0xFFE11D48)
                            }
                            val pillBg by animateColorAsState(
                                targetValue = if (selected) activeBgColor else Color.Transparent,
                                animationSpec = tween(durationMillis = 200),
                                label = "recentFilterBg"
                            )
                            val pillText by animateColorAsState(
                                targetValue = if (selected) Color.White else Color(0xFF5E7196),
                                animationSpec = tween(durationMillis = 200),
                                label = "recentFilterText"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(pillBg)
                                    .clickable { activeFilter = filter }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filter.label,
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = pillText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Lista agrupada por día o estado vacío limpio
            if (transactions.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFF5F9FF),
                    border = BorderStroke(1.dp, Color(0xFFE2ECFA))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(Color(0xFFEEF4FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = Color(0xFF0047BA),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Aún no tienes movimientos",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF061B4E),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Anota tu primer ingreso o gasto para llevar el control al instante.",
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6))
                                    )
                                )
                                .clickable(onClick = onQuickRegister)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Registrar movimiento",
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            } else if (filteredTransactions.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFF6F9FF),
                    border = BorderStroke(1.dp, Color(0xFFE4EEFC))
                ) {
                    Text(
                        text = if (activeFilter == RecentMovementsFilter.INCOME) {
                            "No hay ingresos en tus últimos registros."
                        } else {
                            "No hay gastos en tus últimos registros."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    groupedByDay.forEach { (date, dayItems) ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (date != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = DateTimeUtils.formatDayGroupHeader(date).uppercase(Locale.forLanguageTag("es-PE")),
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                        color = Color(0xFF64748B)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(1.dp)
                                            .background(Color(0xFFEEF3FB))
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFFF7FAFF),
                                border = BorderStroke(1.dp, Color(0xFFE6EEFB))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    dayItems.forEachIndexed { idx, tx ->
                                        DashboardTransactionRow(
                                            tx = tx,
                                            balanceVisible = balanceVisible,
                                            groupedByDay = date != null,
                                            onClick = onOpenMovements
                                        )
                                        if (idx < dayItems.lastIndex) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 52.dp, end = 4.dp)
                                                    .height(1.dp)
                                                    .background(Color(0xFFE8EFFA))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 4. Barra inferior de acciones rápidas (+ Registrar | Historial)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onQuickRegister),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF4F8FF),
                        border = BorderStroke(1.dp, Color(0xFFE5EEFB))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = "Nuevo registro",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF03236B),
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenMovements),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF4F8FF),
                        border = BorderStroke(1.dp, Color(0xFFE5EEFB))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Historial completo",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0047BA),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color(0xFF0047BA),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardTransactionRow(
    tx: TransactionItem,
    balanceVisible: Boolean,
    groupedByDay: Boolean,
    onClick: () -> Unit
) {
    val colors = FinanzaTheme.colors
    val isVoided = tx.status == "VOIDED"
    val isTransfer = tx.typeCode == "TRANSFER_OUT" || tx.typeCode == "TRANSFER_IN"

    val amountColor = when {
        isVoided -> Color(0xFF94A3B8)
        isTransfer -> Color(0xFF0047BA)
        tx.balanceSign > 0 -> Color(0xFF059669)
        else -> Color(0xFFE11D48)
    }
    val badgeBg = when {
        isVoided -> Color(0xFFF1F5F9)
        isTransfer -> Color(0xFFEEF4FF)
        tx.balanceSign > 0 -> Color(0xFFE6F9F0)
        else -> Color(0xFFFFF0F3)
    }
    val badgeBorder = when {
        isVoided -> Color(0xFFE2E8F0)
        isTransfer -> Color(0xFFCFE0FF)
        tx.balanceSign > 0 -> Color(0xFF059669).copy(alpha = 0.22f)
        else -> Color(0xFFE11D48).copy(alpha = 0.20f)
    }
    val rowIcon = when {
        isTransfer -> Icons.Rounded.SwapHoriz
        tx.balanceSign > 0 -> Icons.Rounded.SouthWest
        else -> Icons.Rounded.NorthEast
    }

    val amountFormatted = if (balanceVisible) {
        CurrencyFormatter.formatSigned(tx.amount, tx.balanceSign, tx.currency)
    } else {
        val sign = if (tx.balanceSign < 0) "-" else "+"
        "$sign${CurrencyFormatter.symbolFor(tx.currency)} ••••"
    }
    val amountAnnotated = remember(amountFormatted, balanceVisible, amountColor) {
        twoToneAmountString(amountFormatted, amountColor, 0.56f, balanceVisible)
    }
    val categoryTag = if (isVoided) "Anulado" else (tx.categoryName ?: tx.typeName)
    val categoryDotColor = if (isVoided) {
        Color(0xFF94A3B8)
    } else {
        parseSafeColor(tx.categoryColorHex, amountColor)
    }
    val timeLabel = remember(tx.transactionDate, groupedByDay) {
        if (groupedByDay) {
            DateTimeUtils.formatTimeOnly(tx.transactionDate).ifBlank {
                DateTimeUtils.formatInstantCompact(tx.transactionDate)
            }
        } else {
            DateTimeUtils.formatInstantCompact(tx.transactionDate)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Medallón direccional semántico
        Box(modifier = Modifier.size(40.dp)) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(13.dp),
                color = badgeBg,
                border = BorderStroke(1.dp, badgeBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = rowIcon,
                        contentDescription = null,
                        tint = amountColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (tx.hasReceipt && !isVoided) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(1.5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1F74E6))
                )
            }
        }

        Spacer(modifier = Modifier.width(11.dp))

        // Descripción + categoría con punto de color y cuenta
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.description,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 13.5.sp,
                color = if (isVoided) Color(0xFF94A3B8) else Color(0xFF061B4E),
                fontWeight = FontWeight.Bold,
                textDecoration = if (isVoided) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    border = BorderStroke(0.8.dp, Color(0xFFE2ECFA))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.5.dp)
                                .clip(CircleShape)
                                .background(categoryDotColor)
                        )
                        Text(
                            text = categoryTag,
                            fontSize = 10.sp,
                            color = if (isVoided) Color(0xFF94A3B8) else Color(0xFF03236B),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "· ${tx.accountName}",
                    fontSize = 10.5.sp,
                    color = colors.textSecondary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Monto dos tonos con dígitos tabulares + hora
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amountAnnotated,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    fontFeatureSettings = "tnum",
                    textDecoration = if (isVoided) TextDecoration.LineThrough else TextDecoration.None
                ),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = Color(0xFF7B8CA8),
                maxLines = 1
            )
        }
    }
}

fun parseSafeColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

@Composable
private fun FinancialIntelligenceStrip(
    onOpenCalendar: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenPersonalDebts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(24.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 7.dp,
                shape = cardShape,
                ambientColor = Color(0xFF03236B).copy(alpha = 0.08f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.10f)
            ),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE3ECFA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "INTELIGENCIA FINANCIERA",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp,
                    color = Color(0xFF1F74E6)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFEEF4FF)
                ) {
                    Text(
                        text = "Nuevo",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0047BA),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IntelligenceShortcutChip(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Calendario",
                    subtitle = "Libre 30d",
                    accentGradient = listOf(Color(0xFF02113B), Color(0xFF0047BA)),
                    onClick = onOpenCalendar,
                    modifier = Modifier.weight(1f)
                )
                IntelligenceShortcutChip(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Salud",
                    subtitle = "Score y radar",
                    accentGradient = listOf(Color(0xFF065F46), Color(0xFF10B981)),
                    onClick = onOpenInsights,
                    modifier = Modifier.weight(1f)
                )
                IntelligenceShortcutChip(
                    icon = Icons.Rounded.People,
                    title = "Deudas",
                    subtitle = "Me deben",
                    accentGradient = listOf(Color(0xFF4C1D95), Color(0xFF7C3AED)),
                    onClick = onOpenPersonalDebts,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun IntelligenceShortcutChip(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentGradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFF5F9FF),
        border = BorderStroke(1.dp, Color(0xFFE3ECFA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.linearGradient(accentGradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF061B4E),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = Color(0xFF5E7196),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
