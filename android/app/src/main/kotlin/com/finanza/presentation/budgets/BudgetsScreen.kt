package com.finanza.presentation.budgets

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.common.DateTimeUtils
import com.finanza.core.common.UiState
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.BudgetItem
import com.finanza.domain.model.Category
import com.finanza.presentation.dashboard.parseSafeColor
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

private val BudMidnightDeep = Color(0xFF02113B)
private val BudMidnightNavy = Color(0xFF03236B)
private val BudCobalt = Color(0xFF0047BA)
private val BudAzure = Color(0xFF1F74E6)
private val BudSkyGlow = Color(0xFF4CA2FF)
private val BudInkTitle = Color(0xFF061B4E)
private val BudInkMuted = Color(0xFF5E7196)
private val BudCardBorder = Color(0xFFE2ECFA)
private val BudSoftSurface = Color(0xFFF5F9FF)
private val BudSoftBorder = Color(0xFFE5EEFB)
private val BudIceBg = Color(0xFFEEF4FF)
private val BudIceBorder = Color(0xFFCFE0FF)
private val BudEmerald = Color(0xFF059669)
private val BudEmeraldBg = Color(0xFFE6F9F0)
private val BudAmber = Color(0xFFD97706)
private val BudAmberBg = Color(0xFFFEF3C7)
private val BudRose = Color(0xFFE11D48)
private val BudRoseBg = Color(0xFFFFF0F3)

private enum class BudgetAlertFilter(val label: String) {
    ALL("Todos"),
    ALERT("En alerta"),
    HEALTHY("En control")
}

private enum class BudgetDatePickerTarget { START, END }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    onBack: (() -> Unit)? = null,
    onShowMessage: suspend (String) -> Unit,
    viewModel: BudgetsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    var amountsVisible by rememberSaveable { mutableStateOf(true) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var alertFilter by rememberSaveable { mutableStateOf(BudgetAlertFilter.ALL) }
    var budgetToArchive by remember { mutableStateOf<BudgetItem?>(null) }

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            if (eff is BudgetEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    val openCreateSheet: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        showCreateSheet = true
    }

    when (val content = state.contentState) {
        is UiState.Loading -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
            ) {
                BudgetsMidnightHero(
                    budgets = emptyList(),
                    showHistory = state.showHistory,
                    amountsVisible = amountsVisible,
                    onBack = onBack,
                    onToggleVisibility = { amountsVisible = !amountsVisible },
                    onCreateClick = openCreateSheet,
                    onToggleTab = viewModel::toggleTab
                )
                FinanzaLoadingState("Cargando presupuestos...")
            }
        }
        is UiState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
            ) {
                BudgetsMidnightHero(
                    budgets = emptyList(),
                    showHistory = state.showHistory,
                    amountsVisible = amountsVisible,
                    onBack = onBack,
                    onToggleVisibility = { amountsVisible = !amountsVisible },
                    onCreateClick = openCreateSheet,
                    onToggleTab = viewModel::toggleTab
                )
                FinanzaErrorState(content.message, onRetry = viewModel::loadBudgets)
            }
        }
        is UiState.Empty -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .navigationBarsPadding()
            ) {
                BudgetsMidnightHero(
                    budgets = emptyList(),
                    showHistory = state.showHistory,
                    amountsVisible = amountsVisible,
                    onBack = onBack,
                    onToggleVisibility = { amountsVisible = !amountsVisible },
                    onCreateClick = openCreateSheet,
                    onToggleTab = viewModel::toggleTab
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    BudgetsEmptyBentoCard(
                        showHistory = state.showHistory,
                        onCreateClick = openCreateSheet
                    )
                }
            }
        }
        is UiState.Success -> {
            val allBudgets = content.data
            val alertCount = remember(allBudgets) { allBudgets.count { isAlertBudget(it) } }
            val healthyCount = remember(allBudgets) { allBudgets.count { !isAlertBudget(it) } }
            val filteredBudgets = remember(allBudgets, alertFilter) {
                when (alertFilter) {
                    BudgetAlertFilter.ALL -> allBudgets
                    BudgetAlertFilter.ALERT -> allBudgets.filter { isAlertBudget(it) }
                    BudgetAlertFilter.HEALTHY -> allBudgets.filter { !isAlertBudget(it) }
                }.sortedByDescending { it.percentageUsed }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Hero Midnight Glass con resumen consolidado y anillo de ejecución global
                item(key = "budgets_hero") {
                    BudgetsMidnightHero(
                        budgets = allBudgets,
                        showHistory = state.showHistory,
                        amountsVisible = amountsVisible,
                        onBack = onBack,
                        onToggleVisibility = { amountsVisible = !amountsVisible },
                        onCreateClick = openCreateSheet,
                        onToggleTab = viewModel::toggleTab
                    )
                }

                // 2. Filtros rápidos por estado de alerta
                item(key = "budgets_alert_filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val chips = listOf(
                            Triple(BudgetAlertFilter.ALL, "Todos (${allBudgets.size})", BudMidnightNavy),
                            Triple(BudgetAlertFilter.ALERT, "En alerta ($alertCount)", BudRose),
                            Triple(BudgetAlertFilter.HEALTHY, "En control ($healthyCount)", BudEmerald)
                        )
                        chips.forEach { (filter, label, activeColor) ->
                            val selected = alertFilter == filter
                            val bg by animateColorAsState(
                                targetValue = if (selected) activeColor else Color.White,
                                animationSpec = tween(200),
                                label = "budFilterBg"
                            )
                            val fg by animateColorAsState(
                                targetValue = if (selected) Color.White else BudInkTitle,
                                animationSpec = tween(200),
                                label = "budFilterFg"
                            )
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { alertFilter = filter },
                                shape = RoundedCornerShape(50),
                                color = bg,
                                border = BorderStroke(1.dp, if (selected) activeColor else BudCardBorder)
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = fg,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Tarjetas Bento por presupuesto
                if (filteredBudgets.isEmpty()) {
                    item(key = "budgets_filter_empty") {
                        Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, BudCardBorder)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 26.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(BudEmeraldBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = BudEmerald,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = if (alertFilter == BudgetAlertFilter.ALERT) {
                                            "¡Sin presupuestos en alerta!"
                                        } else {
                                            "Sin presupuestos en este filtro"
                                        },
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BudInkTitle
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (alertFilter == BudgetAlertFilter.ALERT) {
                                            "Todos tus límites se encuentran dentro de un rango saludable."
                                        } else {
                                            "Cambia el filtro para ver tus demás presupuestos."
                                        },
                                        fontSize = 12.sp,
                                        color = BudInkMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(filteredBudgets, key = { it.id }) { budget ->
                        BudgetExecutiveBentoCard(
                            budget = budget,
                            amountsVisible = amountsVisible,
                            onRequestArchive = { budgetToArchive = budget },
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }
                }
            }
        }
    }

    // BottomSheet moderno para crear presupuesto con DatePicker nativo
    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
        ) {
            CreateBudgetSheetContent(
                categories = state.expenseCategories,
                isSubmitting = state.isSubmitting,
                onSave = { name, catId, periodType, amount, start, end ->
                    viewModel.createBudget(name, catId, periodType, amount, start, end) {
                        showCreateSheet = false
                    }
                }
            )
        }
    }

    // Confirmación segura antes de archivar un presupuesto
    budgetToArchive?.let { budget ->
        AlertDialog(
            onDismissRequest = { budgetToArchive = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "Archivar presupuesto",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = BudInkTitle
                )
            },
            text = {
                Text(
                    text = "¿Deseas mover \"${budget.name}\" al historial de presupuestos? Podrás consultarlo cuando quieras en la pestaña Historial.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BudInkMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.archiveBudget(budget.id)
                        budgetToArchive = null
                    }
                ) {
                    Text("Archivar", color = BudCobalt, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { budgetToArchive = null }) {
                    Text("Cancelar", color = BudInkMuted, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun BudgetsMidnightHero(
    budgets: List<BudgetItem>,
    showHistory: Boolean,
    amountsVisible: Boolean,
    onBack: (() -> Unit)?,
    onToggleVisibility: () -> Unit,
    onCreateClick: () -> Unit,
    onToggleTab: (Boolean) -> Unit
) {
    val primaryCurrency = budgets.firstOrNull()?.currency ?: "PEN"
    val sameCurrency = remember(budgets, primaryCurrency) {
        budgets.filter { it.currency.equals(primaryCurrency, ignoreCase = true) }
    }
    val totalBudgeted = remember(sameCurrency) {
        sameCurrency.fold(BigDecimal.ZERO) { acc, b -> acc.add(b.budgetedAmount) }
    }
    val totalSpent = remember(sameCurrency) {
        sameCurrency.fold(BigDecimal.ZERO) { acc, b -> acc.add(b.spentAmount) }
    }
    val totalRemaining = remember(totalBudgeted, totalSpent) {
        totalBudgeted.subtract(totalSpent)
    }
    val overallRatio = if (totalBudgeted > BigDecimal.ZERO) {
        totalSpent.divide(totalBudgeted, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    } else 0f
    val overallPct = if (totalBudgeted > BigDecimal.ZERO) {
        totalSpent.multiply(BigDecimal(100)).divide(totalBudgeted, 0, RoundingMode.HALF_UP).toInt().coerceAtLeast(0)
    } else 0
    val animatedRing by animateFloatAsState(
        targetValue = overallRatio,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "budgetsHeroRing"
    )
    val exceededCount = remember(budgets) {
        budgets.count { it.alertLevel == "EXCEEDED" || it.alertLevel == "LIMIT_100" }
    }
    val masked = "${CurrencyFormatter.symbolFor(primaryCurrency)} ••••"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(BudMidnightDeep, BudMidnightNavy, BudCobalt, BudAzure)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BudSkyGlow.copy(alpha = 0.34f),
                        BudAzure.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.88f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.88f),
                radius = size.width * 0.72f
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.94f, size.height * 0.14f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp)
        ) {
            // Top bar: back + título + privacidad + botón crear (+)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CONTROL DE GASTOS",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp,
                        color = Color(0xFFBAE6FD)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "Presupuestos",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        color = Color.White
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .clickable(onClick = onToggleVisibility),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (amountsVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (amountsVisible) "Ocultar montos" else "Mostrar montos",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                            .clickable(onClick = onCreateClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Crear presupuesto",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (budgets.isNotEmpty()) {
                val spentFormatted = if (amountsVisible) {
                    CurrencyFormatter.format(totalSpent, primaryCurrency)
                } else masked
                val limitFormatted = if (amountsVisible) {
                    CurrencyFormatter.format(totalBudgeted, primaryCurrency)
                } else masked
                val remFormatted = if (amountsVisible) {
                    CurrencyFormatter.format(totalRemaining, primaryCurrency)
                } else masked
                val ringAccent = when {
                    overallPct >= 100 || exceededCount > 0 -> Color(0xFFFB7185)
                    overallPct >= 80 -> Color(0xFFFBBF24)
                    else -> Color(0xFF34D399)
                }
                val statusLabel = when {
                    exceededCount > 0 -> if (exceededCount == 1) "1 excedido" else "$exceededCount excedidos"
                    overallPct >= 80 -> "Cerca del límite"
                    else -> "Bajo control"
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 15.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (showHistory) "EJECUTADO HISTÓRICO" else "EJECUTADO ACTIVO",
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp,
                                    color = Color(0xFFBAE6FD)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ringAccent.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = statusLabel,
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ringAccent,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = budgetTwoToneAmount(spentFormatted, Color.White, 0.56f, amountsVisible),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "de $limitFormatted · Restante $remFormatted",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Box(
                            modifier = Modifier.size(60.dp),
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
                                if (animatedRing > 0.005f) {
                                    drawArc(
                                        color = ringAccent,
                                        startAngle = -90f,
                                        sweepAngle = (animatedRing * 360f).coerceAtLeast(12f),
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Text(
                                text = "${overallPct.coerceAtMost(999)}%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 12.5.sp,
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

            // Pestañas Activos / Historial integradas en el Hero
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(false to "Activos", true to "Historial").forEach { (isHist, label) ->
                        val selected = showHistory == isHist
                        val bg by animateColorAsState(
                            targetValue = if (selected) Color.White else Color.Transparent,
                            animationSpec = tween(200),
                            label = "budTabBg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) BudMidnightNavy else Color.White.copy(alpha = 0.85f),
                            animationSpec = tween(200),
                            label = "budTabFg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bg)
                                .clickable { onToggleTab(isHist) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = fg
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetExecutiveBentoCard(
    budget: BudgetItem,
    amountsVisible: Boolean,
    onRequestArchive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (accent, badgeBg, alertText) = when (budget.alertLevel) {
        "EXCEEDED", "LIMIT_100" -> Triple(BudRose, BudRoseBg, "Excedido")
        "WARNING_80" -> Triple(BudAmber, BudAmberBg, "Alerta 80%")
        "WARNING_50" -> Triple(BudCobalt, BudIceBg, "Mitad 50%")
        else -> Triple(BudEmerald, BudEmeraldBg, "En control")
    }
    val progressTarget = (budget.percentageUsed.toFloat() / 100f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "budgetCardProgress"
    )
    val pctDisplay = budget.percentageUsed.setScale(0, RoundingMode.HALF_UP).toInt().coerceAtLeast(0)
    val isExceeded = budget.remainingAmount.signum() < 0
    val masked = remember(budget.currency) { "${CurrencyFormatter.symbolFor(budget.currency)} ••••" }

    val spentText = if (amountsVisible) CurrencyFormatter.format(budget.spentAmount, budget.currency) else masked
    val limitText = if (amountsVisible) CurrencyFormatter.format(budget.budgetedAmount, budget.currency) else masked
    val remainingText = if (amountsVisible) {
        CurrencyFormatter.format(budget.remainingAmount.abs(), budget.currency)
    } else masked

    val periodTag = when (budget.periodType) {
        "WEEKLY" -> "Semanal"
        "MONTHLY" -> "Mensual"
        else -> "Personalizado"
    }
    val dateRangeText = remember(budget.startDate, budget.endDate) {
        val s = DateTimeUtils.formatLocalDate(budget.startDate).replace(".", "")
        val e = DateTimeUtils.formatLocalDate(budget.endDate).replace(".", "")
        "$s – $e"
    }
    val daysLeftLabel = remember(budget.endDate, budget.status) {
        if (budget.status != "ACTIVE") null
        else runCatching {
            val end = LocalDate.parse(budget.endDate)
            val days = ChronoUnit.DAYS.between(LocalDate.now(), end)
            when {
                days < 0 -> "Finalizado"
                days == 0L -> "Último día"
                days == 1L -> "1 día restante"
                else -> "$days días restantes"
            }
        }.getOrNull()
    }

    val shape = RoundedCornerShape(26.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 9.dp,
                shape = shape,
                ambientColor = BudMidnightNavy.copy(alpha = 0.08f),
                spotColor = BudMidnightNavy.copy(alpha = 0.11f)
            ),
        shape = shape,
        color = Color.White,
        border = BorderStroke(
            width = if (isExceeded) 1.2.dp else 1.dp,
            color = if (isExceeded) BudRose.copy(alpha = 0.30f) else BudCardBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            // 1. Fila superior: anillo de ejecución + título/chips + insignia de alerta
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 4.8.dp.toPx()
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
                    Text(
                        text = "${pctDisplay.coerceAtMost(999)}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = BudInkTitle
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = budget.name,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.2).sp,
                        color = BudInkTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BudSoftSurface,
                            border = BorderStroke(0.8.dp, BudSoftBorder)
                        ) {
                            Text(
                                text = budget.categoryName ?: "General",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BudMidnightNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "· $periodTag",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = BudInkMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isAlertBudget(budget)) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = alertText,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Barra de progreso con marcadores visuales de hitos al 50% y 80%
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.13f))
            ) {
                if (animatedProgress > 0.005f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = animatedProgress.coerceAtLeast(0.03f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0.72f)))
                            )
                    )
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    listOf(0.50f, 0.80f).forEach { mark ->
                        val x = size.width * mark
                        drawLine(
                            color = Color.White.copy(alpha = 0.72f),
                            start = Offset(x, 1.dp.toPx()),
                            end = Offset(x, size.height - 1.dp.toPx()),
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Franja de 3 métricas: Gastado / Límite / Restante o Excedido
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = BudSoftSurface,
                border = BorderStroke(1.dp, BudSoftBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BudgetMetricCell(
                        label = "Gastado",
                        value = spentText,
                        valueColor = BudInkTitle,
                        alignment = Alignment.Start,
                        modifier = Modifier.weight(1f)
                    )
                    BudgetMetricCell(
                        label = "Límite",
                        value = limitText,
                        valueColor = BudInkMuted,
                        alignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    )
                    BudgetMetricCell(
                        label = if (isExceeded) "Excedido" else "Disponible",
                        value = if (isExceeded) "-$remainingText" else remainingText,
                        valueColor = if (isExceeded) BudRose else BudEmerald,
                        alignment = Alignment.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(11.dp))

            // 4. Pie con vigencia, días restantes y botón Archivar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = BudAzure,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (daysLeftLabel != null) "$dateRangeText · $daysLeftLabel" else dateRangeText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = BudInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (budget.status == "ACTIVE") {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onRequestArchive),
                        shape = RoundedCornerShape(50),
                        color = BudSoftSurface,
                        border = BorderStroke(1.dp, BudSoftBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = null,
                                tint = BudInkMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Archivar",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = BudInkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetMetricCell(
    label: String,
    value: String,
    valueColor: Color,
    alignment: Alignment.Horizontal,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = BudInkMuted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BudgetsEmptyBentoCard(
    showHistory: Boolean,
    onCreateClick: () -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = BudMidnightNavy.copy(alpha = 0.08f),
                spotColor = BudMidnightNavy.copy(alpha = 0.11f)
            ),
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, BudCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(BudIceBg)
                    .border(1.dp, BudIceBorder, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = BudCobalt,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (showHistory) "Historial vacío" else "Sin presupuestos activos",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BudInkTitle
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (showHistory) {
                    "Los presupuestos archivados o vencidos aparecerán aquí para tu seguimiento."
                } else {
                    "Define límites mensuales o semanales por categoría y recibe alertas al 50%, 80% y 100%."
                },
                style = MaterialTheme.typography.bodySmall,
                color = BudInkMuted,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
            if (!showHistory) {
                Spacer(modifier = Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(BudMidnightDeep, BudCobalt, BudAzure)))
                        .clickable(onClick = onCreateClick),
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
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Crear presupuesto",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateBudgetSheetContent(
    categories: List<Category>,
    isSubmitting: Boolean,
    onSave: (String, Long?, String, String, String, String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val today = remember { LocalDate.now() }

    var name by remember { mutableStateOf("") }
    var selectedCatId by remember { mutableStateOf<Long?>(categories.firstOrNull()?.id) }
    var periodType by remember { mutableStateOf("MONTHLY") }
    var amount by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf(today.withDayOfMonth(1)) }
    var endDate by remember { mutableStateOf(today.withDayOfMonth(today.lengthOfMonth())) }
    var datePickerTarget by remember { mutableStateOf<BudgetDatePickerTarget?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Text(
            text = "NUEVO LÍMITE",
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.0.sp,
            color = BudAzure
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Crear presupuesto",
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = BudInkTitle
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Bloque editorial de monto límite + chips rápidos
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = BudSoftSurface,
            border = BorderStroke(1.2.dp, BudSoftBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "MONTO LÍMITE",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = BudInkMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "S/",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BudCobalt
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (amount.isBlank()) {
                            Text(
                                text = "0.00",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFB5C4DD)
                            )
                        }
                        BasicTextField(
                            value = amount,
                            onValueChange = { amount = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BudInkTitle,
                                fontFeatureSettings = "tnum"
                            ),
                            cursorBrush = SolidColor(BudCobalt),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf("300", "500", "800", "1200", "2000").forEach { preset ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    amount = preset
                                },
                            shape = RoundedCornerShape(50),
                            color = Color.White,
                            border = BorderStroke(1.dp, BudSoftBorder)
                        ) {
                            Text(
                                text = "S/ $preset",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = BudMidnightNavy,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Nombre del presupuesto
        Text(
            text = "Nombre del presupuesto",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1E325C),
            modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = { Text("Ej. Alimentación del mes, Transporte...", color = Color(0xFF8FA0BE)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = BudSoftSurface,
                focusedBorderColor = BudCobalt,
                unfocusedBorderColor = BudSoftBorder,
                cursorColor = BudCobalt
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Categoría de gasto
        Text(
            text = "Categoría a controlar",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1E325C),
            modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BudgetCategoryChip(
                label = "General (todas)",
                dotColor = BudCobalt,
                selected = selectedCatId == null,
                onClick = {
                    selectedCatId = null
                    if (name.isBlank()) name = "Presupuesto general"
                }
            )
            categories.forEach { cat ->
                BudgetCategoryChip(
                    label = cat.name,
                    dotColor = parseSafeColor(cat.colorHex, BudCobalt),
                    selected = selectedCatId == cat.id,
                    onClick = {
                        selectedCatId = cat.id
                        if (name.isBlank()) name = cat.name
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Frecuencia del período
        Text(
            text = "Período",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1E325C),
            modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
        )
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
                listOf("MONTHLY" to "Mensual", "WEEKLY" to "Semanal", "CUSTOM" to "Personal.").forEach { (code, label) ->
                    val selected = periodType == code
                    val bg by animateColorAsState(
                        targetValue = if (selected) BudMidnightNavy else Color.Transparent,
                        animationSpec = tween(200),
                        label = "budPeriodBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) Color.White else BudInkMuted,
                        animationSpec = tween(200),
                        label = "budPeriodFg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .clickable {
                                periodType = code
                                if (code == "WEEKLY") {
                                    startDate = today
                                    endDate = today.plusDays(6)
                                } else if (code == "MONTHLY") {
                                    startDate = today.withDayOfMonth(1)
                                    endDate = today.withDayOfMonth(today.lengthOfMonth())
                                }
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = fg
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Selectores visuales de fecha con DatePicker nativo
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BudgetDateFieldTile(
                label = "Inicio",
                dateText = DateTimeUtils.formatLocalDate(startDate.toString()).replace(".", ""),
                onClick = { datePickerTarget = BudgetDatePickerTarget.START },
                modifier = Modifier.weight(1f)
            )
            BudgetDateFieldTile(
                label = "Fin",
                dateText = DateTimeUtils.formatLocalDate(endDate.toString()).replace(".", ""),
                onClick = { datePickerTarget = BudgetDatePickerTarget.END },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Nota informativa de alertas automáticas
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = BudIceBg,
            border = BorderStroke(1.dp, BudIceBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = BudCobalt,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Activaremos alertas automáticas al 50%, 80% y 100% del monto definido.",
                    fontSize = 11.sp,
                    color = BudInkTitle,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 15.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        val canSubmit = name.isNotBlank() && amount.isNotBlank() && !isSubmitting
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .shadow(
                    elevation = if (canSubmit) 10.dp else 2.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = BudCobalt.copy(alpha = 0.28f),
                    spotColor = BudCobalt.copy(alpha = 0.34f)
                )
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        if (canSubmit) listOf(BudMidnightDeep, BudCobalt, BudAzure)
                        else listOf(
                            BudMidnightDeep.copy(alpha = 0.45f),
                            BudCobalt.copy(alpha = 0.45f),
                            BudAzure.copy(alpha = 0.45f)
                        )
                    )
                )
                .clickable(enabled = !isSubmitting) {
                    focusManager.clearFocus()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSave(
                        name.trim(),
                        selectedCatId,
                        periodType,
                        amount.trim(),
                        startDate.toString(),
                        endDate.toString()
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.4.dp
                )
            } else {
                Text(
                    text = "Crear presupuesto",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    // Material 3 DatePickerDialog (conversión UTC exacta sin desfase de zona horaria)
    datePickerTarget?.let { target ->
        val initialDate = if (target == BudgetDatePickerTarget.START) startDate else endDate
        val initialMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { datePickerTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            if (target == BudgetDatePickerTarget.START) {
                                startDate = picked
                                if (endDate.isBefore(picked)) endDate = picked
                            } else {
                                endDate = picked
                                if (startDate.isAfter(picked)) startDate = picked
                            }
                            periodType = "CUSTOM"
                        }
                        datePickerTarget = null
                    }
                ) {
                    Text("Aceptar", color = BudCobalt, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { datePickerTarget = null }) {
                    Text("Cancelar", color = BudInkMuted)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun BudgetCategoryChip(
    label: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) BudMidnightNavy else BudSoftSurface,
        border = BorderStroke(1.dp, if (selected) BudMidnightNavy else BudSoftBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color(0xFF7DD3FC) else dotColor)
            )
            Text(
                text = label,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) Color.White else BudInkTitle,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BudgetDateFieldTile(
    label: String,
    dateText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = BudSoftSurface,
        border = BorderStroke(1.dp, BudSoftBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = BudCobalt,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BudInkMuted
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = BudInkTitle,
                    maxLines = 1
                )
            }
        }
    }
}

private fun isAlertBudget(budget: BudgetItem): Boolean =
    budget.alertLevel == "EXCEEDED" || budget.alertLevel == "LIMIT_100" || budget.alertLevel == "WARNING_80"

private fun budgetTwoToneAmount(
    amount: String,
    baseColor: Color,
    decimalAlpha: Float,
    visible: Boolean
): AnnotatedString {
    val dotIdx = if (visible) amount.lastIndexOf('.') else -1
    return buildAnnotatedString {
        if (dotIdx > 0) {
            withStyle(SpanStyle(color = baseColor)) {
                append(amount.substring(0, dotIdx))
            }
            withStyle(SpanStyle(color = baseColor.copy(alpha = decimalAlpha))) {
                append(amount.substring(dotIdx))
            }
        } else {
            withStyle(SpanStyle(color = baseColor)) {
                append(amount)
            }
        }
    }
}
