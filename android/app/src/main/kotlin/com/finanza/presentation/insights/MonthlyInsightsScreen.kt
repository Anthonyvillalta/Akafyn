package com.finanza.presentation.insights

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.MonthlyInsights
import com.finanza.domain.model.SmartInsight
import com.finanza.domain.repository.InsightsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth
import javax.inject.Inject

data class MonthlyInsightsUiState(
    val selectedYm: YearMonth = YearMonth.now(),
    val contentState: UiState<MonthlyInsights> = UiState.Loading
)

@HiltViewModel
class MonthlyInsightsViewModel @Inject constructor(
    private val insightsRepository: InsightsRepository,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(MonthlyInsightsUiState())
    val uiState: StateFlow<MonthlyInsightsUiState> = _uiState.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            eventsBus.events.collect { load(_uiState.value.selectedYm) }
        }
    }

    fun shiftMonth(delta: Long) {
        val next = _uiState.value.selectedYm.plusMonths(delta)
        if (next.isAfter(YearMonth.now())) return
        _uiState.update { it.copy(selectedYm = next) }
        load(next)
    }

    fun load(ym: YearMonth = _uiState.value.selectedYm) {
        viewModelScope.launch {
            if (_uiState.value.contentState !is UiState.Success) {
                _uiState.update { it.copy(contentState = UiState.Loading) }
            }
            when (val res = insightsRepository.getMonthlyInsights(ym.year, ym.monthValue)) {
                is AppResult.Success -> _uiState.update { it.copy(contentState = UiState.Success(res.data)) }
                is AppResult.Error -> _uiState.update { it.copy(contentState = UiState.Error(res.message)) }
            }
        }
    }
}

@Composable
fun MonthlyInsightsScreen(
    onBack: () -> Unit,
    viewModel: MonthlyInsightsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val canAdvance = state.selectedYm.isBefore(YearMonth.now())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CalMidnightDeep)
                .statusBarsPadding()
        )

        when (val content = state.contentState) {
            is UiState.Loading -> {
                InsightsScoreHero(
                    insights = null,
                    canAdvance = canAdvance,
                    onBack = onBack,
                    onPrevMonth = { viewModel.shiftMonth(-1) },
                    onNextMonth = { viewModel.shiftMonth(1) }
                )
                FinanzaLoadingState("Calculando tu salud financiera...")
            }
            is UiState.Error -> {
                InsightsScoreHero(
                    insights = null,
                    canAdvance = canAdvance,
                    onBack = onBack,
                    onPrevMonth = { viewModel.shiftMonth(-1) },
                    onNextMonth = { viewModel.shiftMonth(1) }
                )
                FinanzaErrorState(content.message, onRetry = { viewModel.load() })
            }
            is UiState.Empty -> Unit
            is UiState.Success -> {
                val data = content.data
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        InsightsScoreHero(
                            insights = data,
                            canAdvance = canAdvance,
                            onBack = onBack,
                            onPrevMonth = { viewModel.shiftMonth(-1) },
                            onNextMonth = { viewModel.shiftMonth(1) }
                        )
                    }

                    // 2x2 Bento KPIs
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                InsightKpiCard(
                                    label = "Ahorro neto",
                                    value = CurrencyFormatter.format(data.netSavings, data.baseCurrency),
                                    sub = "Tasa ${data.savingsRatePct.setScale(0, RoundingMode.HALF_UP)}%",
                                    accent = if (data.netSavings >= BigDecimal.ZERO) CalEmerald else CalRose,
                                    modifier = Modifier.weight(1f)
                                )
                                InsightKpiCard(
                                    label = "Gastos del mes",
                                    value = CurrencyFormatter.format(data.currentExpense, data.baseCurrency),
                                    sub = formatDeltaLabel(data.expenseDeltaPct),
                                    accent = if (data.expenseDeltaPct <= BigDecimal.ZERO) CalEmerald else CalRose,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                InsightKpiCard(
                                    label = "Ingresos del mes",
                                    value = CurrencyFormatter.format(data.currentIncome, data.baseCurrency),
                                    sub = formatDeltaLabel(data.incomeDeltaPct),
                                    accent = CalCobalt,
                                    modifier = Modifier.weight(1f)
                                )
                                InsightKpiCard(
                                    label = "Carga de deudas",
                                    value = "${data.debtToIncomePct.setScale(0, RoundingMode.HALF_UP)}%",
                                    sub = if (data.debtToIncomePct <= BigDecimal("30")) "Nivel saludable" else "Vigilar cuotas",
                                    accent = if (data.debtToIncomePct <= BigDecimal("30")) CalEmerald else Color(0xFFD97706),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Radar de Gastos Hormiga
                    item {
                        AntExpenseRadarCard(
                            data = data,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }

                    // Hallazgos inteligentes
                    item {
                        Text(
                            text = "Hallazgos inteligentes",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CalInkTitle,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }

                    items(data.insights) { highlight ->
                        SmartHighlightCard(
                            insight = highlight,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightsScoreHero(
    insights: MonthlyInsights?,
    canAdvance: Boolean,
    onBack: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val heroShape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
    val scoreFraction by animateFloatAsState(
        targetValue = ((insights?.healthScore ?: 0) / 100f).coerceIn(0f, 1f),
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "healthScoreArc"
    )
    val scoreColor = when {
        (insights?.healthScore ?: 0) >= 80 -> Color(0xFF34D399)
        (insights?.healthScore ?: 0) >= 65 -> Color(0xFF60A5FA)
        (insights?.healthScore ?: 0) >= 45 -> Color(0xFFFBBF24)
        else -> Color(0xFFFB7185)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(14.dp, heroShape, ambientColor = CalMidnightDeep.copy(alpha = 0.25f))
            .clip(heroShape)
            .background(Brush.verticalGradient(listOf(CalMidnightDeep, CalMidnightNavy, CalCobalt, CalAzure)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = "Salud Financiera",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.size(40.dp))
            }

            if (insights != null) {
                Spacer(modifier = Modifier.height(12.dp))
                // Selector de mes
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Mes anterior",
                            tint = Color.White,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onPrevMonth)
                        )
                        Text(
                            text = insights.monthLabel,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Mes siguiente",
                            tint = if (canAdvance) Color.White else Color.White.copy(alpha = 0.30f),
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable(enabled = canAdvance, onClick = onNextMonth)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Anillo de Score 0-100
                Box(
                    modifier = Modifier.size(126.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 10.dp.toPx()
                        val inset = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(
                            color = Color.White.copy(alpha = 0.16f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = scoreColor,
                            startAngle = -90f,
                            sweepAngle = (scoreFraction * 360f).coerceAtLeast(14f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = insights.healthScore.toString(),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White
                        )
                        Text(
                            text = insights.scoreLabel.uppercase(),
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = scoreColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightKpiCard(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CalCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = label, fontSize = 11.5.sp, color = CalInkMuted)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = CalInkTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = sub,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AntExpenseRadarCard(
    data: MonthlyInsights,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(24.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, cardShape, ambientColor = CalMidnightNavy.copy(alpha = 0.06f)),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, CalCardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFFFF7ED)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BugReport,
                        contentDescription = null,
                        tint = Color(0xFFEA580C),
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RADAR DE GASTOS HORMIGA",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = Color(0xFFEA580C)
                    )
                    Text(
                        text = "Compras ≤ ${CurrencyFormatter.format(data.antExpenseThreshold, data.baseCurrency)}",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CalInkTitle
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = CurrencyFormatter.format(data.antExpenseTotal, data.baseCurrency),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color(0xFFEA580C)
                    )
                    Text(
                        text = "${data.antExpenseCount} mov. · ${data.antExpenseSharePct.setScale(0, RoundingMode.HALF_UP)}%",
                        fontSize = 11.sp,
                        color = CalInkMuted
                    )
                }
            }

            if (data.topAntCategories.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFFEDF3FC))
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    data.topAntCategories.forEach { cat ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cat.categoryName,
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CalInkTitle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${cat.count} compras" + (cat.sampleMerchant?.let { " · Ej. $it" } ?: ""),
                                    fontSize = 11.sp,
                                    color = CalInkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = CurrencyFormatter.format(cat.totalAmount, data.baseCurrency),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = CalInkTitle
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Sin gastos hormiga relevantes detectados este mes.",
                    fontSize = 12.sp,
                    color = CalInkMuted
                )
            }
        }
    }
}

@Composable
private fun SmartHighlightCard(
    insight: SmartInsight,
    modifier: Modifier = Modifier
) {
    val (bg, border, tint, icon) = when (insight.tone) {
        "POSITIVE" -> Quadruple(Color(0xFFF0FDF7), Color(0xFFB7F0D4), CalEmerald, Icons.Rounded.CheckCircle)
        "WARNING" -> Quadruple(Color(0xFFFFF1F2), Color(0xFFFECDD3), CalRose, Icons.Rounded.WarningAmber)
        else -> Quadruple(Color(0xFFEEF5FF), Color(0xFFBFD7FF), CalCobalt, Icons.Rounded.AutoAwesome)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = insight.title,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CalInkTitle
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = insight.detail,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = CalInkMuted
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

private fun formatDeltaLabel(delta: BigDecimal): String {
    if (delta.compareTo(BigDecimal.ZERO) == 0) return "Igual al mes anterior"
    val rounded = delta.setScale(0, RoundingMode.HALF_UP)
    return if (delta > BigDecimal.ZERO) "+$rounded% vs mes ant." else "$rounded% vs mes ant."
}
