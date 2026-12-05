package com.finanza.presentation.insights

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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.common.DateTimeUtils
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.CalendarProjectionEvent
import com.finanza.domain.model.DailyProjectedBalance
import com.finanza.domain.model.FinancialCalendarProjection
import com.finanza.domain.repository.InsightsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

data class FinancialCalendarUiState(
    val selectedDays: Int = 30,
    val contentState: UiState<FinancialCalendarProjection> = UiState.Loading
)

@HiltViewModel
class FinancialCalendarViewModel @Inject constructor(
    private val insightsRepository: InsightsRepository,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(FinancialCalendarUiState())
    val uiState: StateFlow<FinancialCalendarUiState> = _uiState.asStateFlow()

    init {
        load(30)
        viewModelScope.launch {
            eventsBus.events.collect { load(_uiState.value.selectedDays) }
        }
    }

    fun selectHorizon(days: Int) {
        if (_uiState.value.selectedDays == days && _uiState.value.contentState is UiState.Success) return
        _uiState.update { it.copy(selectedDays = days) }
        load(days)
    }

    fun load(days: Int = _uiState.value.selectedDays) {
        viewModelScope.launch {
            if (_uiState.value.contentState !is UiState.Success) {
                _uiState.update { it.copy(contentState = UiState.Loading) }
            }
            when (val res = insightsRepository.getCalendarProjection(days)) {
                is AppResult.Success -> _uiState.update { it.copy(contentState = UiState.Success(res.data)) }
                is AppResult.Error -> _uiState.update { it.copy(contentState = UiState.Error(res.message)) }
            }
        }
    }
}

internal val CalMidnightDeep = Color(0xFF02113B)
internal val CalMidnightNavy = Color(0xFF03236B)
internal val CalCobalt = Color(0xFF0047BA)
internal val CalAzure = Color(0xFF1F74E6)
internal val CalSkyGlow = Color(0xFF4CA2FF)
internal val CalInkTitle = Color(0xFF061B4E)
internal val CalInkMuted = Color(0xFF52668A)
internal val CalCardBorder = Color(0xFFE2ECFA)
internal val CalEmerald = Color(0xFF059669)
internal val CalRose = Color(0xFFE11D48)

@Composable
fun FinancialCalendarScreen(
    onBack: () -> Unit,
    viewModel: FinancialCalendarViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors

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
                CalendarTopHero(projection = null, onBack = onBack)
                FinanzaLoadingState("Proyectando tus próximos ${state.selectedDays} días...")
            }
            is UiState.Error -> {
                CalendarTopHero(projection = null, onBack = onBack)
                FinanzaErrorState(content.message, onRetry = { viewModel.load() })
            }
            is UiState.Empty -> Unit
            is UiState.Success -> {
                val projection = content.data
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        CalendarTopHero(projection = projection, onBack = onBack)
                    }

                    // Selector de horizonte 15 / 30 / 60 días
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(15 to "15 días", 30 to "30 días", 60 to "60 días").forEach { (days, label) ->
                                val selected = state.selectedDays == days
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { viewModel.selectHorizon(days) },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) CalMidnightNavy else Color.White,
                                    border = BorderStroke(1.dp, if (selected) CalMidnightNavy else CalCardBorder)
                                ) {
                                    Text(
                                        text = label,
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else CalInkTitle,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (projection.willDropBelowZero) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFFFFF1F2),
                                border = BorderStroke(1.dp, Color(0xFFFECDD3))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = CalRose,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Alerta de liquidez proyectada",
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = CalRose
                                        )
                                        Text(
                                            text = "Tu saldo podría caer a ${CurrencyFormatter.format(projection.lowestProjectedBalance, projection.baseCurrency)} el ${DateTimeUtils.formatLocalDate(projection.lowestProjectedDate)}.",
                                            fontSize = 12.sp,
                                            color = Color(0xFF9F1239),
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Gráfica de proyección de saldo
                    if (projection.dailyProjection.size >= 2) {
                        item {
                            BalanceProjectionChartCard(
                                points = projection.dailyProjection,
                                currency = projection.baseCurrency,
                                lowestBalance = projection.lowestProjectedBalance,
                                lowestDate = projection.lowestProjectedDate,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                    }

                    // Encabezado de agenda de eventos
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Vencimientos e ingresos (${projection.events.size})",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CalInkTitle
                            )
                            Text(
                                text = "Próximos ${projection.horizonDays}d",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CalInkMuted
                            )
                        }
                    }

                    if (projection.events.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                                shape = RoundedCornerShape(22.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, CalCardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = CalCobalt,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Sin compromisos en este rango",
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CalInkTitle
                                    )
                                    Text(
                                        text = "Tus pagos recurrentes, cuotas de préstamos, tarjetas y deudas personales aparecerán aquí.",
                                        fontSize = 12.sp,
                                        color = CalInkMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(projection.events, key = { "${it.source}_${it.sourceId}_${it.date}_${it.amount}" }) { ev ->
                            CalendarEventRowCard(
                                event = ev,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarTopHero(
    projection: FinancialCalendarProjection?,
    onBack: () -> Unit
) {
    val heroShape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(14.dp, heroShape, ambientColor = CalMidnightDeep.copy(alpha = 0.25f))
            .clip(heroShape)
            .background(
                Brush.verticalGradient(
                    listOf(CalMidnightDeep, CalMidnightNavy, CalCobalt, CalAzure)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CalSkyGlow.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.92f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.5f, size.height * 0.92f)
            )
        }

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
                    text = "Calendario y Proyección",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.size(40.dp))
            }

            if (projection != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Saldo libre para gastar (Safe-to-Spend)",
                    fontSize = 12.5.sp,
                    color = Color.White.copy(alpha = 0.78f),
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = CurrencyFormatter.format(projection.safeToSpend, projection.baseCurrency),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color(0xFF6EE7B7)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                ) {
                    val dailyTxt = CurrencyFormatter.format(projection.dailySafeToSpend, projection.baseCurrency)
                    val windowTxt = if (projection.nextIncomeDate != null) {
                        "≈ $dailyTxt/día hasta el ${DateTimeUtils.formatLocalDate(projection.nextIncomeDate)}"
                    } else {
                        "≈ $dailyTxt/día en los próximos ${projection.daysUntilNextIncome} días"
                    }
                    Text(
                        text = windowTxt,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroMiniPill(
                        label = "Ingresos previstos",
                        value = CurrencyFormatter.format(projection.upcomingIncomeTotal, projection.baseCurrency),
                        valueColor = Color(0xFF6EE7B7),
                        modifier = Modifier.weight(1f)
                    )
                    HeroMiniPill(
                        label = "Pagos previstos",
                        value = CurrencyFormatter.format(projection.upcomingExpenseTotal, projection.baseCurrency),
                        valueColor = Color(0xFFFDA4AF),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMiniPill(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(text = label, fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.78f))
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BalanceProjectionChartCard(
    points: List<DailyProjectedBalance>,
    currency: String,
    lowestBalance: BigDecimal,
    lowestDate: String,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(24.dp)
    val values = remember(points) { points.map { it.projectedBalance.toFloat() } }
    val minVal = remember(values) { (values.minOrNull() ?: 0f).coerceAtMost(0f) }
    val maxVal = remember(values) { (values.maxOrNull() ?: 100f).coerceAtLeast(minVal + 1f) }
    val range = (maxVal - minVal).coerceAtLeast(1f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, cardShape, ambientColor = CalMidnightNavy.copy(alpha = 0.07f)),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, CalCardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PROYECCIÓN DE SALDO",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = CalAzure
                    )
                    Text(
                        text = "Evolución futura estimada",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CalInkTitle
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "Punto mínimo", fontSize = 10.5.sp, color = CalInkMuted)
                    Text(
                        text = CurrencyFormatter.format(lowestBalance, currency),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (lowestBalance < BigDecimal.ZERO) CalRose else CalCobalt
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                val w = size.width
                val h = size.height
                val topPad = 10.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)

                // Línea de referencia S/ 0
                val zeroY = topPad + usableH * (1f - ((0f - minVal) / range))
                drawLine(
                    color = Color(0xFFCBD5E1),
                    start = Offset(0f, zeroY),
                    end = Offset(w, zeroY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                )

                val linePath = Path()
                val fillPath = Path()
                val stepX = if (values.size > 1) w / (values.size - 1) else w

                values.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = topPad + usableH * (1f - ((v - minVal) / range))
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == values.lastIndex) {
                        fillPath.lineTo(x, h)
                        fillPath.close()
                    }
                }

                val strokeColor = if (lowestBalance < BigDecimal.ZERO) CalRose else CalCobalt
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(strokeColor.copy(alpha = 0.22f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = strokeColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = points.first().label, fontSize = 11.sp, color = CalInkMuted)
                Text(
                    text = "Mínimo: ${DateTimeUtils.formatLocalDate(lowestDate)}",
                    fontSize = 11.sp,
                    color = CalInkMuted,
                    fontWeight = FontWeight.Medium
                )
                Text(text = points.last().label, fontSize = 11.sp, color = CalInkMuted)
            }
        }
    }
}

@Composable
private fun CalendarEventRowCard(
    event: CalendarProjectionEvent,
    modifier: Modifier = Modifier
) {
    val isIncome = event.direction == "INCOME"
    val (sourceLabel, icon, tint) = when (event.source) {
        "LOAN" -> Triple("Préstamo", Icons.Rounded.AccountBalance, Color(0xFF7C3AED))
        "CREDIT_CARD" -> Triple("Tarjeta", Icons.Rounded.CreditCard, Color(0xFFE11D48))
        "PERSONAL_DEBT" -> Triple("Personal", Icons.Rounded.People, Color(0xFF0EA5E9))
        else -> Triple("Recurrente", Icons.Rounded.Autorenew, if (isIncome) CalEmerald else CalCobalt)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CalCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = event.title,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = CalInkTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tint.copy(alpha = 0.11f)
                    ) {
                        Text(
                            text = sourceLabel,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = tint,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${DateTimeUtils.formatLocalDate(event.date)} · ${event.subtitle}",
                    fontSize = 11.5.sp,
                    color = CalInkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = (if (isIncome) "+" else "-") + CurrencyFormatter.format(event.amount, event.currency),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isIncome) CalEmerald else CalInkTitle,
                maxLines = 1
            )
        }
    }
}
