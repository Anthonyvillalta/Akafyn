package com.finanza.presentation.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finanza.core.designsystem.theme.FinanzaIceBlue
import com.finanza.core.designsystem.theme.FinanzaIncomeGreen
import com.finanza.core.designsystem.theme.FinanzaIncomeSoft
import com.finanza.core.designsystem.theme.FinanzaOrange
import com.finanza.core.designsystem.theme.FinanzaOrangeBright
import com.finanza.core.designsystem.theme.FinanzaRoyalBlue
import com.finanza.core.designsystem.theme.FinanzaRoyalBlueDark
import com.finanza.core.designsystem.theme.FinanzaRoyalBlueMid
import com.finanza.core.designsystem.theme.FinanzaTheme

/**
 * Elementos clave del Dashboard y la barra inferior resaltados en el tour interactivo con foco (Spotlight).
 */
enum class GuidedTourTarget {
    BALANCE_CARD,
    QUICK_ACTIONS,
    SAVINGS_BANNER,
    CENTER_FAB,
    BOTTOM_NAV
}

data class GuidedTourStep(
    val target: GuidedTourTarget,
    val badge: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val primaryActionLabel: String? = null
)

val finanzaDashboardTourSteps: List<GuidedTourStep> = listOf(
    GuidedTourStep(
        target = GuidedTourTarget.BALANCE_CARD,
        badge = "Primer paso obligatorio",
        title = "Crea tu primera cuenta",
        description = "Antes de registrar movimientos, toca tu tarjeta de Saldo disponible para agregar tu banco, efectivo o Yape/Plin con su saldo inicial.",
        icon = Icons.Rounded.AccountBalance,
        primaryActionLabel = "Crear mi cuenta ahora"
    ),
    GuidedTourStep(
        target = GuidedTourTarget.QUICK_ACTIONS,
        badge = "Accesos directos",
        title = "Tus operaciones diarias",
        description = "Desde aquí transfieres entre cuentas, pagas servicios o recibos al instante, abres Mis cuentas o anotas un movimiento.",
        icon = Icons.Rounded.Explore
    ),
    GuidedTourStep(
        target = GuidedTourTarget.SAVINGS_BANNER,
        badge = "Planificación",
        title = "Define metas de ahorro",
        description = "Crea objetivos (fondo de emergencia, viaje, estudios) y aporta dinero desde tus cuentas sin duplicar tus gastos mensuales.",
        icon = Icons.Rounded.Savings
    ),
    GuidedTourStep(
        target = GuidedTourTarget.CENTER_FAB,
        badge = "Registro en 1 toque",
        title = "Registra ingresos y gastos",
        description = "Toca el botón central azul (+) desde cualquier pantalla para anotar un ingreso o gasto rápido con categoría y foto de comprobante.",
        icon = Icons.Rounded.AddCircle
    ),
    GuidedTourStep(
        target = GuidedTourTarget.BOTTOM_NAV,
        badge = "Navegación completa",
        title = "Movimientos, Productos y Más",
        description = "En Movimientos revisas tu historial y filtros; en Productos gestionas Presupuestos, Estadísticas y reportes PDF/Excel; y en Más opciones accedes a categorías y puedes repetir esta guía cuando quieras.",
        icon = Icons.Rounded.Flag
    )
)

/**
 * Overlay profesional tipo Spotlight (Coach Marks) que oscurece el fondo y recorta con foco luminoso
 * animado el componente real que corresponde al paso actual.
 */
@Composable
fun GuidedTourSpotlightOverlay(
    steps: List<GuidedTourStep>,
    currentStepIndex: Int,
    targetBounds: Map<GuidedTourTarget, Rect>,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSkip: () -> Unit,
    onDirectAction: (GuidedTourTarget) -> Unit
) {
    if (steps.isEmpty() || currentStepIndex !in steps.indices) return

    val step = steps[currentStepIndex]
    val isFirst = currentStepIndex == 0
    val isLast = currentStepIndex == steps.lastIndex
    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val paddingPx = with(density) { 8.dp.toPx() }
    val cornerRadiusPx = with(density) {
        if (step.target == GuidedTourTarget.CENTER_FAB) 40.dp.toPx() else 22.dp.toPx()
    }

    val rawRect = targetBounds[step.target]
    val hasValidRect = rawRect != null && rawRect.width > 4f && rawRect.height > 4f
    val targetRect = if (hasValidRect) {
        Rect(
            left = (rawRect!!.left - paddingPx).coerceAtLeast(0f),
            top = (rawRect.top - paddingPx).coerceAtLeast(0f),
            right = rawRect.right + paddingPx,
            bottom = rawRect.bottom + paddingPx
        )
    } else {
        Rect.Zero
    }

    val animLeft by animateFloatAsState(
        targetValue = targetRect.left,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "spotLeft"
    )
    val animTop by animateFloatAsState(
        targetValue = targetRect.top,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "spotTop"
    )
    val animRight by animateFloatAsState(
        targetValue = targetRect.right,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "spotRight"
    )
    val animBottom by animateFloatAsState(
        targetValue = targetRect.bottom,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "spotBottom"
    )

    val pulseTransition = rememberInfiniteTransition(label = "spotPulse")
    val pulseGlow by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    // Si el elemento iluminado está en la mitad superior, la tarjeta va abajo; si está abajo (FAB/NavBar), va arriba
    val placeCardAtTop = hasValidRect && ((targetRect.top + targetRect.bottom) / 2f) > (screenHeightPx * 0.52f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { /* Bloquea toques accidentales fuera de la tarjeta guía */ }
            }
    ) {
        // Fondo oscuro con recorte luminoso (BlendMode.Clear) sobre el componente objetivo
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color(0xD4061332))

            if (hasValidRect && animRight > animLeft && animBottom > animTop) {
                val rectSize = Size(animRight - animLeft, animBottom - animTop)
                val topLeft = Offset(animLeft, animTop)
                val radius = CornerRadius(cornerRadiusPx, cornerRadiusPx)

                // Recorte transparente que deja visible el botón/tarjeta real
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = radius,
                    blendMode = BlendMode.Clear
                )

                // Halo exterior naranja pulsante
                drawRoundRect(
                    color = FinanzaOrangeBright.copy(alpha = 0.34f * pulseGlow),
                    topLeft = Offset(topLeft.x - 4.dp.toPx(), topLeft.y - 4.dp.toPx()),
                    size = Size(rectSize.width + 8.dp.toPx(), rectSize.height + 8.dp.toPx()),
                    cornerRadius = CornerRadius(cornerRadiusPx + 4.dp.toPx(), cornerRadiusPx + 4.dp.toPx()),
                    style = Stroke(width = 5.dp.toPx())
                )

                // Borde nítido naranja vibrante
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(FinanzaOrangeBright, FinanzaOrange)),
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = radius,
                    style = Stroke(width = 2.4.dp.toPx())
                )
            }
        }

        // Tarjeta flotante explicativa
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            contentAlignment = if (placeCardAtTop) Alignment.TopCenter else Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = if (placeCardAtTop) 64.dp else 0.dp,
                        bottom = if (placeCardAtTop) 0.dp else 20.dp
                    )
                    .shadow(
                        elevation = 18.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.45f)
                    ),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, FinanzaIceBlue)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    // Encabezado: indicador de paso + botón Omitir
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = FinanzaRoyalBlue
                        ) {
                            Text(
                                text = "Paso ${currentStepIndex + 1} de ${steps.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = step.badge,
                            style = MaterialTheme.typography.labelMedium,
                            color = FinanzaOrange,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onSkip) {
                            Text(
                                text = "Omitir",
                                color = FinanzaTheme.colors.textSecondary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    // Barra de progreso del tour
                    LinearProgressIndicator(
                        progress = { (currentStepIndex + 1).toFloat() / steps.size.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50)),
                        color = FinanzaOrange,
                        trackColor = FinanzaIceBlue
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                        label = "tourStepContent"
                    ) { activeStep ->
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FinanzaIceBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = activeStep.icon,
                                        contentDescription = null,
                                        tint = FinanzaRoyalBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = activeStep.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = FinanzaRoyalBlueDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = activeStep.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = FinanzaTheme.colors.textSecondary,
                                lineHeight = 20.sp
                            )

                            if (activeStep.primaryActionLabel != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onDirectAction(activeStep.target) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = FinanzaIceBlue,
                                    border = BorderStroke(1.dp, FinanzaRoyalBlue.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = activeStep.primaryActionLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = FinanzaRoyalBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = FinanzaRoyalBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Controles Anterior / Siguiente / Finalizar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isFirst) {
                            OutlinedButton(
                                onClick = onPrevious,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, FinanzaRoyalBlue.copy(alpha = 0.30f)),
                                modifier = Modifier.weight(0.42f)
                            ) {
                                Text("Anterior", color = FinanzaRoyalBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Button(
                            onClick = onNext,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FinanzaOrange,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(if (isFirst) 1f else 0.58f)
                        ) {
                            Text(
                                text = if (isLast) "¡Entendido, empezar!" else "Siguiente",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tarjeta interactiva en el Dashboard que detecta automáticamente el progreso real del usuario
 * y lo guía en orden: 1) Crear primera cuenta, 2) Registrar primer movimiento, 3) Crear meta de ahorro.
 */
@Composable
fun SetupChecklistCard(
    hasAccount: Boolean,
    hasTransaction: Boolean,
    hasSavingsGoal: Boolean,
    onCreateAccount: () -> Unit,
    onCreateTransaction: () -> Unit,
    onCreateSavingsGoal: () -> Unit,
    onReplayTour: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completedCount = listOf(hasAccount, hasTransaction, hasSavingsGoal).count { it }
    if (completedCount >= 3) return

    val colors = FinanzaTheme.colors

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = FinanzaRoyalBlueDark.copy(alpha = 0.10f),
                spotColor = FinanzaRoyalBlueDark.copy(alpha = 0.10f)
            ),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, FinanzaRoyalBlue.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.linearGradient(listOf(FinanzaRoyalBlueDark, FinanzaRoyalBlueMid))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Guía de primeros pasos",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$completedCount de 3 pasos completados",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onReplayTour),
                    shape = RoundedCornerShape(50),
                    color = FinanzaIceBlue
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleOutline,
                            contentDescription = null,
                            tint = FinanzaRoyalBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Ver tour",
                            style = MaterialTheme.typography.labelSmall,
                            color = FinanzaRoyalBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { completedCount / 3f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = FinanzaOrange,
                trackColor = FinanzaIceBlue
            )

            Spacer(modifier = Modifier.height(12.dp))

            val nextStepIndex = when {
                !hasAccount -> 1
                !hasTransaction -> 2
                else -> 3
            }

            ChecklistStepRow(
                stepNumber = 1,
                title = "Crea tu primera cuenta",
                subtitle = "Agrega tu banco, efectivo o Yape con saldo inicial",
                completed = hasAccount,
                isRecommendedNext = nextStepIndex == 1,
                onClick = onCreateAccount
            )
            Spacer(modifier = Modifier.height(8.dp))
            ChecklistStepRow(
                stepNumber = 2,
                title = "Registra tu primer movimiento",
                subtitle = "Anota un ingreso o gasto para ver tus gráficos",
                completed = hasTransaction,
                isRecommendedNext = nextStepIndex == 2,
                onClick = onCreateTransaction
            )
            Spacer(modifier = Modifier.height(8.dp))
            ChecklistStepRow(
                stepNumber = 3,
                title = "Crea tu primera meta de ahorro",
                subtitle = "Fija un objetivo y mide tu avance mes a mes",
                completed = hasSavingsGoal,
                isRecommendedNext = nextStepIndex == 3,
                onClick = onCreateSavingsGoal
            )

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "Ocultar guía",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ChecklistStepRow(
    stepNumber: Int,
    title: String,
    subtitle: String,
    completed: Boolean,
    isRecommendedNext: Boolean,
    onClick: () -> Unit
) {
    val colors = FinanzaTheme.colors
    val rowBg = when {
        completed -> FinanzaIncomeSoft.copy(alpha = 0.50f)
        isRecommendedNext -> FinanzaIceBlue
        else -> colors.background
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(rowBg)
            .clickable(enabled = !completed, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (completed) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Completado",
                tint = FinanzaIncomeGreen,
                modifier = Modifier.size(26.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (isRecommendedNext) FinanzaOrange else colors.borderSubtle),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stepNumber.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isRecommendedNext) Color.White else colors.textSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (completed) colors.textSecondary else colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (completed) "Completado" else subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (completed) FinanzaIncomeGreen else colors.textSecondary
            )
        }

        if (!completed) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Ir",
                tint = if (isRecommendedNext) FinanzaOrange else colors.textSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
