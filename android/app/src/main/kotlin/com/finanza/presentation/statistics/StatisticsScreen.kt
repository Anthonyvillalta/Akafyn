package com.finanza.presentation.statistics

import android.app.Activity
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.common.UiState
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.components.charts.ChartBarGroup
import com.finanza.core.designsystem.components.charts.ChartLinePoint
import com.finanza.core.designsystem.components.charts.ChartSlice
import com.finanza.core.designsystem.components.charts.FinanzaBarChart
import com.finanza.core.designsystem.components.charts.FinanzaDonutChart
import com.finanza.core.designsystem.components.charts.FinanzaLineChart
import com.finanza.core.designsystem.components.charts.sampleLineChartPoints
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.CashFlowReport
import com.finanza.domain.model.CategoryDistribution
import com.finanza.domain.model.IncomeExpenseReport
import com.finanza.domain.model.ReportPeriodOption
import com.finanza.presentation.dashboard.parseSafeColor
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val StatsMidnightDeep = Color(0xFF02113B)
private val StatsMidnightNavy = Color(0xFF03236B)
private val StatsCobalt = Color(0xFF0047BA)
private val StatsAzure = Color(0xFF1F74E6)
private val StatsSkyGlow = Color(0xFF4CA2FF)
private val StatsInkTitle = Color(0xFF061B4E)
private val StatsInkMuted = Color(0xFF5E7196)
private val StatsCardBorder = Color(0xFFE2ECFA)
private val StatsSoftSurface = Color(0xFFF4F8FF)
private val StatsSoftBorder = Color(0xFFE4EEFC)
private val StatsEmerald = Color(0xFF059669)
private val StatsEmeraldBg = Color(0xFFE6F9F0)
private val StatsRose = Color(0xFFE11D48)
private val StatsRoseBg = Color(0xFFFFF0F3)

@Composable
fun StatisticsScreen(
    onBack: (() -> Unit)? = null,
    onShowMessage: suspend (String) -> Unit,
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val context = LocalContext.current
    val view = LocalView.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var amountsVisible by rememberSaveable { mutableStateOf(true) }

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            when (eff) {
                is StatisticsEffect.ShowMessage -> onShowMessage(eff.message)
                is StatisticsEffect.OpenExportedFile -> {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        eff.file
                    )
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, eff.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, "Abrir reporte Akafyn")) }
                        .onFailure { onShowMessage("Reporte guardado en caché: ${eff.file.name}") }
                }
            }
        }
    }

    when (val content = state.contentState) {
        is UiState.Loading -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
            ) {
                StatisticsMidnightHero(
                    selectedPeriod = state.selectedPeriod,
                    cashFlow = null,
                    amountsVisible = amountsVisible,
                    onBack = onBack,
                    onToggleVisibility = { amountsVisible = !amountsVisible },
                    onQuickExportClick = null,
                    onSelectPeriod = viewModel::selectPeriod
                )
                FinanzaLoadingState("Analizando tus estadísticas...")
            }
        }
        is UiState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
            ) {
                StatisticsMidnightHero(
                    selectedPeriod = state.selectedPeriod,
                    cashFlow = null,
                    amountsVisible = amountsVisible,
                    onBack = onBack,
                    onToggleVisibility = { amountsVisible = !amountsVisible },
                    onQuickExportClick = null,
                    onSelectPeriod = viewModel::selectPeriod
                )
                FinanzaErrorState(content.message, onRetry = viewModel::loadAll)
            }
        }
        is UiState.Empty -> Unit
        is UiState.Success -> {
            val bundle = content.data
            val currency = bundle.cashFlow.baseCurrency

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Hero ejecutivo Midnight Glass con Flujo Neto, Entradas/Salidas y selector de período
                item(key = "stats_hero") {
                    StatisticsMidnightHero(
                        selectedPeriod = state.selectedPeriod,
                        cashFlow = bundle.cashFlow,
                        amountsVisible = amountsVisible,
                        onBack = onBack,
                        onToggleVisibility = { amountsVisible = !amountsVisible },
                        onQuickExportClick = {
                            scope.launch { listState.animateScrollToItem(4) }
                        },
                        onSelectPeriod = viewModel::selectPeriod
                    )
                }

                // 2. Tarjeta Bento: Evolución del saldo interactiva con scrub háptico y Mínimo/Máximo
                item(key = "stats_cashflow") {
                    CashFlowEvolutionBentoCard(
                        cashFlow = bundle.cashFlow,
                        amountsVisible = amountsVisible,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }

                // 3. Tarjeta Bento: Comparación Ingresos vs Gastos con barras animadas y selector de año
                item(key = "stats_comparison") {
                    IncomeExpenseComparisonBentoCard(
                        report = bundle.incomeExpense,
                        granularity = state.granularity,
                        selectedYear = state.selectedYear,
                        amountsVisible = amountsVisible,
                        onSelectGranularity = viewModel::selectGranularity,
                        onSelectYear = viewModel::selectYear,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }

                // 4. Tarjeta Bento: Distribución por categoría con Donut interactivo y toggle Gastos/Ingresos
                item(key = "stats_categories") {
                    CategoryDistributionBentoCard(
                        distribution = bundle.categories,
                        flowType = state.categoryFlowType,
                        amountsVisible = amountsVisible,
                        onSelectFlowType = viewModel::selectCategoryFlow,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }

                // 5. Tarjeta Bento: Centro de exportación ejecutiva PDF y Excel
                item(key = "stats_export") {
                    ExecutiveExportReportsBentoCard(
                        selectedPeriod = state.selectedPeriod,
                        currency = currency,
                        isExporting = state.isExporting,
                        exportingFormat = state.exportingFormat,
                        onExportPdf = viewModel::exportPdf,
                        onExportExcel = viewModel::exportExcel,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatisticsMidnightHero(
    selectedPeriod: ReportPeriodOption,
    cashFlow: CashFlowReport?,
    amountsVisible: Boolean,
    onBack: (() -> Unit)?,
    onToggleVisibility: () -> Unit,
    onQuickExportClick: (() -> Unit)?,
    onSelectPeriod: (ReportPeriodOption) -> Unit
) {
    val periodOptions = remember {
        listOf(
            ReportPeriodOption.THIS_WEEK to "Semana",
            ReportPeriodOption.THIS_MONTH to "Este mes",
            ReportPeriodOption.LAST_3_MONTHS to "3 meses",
            ReportPeriodOption.THIS_YEAR to "Este año"
        )
    }
    val activePeriodLabel = remember(selectedPeriod) {
        when (selectedPeriod) {
            ReportPeriodOption.THIS_WEEK -> "ESTA SEMANA"
            ReportPeriodOption.THIS_MONTH -> "ESTE MES"
            ReportPeriodOption.LAST_3_MONTHS -> "ÚLTIMOS 3 MESES"
            ReportPeriodOption.THIS_YEAR -> "ESTE AÑO"
            ReportPeriodOption.CUSTOM -> "PERSONALIZADO"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        StatsMidnightDeep,
                        StatsMidnightNavy,
                        StatsCobalt,
                        StatsAzure
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        StatsSkyGlow.copy(alpha = 0.34f),
                        StatsAzure.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.86f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.86f),
                radius = size.width * 0.72f
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.width * 0.44f,
                center = Offset(size.width * 0.94f, size.height * 0.12f),
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.04f),
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.94f, size.height * 0.12f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp)
        ) {
            // Fila superior: regreso + título editorial + privacidad + acceso rápido a exportar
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
                        text = "INTELIGENCIA FINANCIERA",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp,
                        color = Color(0xFFBAE6FD)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "Estadísticas y reportes",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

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

                    if (onQuickExportClick != null) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                .clickable(onClick = onQuickExportClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileDownload,
                                contentDescription = "Ir a exportar reportes",
                                tint = Color(0xFFBAE6FD),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            if (cashFlow != null) {
                val currency = cashFlow.baseCurrency
                val masked = "${CurrencyFormatter.symbolFor(currency)} ••••"
                val netText = if (amountsVisible) {
                    CurrencyFormatter.format(cashFlow.netCashFlow, currency, showSign = true)
                } else {
                    masked
                }
                val inflowText = if (amountsVisible) {
                    CurrencyFormatter.format(cashFlow.totalInflow, currency)
                } else {
                    masked
                }
                val outflowText = if (amountsVisible) {
                    CurrencyFormatter.format(cashFlow.totalOutflow, currency)
                } else {
                    masked
                }
                val inflowDouble = cashFlow.totalInflow.toDouble().coerceAtLeast(0.0)
                val netDouble = cashFlow.netCashFlow.toDouble()
                val (rateLabel, rateBg, rateFg) = when {
                    inflowDouble > 0.005 && netDouble >= 0.0 -> {
                        val savedPct = ((netDouble / inflowDouble) * 100.0).roundToInt().coerceIn(0, 100)
                        Triple("↗ Ahorro $savedPct%", Color(0xFF10B981).copy(alpha = 0.24f), Color(0xFFA7F3D0))
                    }
                    netDouble < -0.005 -> {
                        Triple("↘ Déficit neto", Color(0xFFF43F5E).copy(alpha = 0.24f), Color(0xFFFECDD3))
                    }
                    else -> Triple("• Equilibrado", Color.White.copy(alpha = 0.14f), Color(0xFFBAE6FD))
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FLUJO NETO · $activePeriodLabel",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = rateBg,
                        border = BorderStroke(0.8.dp, rateFg.copy(alpha = 0.30f))
                    ) {
                        Text(
                            text = rateLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = rateFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = statsTwoToneAmount(netText, Color.White, 0.56f, amountsVisible),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Dos tarjetas translúcidas de Entradas y Salidas dentro del Hero
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroFlowMiniCard(
                        label = "Entradas",
                        amount = inflowText,
                        icon = Icons.Rounded.SouthWest,
                        accent = Color(0xFF34D399),
                        modifier = Modifier.weight(1f)
                    )
                    HeroFlowMiniCard(
                        label = "Salidas",
                        amount = outflowText,
                        icon = Icons.Rounded.NorthEast,
                        accent = Color(0xFFFB7185),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Selector de período integrado en cápsula translúcida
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
                    periodOptions.forEach { (option, label) ->
                        val selected = selectedPeriod == option
                        val bg by animateColorAsState(
                            targetValue = if (selected) Color.White else Color.Transparent,
                            animationSpec = tween(200),
                            label = "heroPeriodBg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) StatsMidnightNavy else Color.White.copy(alpha = 0.84f),
                            animationSpec = tween(200),
                            label = "heroPeriodFg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bg)
                                .clickable { onSelectPeriod(option) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = fg,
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
private fun HeroFlowMiniCard(
    label: String,
    amount: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.74f),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = amount,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.2).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CashFlowEvolutionBentoCard(
    cashFlow: CashFlowReport,
    amountsVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val currency = cashFlow.baseCurrency
    val rawPoints = remember(cashFlow.balanceEvolution) {
        cashFlow.balanceEvolution.map { ChartLinePoint(it.label, it.balance.toFloat()) }
    }
    val plotted = remember(rawPoints) { sampleLineChartPoints(rawPoints, maxPoints = 45) }
    var selectedIdx by remember(plotted) { mutableStateOf(plotted.lastIndex.coerceAtLeast(0)) }

    val safeIdx = selectedIdx.coerceIn(0, plotted.lastIndex.coerceAtLeast(0))
    val activePoint = plotted.getOrNull(safeIdx)
    val firstVal = plotted.firstOrNull()?.value ?: 0f
    val activeVal = activePoint?.value ?: 0f
    val delta = activeVal - firstVal

    val masked = remember(currency) { "${CurrencyFormatter.symbolFor(currency)} ••••" }
    val activeFormatted = if (amountsVisible) {
        CurrencyFormatter.format(BigDecimal.valueOf(activeVal.toDouble()), currency)
    } else {
        masked
    }
    val pctSuffix = remember(firstVal, delta) {
        if (abs(firstVal) > 0.005f && abs(delta) > 0.005f) {
            val pct = (delta / abs(firstVal)) * 100f
            val sign = if (pct >= 0f) "+" else ""
            String.format(Locale.US, " (%s%.1f%%)", sign, pct)
        } else ""
    }
    val deltaFormatted = CurrencyFormatter.format(BigDecimal.valueOf(delta.toDouble()), currency, showSign = true)
    val (deltaBg, deltaFg, deltaLabel) = when {
        delta > 0.005f -> Triple(
            StatsEmeraldBg,
            StatsEmerald,
            if (amountsVisible) "↗ $deltaFormatted$pctSuffix" else "↗ ••••"
        )
        delta < -0.005f -> Triple(
            StatsRoseBg,
            StatsRose,
            if (amountsVisible) "↘ $deltaFormatted$pctSuffix" else "↘ ••••"
        )
        else -> Triple(Color(0xFFEEF4FF), StatsAzure, "• Sin variación")
    }

    val minIdx = remember(plotted) {
        plotted.indices.minByOrNull { plotted[it].value } ?: 0
    }
    val maxIdx = remember(plotted) {
        plotted.indices.maxByOrNull { plotted[it].value } ?: 0
    }

    StatisticsBentoCard(modifier = modifier) {
        StatisticsCardHeader(
            icon = Icons.Rounded.AutoGraph,
            eyebrow = "TENDENCIA DEL SALDO",
            title = "Evolución del flujo",
            trailing = {
                Surface(shape = RoundedCornerShape(50), color = deltaBg) {
                    Text(
                        text = deltaLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = deltaFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (plotted.isNotEmpty()) {
            Text(
                text = statsTwoToneAmount(activeFormatted, StatsInkTitle, 0.40f, amountsVisible),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.7).sp,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "Saldo al ${activePoint?.label ?: ""} · toca o desliza para explorar",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = StatsInkMuted
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        FinanzaLineChart(
            points = plotted,
            selectedIndex = safeIdx,
            onSelectIndex = { selectedIdx = it },
            tooltipTextProvider = { pt ->
                val valueLabel = if (amountsVisible) {
                    CurrencyFormatter.format(BigDecimal.valueOf(pt.value.toDouble()), currency)
                } else {
                    masked
                }
                "${pt.label} · $valueLabel"
            }
        )

        if (plotted.size >= 2) {
            val minPoint = plotted[minIdx]
            val maxPoint = plotted[maxIdx]
            val minFormatted = if (amountsVisible) {
                CurrencyFormatter.format(BigDecimal.valueOf(minPoint.value.toDouble()), currency)
            } else masked
            val maxFormatted = if (amountsVisible) {
                CurrencyFormatter.format(BigDecimal.valueOf(maxPoint.value.toDouble()), currency)
            } else masked

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatBoundTile(
                    label = "Mínimo",
                    dateLabel = minPoint.label,
                    amount = minFormatted,
                    icon = Icons.Rounded.SouthWest,
                    accent = StatsRose,
                    isActive = safeIdx == minIdx,
                    onClick = { selectedIdx = minIdx },
                    modifier = Modifier.weight(1f)
                )
                StatBoundTile(
                    label = "Máximo",
                    dateLabel = maxPoint.label,
                    amount = maxFormatted,
                    icon = Icons.Rounded.NorthEast,
                    accent = StatsEmerald,
                    isActive = safeIdx == maxIdx,
                    onClick = { selectedIdx = maxIdx },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatBoundTile(
    label: String,
    dateLabel: String,
    amount: String,
    icon: ImageVector,
    accent: Color,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) Color(0xFFEEF4FF) else StatsSoftSurface,
        border = BorderStroke(1.dp, if (isActive) StatsCobalt.copy(alpha = 0.35f) else StatsSoftBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = StatsInkMuted
                    )
                }
                Text(
                    text = dateLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StatsAzure
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = StatsInkTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun IncomeExpenseComparisonBentoCard(
    report: IncomeExpenseReport,
    granularity: String,
    selectedYear: Int,
    amountsVisible: Boolean,
    onSelectGranularity: (String) -> Unit,
    onSelectYear: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = report.baseCurrency
    val masked = remember(currency) { "${CurrencyFormatter.symbolFor(currency)} ••••" }
    val groups = remember(report.series) {
        report.series.map { ChartBarGroup(it.label, it.income.toFloat(), it.expense.toFloat()) }
    }
    val visible = remember(groups) { if (groups.size > 12) groups.takeLast(12) else groups }
    val defaultFocused = remember(visible) {
        visible.indexOfLast { it.income > 0.001f || it.expense > 0.001f }
            .takeIf { it >= 0 }
            ?: visible.lastIndex.coerceAtLeast(0)
    }
    var focusedIdx by remember(visible) { mutableStateOf(defaultFocused) }
    val safeIdx = focusedIdx.coerceIn(0, visible.lastIndex.coerceAtLeast(0))
    val focusedGroup = visible.getOrNull(safeIdx)
    val maxYear = remember { LocalDate.now().year + 1 }

    StatisticsBentoCard(modifier = modifier) {
        StatisticsCardHeader(
            icon = Icons.Rounded.BarChart,
            eyebrow = "BALANCE COMPARATIVO",
            title = "Ingresos vs. gastos",
            trailing = if (granularity == "MONTHLY") {
                {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = StatsSoftSurface,
                        border = BorderStroke(1.dp, StatsSoftBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = selectedYear > 2020) {
                                        onSelectYear(selectedYear - 1)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Año anterior",
                                    tint = if (selectedYear > 2020) StatsMidnightNavy else StatsInkMuted.copy(alpha = 0.4f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = selectedYear.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = StatsInkTitle,
                                modifier = Modifier.padding(horizontal = 5.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = selectedYear < maxYear) {
                                        onSelectYear(selectedYear + 1)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Año siguiente",
                                    tint = if (selectedYear < maxYear) StatsMidnightNavy else StatsInkMuted.copy(alpha = 0.4f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            } else null
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Selector segmentado Mensual / Anual
        StatsSegmentedToggle(
            options = listOf("MONTHLY" to "Mensual ($selectedYear)", "YEARLY" to "Anual"),
            selected = granularity,
            activeColorProvider = { StatsMidnightNavy },
            onSelect = onSelectGranularity
        )

        if (focusedGroup != null) {
            val incVal = BigDecimal.valueOf(focusedGroup.income.toDouble())
            val expVal = BigDecimal.valueOf(focusedGroup.expense.toDouble())
            val netVal = incVal.subtract(expVal)
            val incLabel = if (amountsVisible) CurrencyFormatter.format(incVal, currency) else masked
            val expLabel = if (amountsVisible) CurrencyFormatter.format(expVal, currency) else masked
            val netLabel = if (amountsVisible) CurrencyFormatter.format(netVal, currency, showSign = true) else masked
            val netPositive = netVal >= BigDecimal.ZERO

            Spacer(modifier = Modifier.height(14.dp))

            // Panel inspector en vivo de la columna seleccionada
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = StatsSoftSurface,
                border = BorderStroke(1.dp, StatsSoftBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Detalle · ${focusedGroup.label}",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = StatsInkTitle
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (netPositive) StatsEmeraldBg else StatsRoseBg
                        ) {
                            Text(
                                text = "Neto $netLabel",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (netPositive) StatsEmerald else StatsRose,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BarLegendMetric(
                            dotColor = StatsEmerald,
                            label = "Ingresos",
                            amount = incLabel,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(Color(0xFFDCE7FA))
                        )
                        BarLegendMetric(
                            dotColor = StatsRose,
                            label = "Gastos",
                            amount = expLabel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        FinanzaBarChart(
            groups = visible,
            selectedIndex = safeIdx,
            onSelectIndex = { focusedIdx = it }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Resumen consolidado del reporte (total ingresos / total gastos)
        val totalInc = if (amountsVisible) CurrencyFormatter.format(report.totalIncome, currency) else masked
        val totalExp = if (amountsVisible) CurrencyFormatter.format(report.totalExpense, currency) else masked
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFF7FAFF),
            border = BorderStroke(1.dp, Color(0xFFE7EFFC))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (granularity == "MONTHLY") "Acumulado $selectedYear" else "Acumulado histórico",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StatsInkMuted
                )
                Text(
                    text = "$totalInc  ·  $totalExp",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = StatsInkTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BarLegendMetric(
    dotColor: Color,
    label: String,
    amount: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = StatsInkMuted
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = amount,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = StatsInkTitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CategoryDistributionBentoCard(
    distribution: CategoryDistribution,
    flowType: String,
    amountsVisible: Boolean,
    onSelectFlowType: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = distribution.baseCurrency
    val masked = remember(currency) { "${CurrencyFormatter.symbolFor(currency)} ••••" }
    val isExpense = flowType == "EXPENSE"

    val slices = remember(distribution.items, currency, amountsVisible) {
        distribution.items.map {
            ChartSlice(
                label = it.categoryName,
                value = it.amount.toFloat(),
                color = parseSafeColor(it.colorHex, if (isExpense) StatsCobalt else StatsEmerald),
                formattedValue = if (amountsVisible) CurrencyFormatter.format(it.amount, currency) else masked,
                subtitle = if (it.transactionCount == 1) "1 movimiento" else "${it.transactionCount} movimientos"
            )
        }
    }
    var selectedIdx by remember(slices) { mutableStateOf<Int?>(null) }
    val visibleSlices = remember(slices) { slices.take(5) }
    val totalVal = remember(slices) { slices.sumOf { it.value.toDouble() }.toFloat() }
    val selectedSlice = selectedIdx?.let { visibleSlices.getOrNull(it) }
    val totalFormatted = if (amountsVisible) {
        CurrencyFormatter.format(distribution.totalAmount, currency)
    } else masked

    val heroAmount = selectedSlice?.formattedValue ?: totalFormatted
    val heroCaption = if (selectedSlice != null) {
        val sub = selectedSlice.subtitle?.let { " · $it" }.orEmpty()
        "${selectedSlice.label}$sub"
    } else {
        val n = distribution.items.size
        val kind = if (isExpense) "gasto" else "ingreso"
        if (n == 1) "1 categoría de $kind" else "$n categorías de $kind"
    }
    val badgeColor = selectedSlice?.color ?: (if (isExpense) StatsRose else StatsEmerald)
    val badgeText = if (selectedSlice != null && totalVal > 0f) {
        val pct = ((selectedSlice.value / totalVal) * 100f).roundToInt().coerceIn(0, 100)
        "$pct% del total"
    } else if (visibleSlices.isNotEmpty() && totalVal > 0f) {
        val top = visibleSlices.first()
        val topPct = ((top.value / totalVal) * 100f).roundToInt().coerceIn(0, 100)
        "Top: ${top.label} · $topPct%"
    } else null

    StatisticsBentoCard(modifier = modifier) {
        StatisticsCardHeader(
            icon = Icons.Rounded.DonutLarge,
            eyebrow = "ANÁLISIS POR RUBRO",
            title = "Distribución por categoría"
        )

        Spacer(modifier = Modifier.height(14.dp))

        StatsSegmentedToggle(
            options = listOf("EXPENSE" to "Gastos", "INCOME" to "Ingresos"),
            selected = flowType,
            activeColorProvider = { opt -> if (opt == "EXPENSE") StatsRose else StatsEmerald },
            onSelect = onSelectFlowType
        )

        Spacer(modifier = Modifier.height(16.dp))

        // KPI interactivo sincronizado con la rebanada seleccionada
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = statsTwoToneAmount(heroAmount, StatsInkTitle, 0.38f, amountsVisible),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp,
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
                        color = StatsInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (badgeText != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeColor.copy(alpha = 0.13f)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = badgeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        FinanzaDonutChart(
            slices = slices,
            centerTitle = if (isExpense) "Total gastos" else "Total ingresos",
            centerSubtitle = totalFormatted,
            selectedIndex = selectedIdx,
            onSelectIndex = { selectedIdx = it }
        )
    }
}

@Composable
private fun ExecutiveExportReportsBentoCard(
    selectedPeriod: ReportPeriodOption,
    currency: String,
    isExporting: Boolean,
    exportingFormat: String?,
    onExportPdf: () -> Unit,
    onExportExcel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    StatisticsBentoCard(modifier = modifier) {
        StatisticsCardHeader(
            icon = Icons.Rounded.Description,
            eyebrow = "REPORTES DESCARGABLES",
            title = "Exportar estado financiero",
            trailing = {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFEEF4FF),
                    border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                ) {
                    Text(
                        text = selectedPeriod.label,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = StatsCobalt,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Genera tu reporte ejecutivo del período en moneda $currency listo para compartir o archivar.",
            style = MaterialTheme.typography.bodySmall,
            color = StatsInkMuted,
            lineHeight = 17.sp
        )

        Spacer(modifier = Modifier.height(15.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExportFormatCard(
                title = "Reporte PDF",
                subtitle = "Resumen visual ejecutivo",
                buttonText = "Descargar PDF",
                icon = Icons.Rounded.PictureAsPdf,
                badgeBg = StatsRoseBg,
                badgeTint = StatsRose,
                ctaBrush = Brush.horizontalGradient(
                    listOf(StatsMidnightDeep, StatsCobalt, StatsAzure)
                ),
                isLoading = exportingFormat == "PDF",
                enabled = !isExporting,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onExportPdf()
                },
                modifier = Modifier.weight(1f)
            )

            ExportFormatCard(
                title = "Hoja Excel",
                subtitle = "Detalle .xlsx editable",
                buttonText = "Descargar .xlsx",
                icon = Icons.Rounded.TableChart,
                badgeBg = StatsEmeraldBg,
                badgeTint = StatsEmerald,
                ctaBrush = Brush.horizontalGradient(
                    listOf(Color(0xFF047857), StatsEmerald, Color(0xFF10B981))
                ),
                isLoading = exportingFormat == "EXCEL",
                enabled = !isExporting,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onExportExcel()
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ExportFormatCard(
    title: String,
    subtitle: String,
    buttonText: String,
    icon: ImageVector,
    badgeBg: Color,
    badgeTint: Color,
    ctaBrush: Brush,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = StatsSoftSurface,
        border = BorderStroke(1.dp, StatsSoftBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(badgeBg)
                    .border(1.dp, badgeTint.copy(alpha = 0.22f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(11.dp))

            Text(
                text = title,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = StatsInkTitle,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = StatsInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(13.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ctaBrush, alpha = if (enabled || isLoading) 1f else 0.55f)
                    .clickable(enabled = enabled, onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.2.dp
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = buttonText,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatisticsBentoCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = StatsMidnightNavy.copy(alpha = 0.09f),
                spotColor = StatsMidnightNavy.copy(alpha = 0.12f)
            ),
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, StatsCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun StatisticsCardHeader(
    icon: ImageVector,
    eyebrow: String,
    title: String,
    trailing: (@Composable () -> Unit)? = null
) {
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
                    ambientColor = StatsCobalt.copy(alpha = 0.28f),
                    spotColor = StatsCobalt.copy(alpha = 0.30f)
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(StatsMidnightDeep, StatsCobalt, StatsAzure))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(11.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = StatsAzure
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = title,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp,
                color = StatsInkTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun <T> StatsSegmentedToggle(
    options: List<Pair<T, String>>,
    selected: T,
    activeColorProvider: (T) -> Color,
    onSelect: (T) -> Unit
) {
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
            options.forEach { (value, label) ->
                val isSelected = value == selected
                val bg by animateColorAsState(
                    targetValue = if (isSelected) activeColorProvider(value) else Color.Transparent,
                    animationSpec = tween(200),
                    label = "statsSegmentBg"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) Color.White else StatsInkMuted,
                    animationSpec = tween(200),
                    label = "statsSegmentFg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .clickable { onSelect(value) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun statsTwoToneAmount(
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
