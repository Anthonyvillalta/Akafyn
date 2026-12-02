package com.finanza.core.designsystem.components.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

data class ChartLinePoint(
    val label: String,
    val value: Float
)

data class ChartBarGroup(
    val label: String,
    val income: Float,
    val expense: Float
)

data class ChartSlice(
    val label: String,
    val value: Float,
    val color: Color,
    val formattedValue: String,
    val subtitle: String? = null
)

fun sampleLineChartPoints(
    points: List<ChartLinePoint>,
    maxPoints: Int = 7
): List<ChartLinePoint> {
    if (points.size <= maxPoints || maxPoints < 2) return points
    val step = (points.size - 1).toFloat() / (maxPoints - 1).toFloat()
    return (0 until maxPoints).map { i ->
        points[(i * step).toInt().coerceIn(0, points.lastIndex)]
    }
}

private fun nearestChartPointIndex(
    touchX: Float,
    totalWidth: Float,
    padH: Float,
    pointCount: Int
): Int {
    if (pointCount <= 1) return 0
    val usableW = (totalWidth - padH * 2f).coerceAtLeast(1f)
    val fraction = ((touchX - padH) / usableW).coerceIn(0f, 1f)
    return (fraction * (pointCount - 1)).roundToInt().coerceIn(0, pointCount - 1)
}

/**
 * Gráfico de área/línea interactivo de última generación (estilo neo-banco 2026):
 * escenario de cristal suave, curva bezier con doble halo luminoso Azul Medianoche -> Cobalto -> Cielo,
 * animación suave de revelado, tooltip flotante Midnight Glass con seguimiento táctil y háptico,
 * atenuación de segmento futuro al explorar fechas anteriores y eje X minimalista.
 */
@Composable
fun FinanzaLineChart(
    points: List<ChartLinePoint>,
    modifier: Modifier = Modifier,
    lineColor: Color = Color(0xFF0047BA),
    lineGradientColors: List<Color> = listOf(
        Color(0xFF02113B),
        Color(0xFF0047BA),
        Color(0xFF2563EB),
        Color(0xFF38BDF8)
    ),
    selectedIndex: Int? = null,
    onSelectIndex: ((Int) -> Unit)? = null,
    showGridLines: Boolean = false,
    showBaselineReference: Boolean = true,
    maxPlottedPoints: Int = 45,
    tooltipTextProvider: ((ChartLinePoint) -> String)? = null
) {
    val colors = FinanzaTheme.colors
    if (points.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "Sin datos de evolución en este período",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
        return
    }

    val plotted = remember(points, maxPlottedPoints) {
        sampleLineChartPoints(points, maxPoints = maxPlottedPoints)
    }
    val activeIdx = (selectedIndex ?: plotted.lastIndex).coerceIn(0, plotted.lastIndex)
    val activePoint = plotted[activeIdx]
    val axisIndices = remember(plotted.size) {
        if (plotted.size <= 6) {
            (0..plotted.lastIndex).toList()
        } else {
            (0 until 5).map { i ->
                ((i * plotted.lastIndex) / 4f).roundToInt().coerceIn(0, plotted.lastIndex)
            }.distinct()
        }
    }

    val revealProgress = remember(plotted) { Animatable(0f) }
    LaunchedEffect(plotted) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
        )
    }

    val haptic = LocalHapticFeedback.current
    val latestOnSelect by rememberUpdatedState(onSelectIndex)
    val lastHapticIdx = remember(plotted) { mutableStateOf(activeIdx) }

    val textMeasurer = rememberTextMeasurer()
    val tooltipText = tooltipTextProvider?.invoke(activePoint) ?: activePoint.label
    val tooltipTextStyle = remember {
        TextStyle(
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            fontFeatureSettings = "tnum",
            letterSpacing = (-0.1).sp
        )
    }
    val tooltipLayout = remember(tooltipText, textMeasurer, tooltipTextStyle) {
        textMeasurer.measure(text = tooltipText, style = tooltipTextStyle)
    }

    val activeAccent = lineGradientColors.lastOrNull() ?: lineColor
    val effectiveGradient = remember(lineGradientColors, lineColor, activeAccent) {
        if (lineGradientColors.size >= 2) lineGradientColors else listOf(lineColor, activeAccent)
    }

    Column(modifier = modifier) {
        // Escenario translúcido estilo lente de cristal azul hielo
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color(0xFFE7EFFC))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFF6FAFF), Color(0xFFFCFDFF))
                        )
                    )
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .then(
                            if (onSelectIndex != null && plotted.size > 1) {
                                Modifier
                                    .pointerInput(plotted) {
                                        detectTapGestures { offset ->
                                            val nearest = nearestChartPointIndex(
                                                touchX = offset.x,
                                                totalWidth = size.width.toFloat(),
                                                padH = 18.dp.toPx(),
                                                pointCount = plotted.size
                                            )
                                            if (nearest != lastHapticIdx.value) {
                                                lastHapticIdx.value = nearest
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            latestOnSelect?.invoke(nearest)
                                        }
                                    }
                                    .pointerInput(plotted) {
                                        detectHorizontalDragGestures { change, _ ->
                                            change.consume()
                                            val nearest = nearestChartPointIndex(
                                                touchX = change.position.x,
                                                totalWidth = size.width.toFloat(),
                                                padH = 18.dp.toPx(),
                                                pointCount = plotted.size
                                            )
                                            if (nearest != lastHapticIdx.value) {
                                                lastHapticIdx.value = nearest
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            latestOnSelect?.invoke(nearest)
                                        }
                                    }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    val padH = 18.dp.toPx()
                    val pillPadH = 11.dp.toPx()
                    val pillPadV = 5.dp.toPx()
                    val pillW = tooltipLayout.size.width + pillPadH * 2f
                    val pillH = tooltipLayout.size.height + pillPadV * 2f
                    val pillTop = 8.dp.toPx()
                    val pillBottom = pillTop + pillH

                    val topPad = pillBottom + 18.dp.toPx()
                    val bottomPad = 14.dp.toPx()
                    val chartW = (size.width - padH * 2f).coerceAtLeast(1f)
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                    val baseY = size.height - bottomPad

                    val minVal = plotted.minOf { it.value }
                    val maxVal = plotted.maxOf { it.value }
                    val isFlat = (maxVal - minVal) <= 0.001f
                    val range = (maxVal - minVal).takeIf { !isFlat } ?: 1f

                    if (showGridLines) {
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 8f), 0f)
                        listOf(0f, 0.5f, 1f).forEach { level ->
                            val y = topPad + chartH * level
                            drawLine(
                                color = Color(0xFFE5EEFB),
                                start = Offset(padH, y),
                                end = Offset(size.width - padH, y),
                                strokeWidth = 0.9.dp.toPx(),
                                pathEffect = if (level == 1f) null else dashEffect
                            )
                        }
                    }

                    val stepX = if (plotted.size > 1) chartW / (plotted.size - 1) else chartW
                    val coords = plotted.mapIndexed { idx, pt ->
                        val x = if (plotted.size == 1) padH + chartW / 2f else padH + idx * stepX
                        val ratio = if (isFlat) 0.50f else (pt.value - minVal) / range
                        val y = baseY - (ratio * (chartH * 0.78f)) - (chartH * 0.11f)
                        Offset(x, y)
                    }

                    val activeCoord = coords[activeIdx]

                    // Referencia sutil del saldo inicial del período (estilo Apple Stocks / Robinhood)
                    if (showBaselineReference && coords.isNotEmpty()) {
                        val startY = coords.first().y
                        drawLine(
                            color = Color(0xFF94A3B8).copy(alpha = 0.30f),
                            start = Offset(padH, startY),
                            end = Offset(size.width - padH, startY),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 7f), 0f)
                        )
                    }

                    // Haz vertical luminoso conectando el tooltip flotante con el nodo activo
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF38BDF8).copy(alpha = 0.50f),
                                Color(0xFF1F74E6).copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            startY = pillBottom + 5.dp.toPx(),
                            endY = baseY
                        ),
                        start = Offset(activeCoord.x, pillBottom + 5.dp.toPx()),
                        end = Offset(activeCoord.x, baseY),
                        strokeWidth = 1.8.dp.toPx()
                    )

                    if (coords.size > 1) {
                        val strokePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                val prev = coords[i - 1]
                                val curr = coords[i]
                                val midX = (prev.x + curr.x) / 2f
                                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                            }
                        }
                        val fillPath = Path().apply {
                            addPath(strokePath)
                            lineTo(coords.last().x, baseY)
                            lineTo(coords.first().x, baseY)
                            close()
                        }

                        val revealRight = padH + chartW * revealProgress.value + 16.dp.toPx()
                        val isScrubbingPast = activeIdx < plotted.lastIndex

                        clipRect(right = revealRight) {
                            if (isScrubbingPast) {
                                // Segmento posterior atenuado (estilo Revolut al inspeccionar fechas previas)
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF1F74E6).copy(alpha = 0.06f),
                                            Color.Transparent
                                        ),
                                        startY = topPad,
                                        endY = baseY
                                    )
                                )
                                drawPath(
                                    path = strokePath,
                                    color = Color(0xFF0047BA).copy(alpha = 0.24f),
                                    style = Stroke(
                                        width = 2.6.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }

                            val activeRight = if (isScrubbingPast) activeCoord.x else size.width
                            clipRect(right = activeRight) {
                                // Baño vertical translúcido azul luminoso
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF2563EB).copy(alpha = 0.22f),
                                            Color(0xFF38BDF8).copy(alpha = 0.06f),
                                            Color.Transparent
                                        ),
                                        startY = topPad,
                                        endY = baseY
                                    )
                                )
                                // Halo neón difuso bajo la curva
                                drawPath(
                                    path = strokePath,
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF0047BA).copy(alpha = 0.14f),
                                            Color(0xFF38BDF8).copy(alpha = 0.22f)
                                        )
                                    ),
                                    style = Stroke(
                                        width = 8.5.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                                // Curva principal nítida con gradiente Medianoche -> Cobalto -> Cielo
                                drawPath(
                                    path = strokePath,
                                    brush = Brush.horizontalGradient(colors = effectiveGradient),
                                    style = Stroke(
                                        width = 3.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }

                    // Orbe luminoso de triple anillo en el nodo activo
                    drawCircle(
                        color = Color(0xFF38BDF8).copy(alpha = 0.24f),
                        radius = 13.dp.toPx(),
                        center = activeCoord
                    )
                    drawCircle(
                        color = Color(0xFF0047BA),
                        radius = 6.2.dp.toPx(),
                        center = activeCoord
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 3.dp.toPx(),
                        center = activeCoord
                    )

                    // Cápsula flotante Midnight Glass sobre el punto activo
                    val edgeMargin = 4.dp.toPx()
                    val pillLeft = (activeCoord.x - pillW / 2f)
                        .coerceIn(edgeMargin, (size.width - pillW - edgeMargin).coerceAtLeast(edgeMargin))
                    val pillCorner = pillH / 2f

                    // Sombra suave bajo la cápsula flotante
                    drawRoundRect(
                        color = Color(0xFF02113B).copy(alpha = 0.16f),
                        topLeft = Offset(pillLeft, pillTop + 3.dp.toPx()),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(pillCorner, pillCorner)
                    )

                    val pillBrush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF02113B), Color(0xFF03236B), Color(0xFF0047BA)),
                        startX = pillLeft,
                        endX = pillLeft + pillW
                    )
                    drawRoundRect(
                        brush = pillBrush,
                        topLeft = Offset(pillLeft, pillTop),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(pillCorner, pillCorner)
                    )

                    // Puntero triangular alineado con el haz vertical
                    val tipX = if (pillW >= 24.dp.toPx()) {
                        activeCoord.x.coerceIn(pillLeft + 12.dp.toPx(), pillLeft + pillW - 12.dp.toPx())
                    } else {
                        pillLeft + pillW / 2f
                    }
                    val tipHalfW = 4.5.dp.toPx()
                    val tipH = 4.5.dp.toPx()
                    val pointerPath = Path().apply {
                        moveTo(tipX - tipHalfW, pillBottom - 0.5.dp.toPx())
                        lineTo(tipX + tipHalfW, pillBottom - 0.5.dp.toPx())
                        lineTo(tipX, pillBottom + tipH)
                        close()
                    }
                    drawPath(path = pointerPath, color = Color(0xFF03236B))

                    drawText(
                        textLayoutResult = tooltipLayout,
                        topLeft = Offset(pillLeft + pillPadH, pillTop + pillPadV)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Eje X minimalista con cápsula Azul Medianoche para la fecha seleccionada
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            axisIndices.forEach { idx ->
                val pt = plotted[idx]
                val isSelected = idx == activeIdx
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) Color(0xFF061B4E) else Color.Transparent,
                    modifier = if (onSelectIndex != null) {
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectIndex(idx)
                            }
                    } else {
                        Modifier
                    }
                ) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 10.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isSelected) Color.White else colors.textSecondary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        modifier = Modifier.padding(
                            horizontal = if (isSelected) 9.dp else 4.dp,
                            vertical = 3.dp
                        )
                    )
                }
            }
        }
    }
}

/**
 * Gráfico de barras agrupadas interactivo estilo neo-banco 2026 para comparación Ingresos vs Gastos:
 * escenario translúcido azul hielo, animación de crecimiento suave, barras degradadas redondeadas,
 * selección táctil o arrastre con feedback háptico y resaltado de la columna enfocada.
 */
@Composable
fun FinanzaBarChart(
    groups: List<ChartBarGroup>,
    modifier: Modifier = Modifier,
    selectedIndex: Int? = null,
    onSelectIndex: ((Int) -> Unit)? = null
) {
    val colors = FinanzaTheme.colors
    if (groups.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(160.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Sin datos comparativos en este período",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
        return
    }

    val visible = remember(groups) {
        if (groups.size > 12) groups.takeLast(12) else groups
    }
    val defaultFocused = remember(visible) {
        visible.indexOfLast { it.income > 0.001f || it.expense > 0.001f }
            .takeIf { it >= 0 }
            ?: visible.lastIndex
    }
    var internalSelected by remember(visible) { mutableStateOf(defaultFocused) }
    val activeIdx = (selectedIndex ?: internalSelected).coerceIn(0, visible.lastIndex)
    val updateSelection: (Int) -> Unit = { idx ->
        internalSelected = idx
        onSelectIndex?.invoke(idx)
    }
    val latestUpdate by rememberUpdatedState(updateSelection)
    val haptic = LocalHapticFeedback.current
    val lastHapticIdx = remember(visible) { mutableStateOf(activeIdx) }

    val maxVal = remember(visible) {
        visible.maxOf { maxOf(it.income, it.expense) }.takeIf { it > 0.001f } ?: 1f
    }

    val growAnim = remember(visible) { Animatable(0f) }
    LaunchedEffect(visible) {
        growAnim.snapTo(0f)
        growAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 640, easing = FastOutSlowInEasing)
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color(0xFFE7EFFC))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFF6FAFF), Color(0xFFFCFDFF))
                        )
                    )
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .padding(horizontal = 10.dp, vertical = 14.dp)
                        .pointerInput(visible) {
                            detectTapGestures { offset ->
                                val slotW = (size.width.toFloat() / visible.size).coerceAtLeast(1f)
                                val idx = (offset.x / slotW).toInt().coerceIn(0, visible.lastIndex)
                                if (idx != lastHapticIdx.value) {
                                    lastHapticIdx.value = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                latestUpdate(idx)
                            }
                        }
                        .pointerInput(visible) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val slotW = (size.width.toFloat() / visible.size).coerceAtLeast(1f)
                                val idx = (change.position.x / slotW).toInt().coerceIn(0, visible.lastIndex)
                                if (idx != lastHapticIdx.value) {
                                    lastHapticIdx.value = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                latestUpdate(idx)
                            }
                        }
                ) {
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 7f), 0f)
                    listOf(0f, 0.5f, 1f).forEach { level ->
                        val y = size.height * level
                        drawLine(
                            color = Color(0xFFE5EEFB),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 0.9.dp.toPx(),
                            pathEffect = if (level == 1f) null else dashEffect
                        )
                    }

                    val slotWidth = size.width / visible.size
                    val barWidth = (slotWidth * 0.30f).coerceIn(5.dp.toPx(), 15.dp.toPx())
                    val gap = (barWidth * 0.28f).coerceAtLeast(2.dp.toPx())
                    val pairWidth = barWidth * 2f + gap
                    val anim = growAnim.value

                    visible.forEachIndexed { idx, group ->
                        val centerX = idx * slotWidth + slotWidth / 2f
                        val isSelected = idx == activeIdx

                        if (isSelected) {
                            val highlightW = (pairWidth + 10.dp.toPx()).coerceAtMost(slotWidth * 0.94f)
                            drawRoundRect(
                                color = Color(0xFF1F74E6).copy(alpha = 0.09f),
                                topLeft = Offset(centerX - highlightW / 2f, 0f),
                                size = Size(highlightW, size.height),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                        }

                        val barAlpha = if (isSelected) 1f else 0.44f
                        val incHeight = ((group.income / maxVal) * (size.height - 6.dp.toPx()) * anim)
                            .coerceAtLeast(if (group.income > 0.001f) 3.dp.toPx() * anim else 0f)
                        val expHeight = ((group.expense / maxVal) * (size.height - 6.dp.toPx()) * anim)
                            .coerceAtLeast(if (group.expense > 0.001f) 3.dp.toPx() * anim else 0f)
                        val barCorner = CornerRadius(barWidth / 2f, barWidth / 2f)

                        if (incHeight > 0.5f) {
                            val incTop = size.height - incHeight
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF34D399).copy(alpha = barAlpha),
                                        Color(0xFF059669).copy(alpha = barAlpha)
                                    ),
                                    startY = incTop,
                                    endY = size.height
                                ),
                                topLeft = Offset(centerX - barWidth - gap / 2f, incTop),
                                size = Size(barWidth, incHeight),
                                cornerRadius = barCorner
                            )
                        }

                        if (expHeight > 0.5f) {
                            val expTop = size.height - expHeight
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFFFB7185).copy(alpha = barAlpha),
                                        Color(0xFFE11D48).copy(alpha = barAlpha)
                                    ),
                                    startY = expTop,
                                    endY = size.height
                                ),
                                topLeft = Offset(centerX + gap / 2f, expTop),
                                size = Size(barWidth, expHeight),
                                cornerRadius = barCorner
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Eje X interactivo con cápsula Midnight Navy en el mes/año seleccionado
        val showAllLabels = visible.size <= 7
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            visible.forEachIndexed { idx, g ->
                val isSelected = idx == activeIdx
                val showLabel = showAllLabels || idx == 0 || idx == visible.lastIndex || idx == activeIdx || idx % 2 == 0
                if (showLabel) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) Color(0xFF061B4E) else Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                updateSelection(idx)
                            }
                    ) {
                        Text(
                            text = g.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 10.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isSelected) Color.White else colors.textSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.padding(
                                horizontal = if (isSelected) 8.dp else 3.dp,
                                vertical = 2.5.dp
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Gráfico circular (Donut) interactivo estilo neo-banco 2026:
 * escenario translúcido azul hielo, anillo animado con selección táctil directa en el aro
 * (y feedback háptico), núcleo flotante con total o categoría enfocada, y filas Bento a ancho
 * completo con barras proporcionales sin truncamientos.
 */
@Composable
fun FinanzaDonutChart(
    slices: List<ChartSlice>,
    centerTitle: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier,
    selectedIndex: Int? = null,
    onSelectIndex: ((Int?) -> Unit)? = null
) {
    val colors = FinanzaTheme.colors
    val visibleSlices = remember(slices) { slices.take(5) }
    val total = remember(slices) { slices.sumOf { it.value.toDouble() }.toFloat() }
    var internalSelected by remember(slices) { mutableStateOf<Int?>(null) }
    val activeIdx = if (onSelectIndex != null) selectedIndex else internalSelected
    val updateSelection: (Int?) -> Unit = { next ->
        if (onSelectIndex != null) onSelectIndex(next) else internalSelected = next
    }
    val latestUpdate by rememberUpdatedState(updateSelection)
    val latestActive by rememberUpdatedState(activeIdx)
    val haptic = LocalHapticFeedback.current

    if (visibleSlices.isEmpty() || total <= 0f) {
        Box(modifier = modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "Sin distribución para mostrar",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
        return
    }

    val sweepProgress = remember(visibleSlices) { Animatable(0f) }
    LaunchedEffect(visibleSlices) {
        sweepProgress.snapTo(0f)
        sweepProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
        )
    }

    val selectedSlice = activeIdx?.let { visibleSlices.getOrNull(it) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Escenario translúcido azul hielo con anillo Donut interactivo centrado
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color(0xFFE7EFFC))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFFF6FAFF), Color(0xFFFCFDFF)))
                    )
                    .padding(vertical = 16.dp, horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(168.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(160.dp)
                            .pointerInput(visibleSlices, total) {
                                detectTapGestures { offset ->
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val dx = offset.x - cx
                                    val dy = offset.y - cy
                                    val dist = hypot(dx, dy)
                                    val outerR = size.width / 2f
                                    val innerR = outerR * 0.48f
                                    if (dist in innerR..outerR && total > 0f) {
                                        var deg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat() + 90f
                                        if (deg < 0f) deg += 360f
                                        var acc = 0f
                                        var hit: Int? = null
                                        visibleSlices.forEachIndexed { idx, slice ->
                                            val sw = (slice.value / total) * 360f
                                            if (deg >= acc && deg < acc + sw) {
                                                hit = idx
                                            }
                                            acc += sw
                                        }
                                        val next = if (hit == latestActive) null else hit
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestUpdate(next)
                                    } else if (latestActive != null) {
                                        latestUpdate(null)
                                    }
                                }
                            }
                    ) {
                        val baseStroke = 17.dp.toPx()
                        val activeStroke = 21.dp.toPx()
                        val haloStroke = 28.dp.toPx()
                        val inset = haloStroke / 2f
                        val arcSize = Size(size.width - haloStroke, size.height - haloStroke)
                        val arcTopLeft = Offset(inset, inset)

                        // Pista circular sutil
                        drawArc(
                            color = Color(0xFFE7EFFC),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = baseStroke, cap = StrokeCap.Round)
                        )

                        val singleSlice = visibleSlices.size == 1
                        val animFactor = sweepProgress.value
                        var startAngle = -90f
                        visibleSlices.forEachIndexed { idx, slice ->
                            val rawSweep = (slice.value / total) * 360f
                            val gap = if (singleSlice) 0f else 3.2f
                            val targetSweep = (rawSweep - gap).coerceAtLeast(2f)
                            val sweep = targetSweep * animFactor
                            val isSelected = activeIdx == idx
                            val dimOthers = activeIdx != null && !isSelected

                            if (sweep > 0.5f) {
                                if (isSelected || singleSlice) {
                                    drawArc(
                                        color = slice.color.copy(alpha = if (isSelected) 0.24f else 0.14f),
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = arcTopLeft,
                                        size = arcSize,
                                        style = Stroke(width = haloStroke, cap = StrokeCap.Butt)
                                    )
                                }

                                drawArc(
                                    color = if (dimOthers) slice.color.copy(alpha = 0.26f) else slice.color,
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = Stroke(
                                        width = if (isSelected) activeStroke else baseStroke,
                                        cap = StrokeCap.Butt
                                    )
                                )
                            }
                            startAngle += rawSweep
                        }
                    }

                    // Núcleo blanco limpio flotante en el centro del aro
                    Surface(
                        modifier = Modifier
                            .size(102.dp)
                            .shadow(
                                elevation = 5.dp,
                                shape = CircleShape,
                                ambientColor = Color(0xFF03236B).copy(alpha = 0.08f),
                                spotColor = Color(0xFF03236B).copy(alpha = 0.10f)
                            ),
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFEAF1FC))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = selectedSlice?.label ?: centerTitle,
                                fontSize = 10.sp,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = selectedSlice?.formattedValue ?: centerSubtitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color(0xFF061B4E),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (selectedSlice != null) {
                                val selectedPct = ((selectedSlice.value / total) * 100f).roundToInt().coerceIn(0, 100)
                                Spacer(modifier = Modifier.height(3.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = selectedSlice.color.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "$selectedPct%",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = selectedSlice.color,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                    )
                                }
                            } else if (visibleSlices.size > 1) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${visibleSlices.size} rubros",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF1F74E6)
                                )
                            }
                        }
                    }
                }

                if (visibleSlices.size > 1) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (selectedSlice != null) "Toca de nuevo para ver el total" else "Toca un rubro o segmento para enfocar",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // 2. Filas Bento a ancho completo con barras proporcionales y porcentaje en píldora
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            visibleSlices.forEachIndexed { idx, slice ->
                val share = (slice.value / total).coerceIn(0f, 1f)
                val pct = (share * 100f).roundToInt().coerceIn(0, 100)
                val isSelected = activeIdx == idx
                val rowShape = RoundedCornerShape(16.dp)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isSelected) {
                                Modifier.shadow(
                                    elevation = 5.dp,
                                    shape = rowShape,
                                    ambientColor = slice.color.copy(alpha = 0.18f),
                                    spotColor = slice.color.copy(alpha = 0.22f)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clip(rowShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            updateSelection(if (isSelected) null else idx)
                        },
                    shape = rowShape,
                    color = if (isSelected) Color.White else Color(0xFFF6F9FF),
                    border = BorderStroke(
                        width = if (isSelected) 1.4.dp else 1.dp,
                        color = if (isSelected) slice.color else Color(0xFFE7EFFC)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(3.5.dp))
                                    .background(slice.color)
                            )
                            Spacer(modifier = Modifier.width(9.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = slice.label,
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 13.sp,
                                    color = Color(0xFF061B4E),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!slice.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = slice.subtitle,
                                        fontSize = 10.5.sp,
                                        color = colors.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = slice.formattedValue,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.2).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color(0xFF061B4E),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = slice.color.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = slice.color,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(7.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFE5EEFB))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = (share * sweepProgress.value).coerceAtLeast(0.04f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(slice.color)
                            )
                        }
                    }
                }
            }
        }
    }
}
