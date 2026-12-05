package com.finanza.presentation.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily

// Paleta ejecutiva Midnight Glass + Pure-White Bento 2026
private val MidnightDeep = Color(0xFF02113B)
private val MidnightNavy = Color(0xFF03236B)
private val CobaltPrimary = Color(0xFF0047BA)
private val AzureAccent = Color(0xFF1F74E6)
private val SkyGlow = Color(0xFF4CA2FF)
private val SkySoftLabel = Color(0xFF93C5FD)

private val BentoInkTitle = Color(0xFF061B4E)
private val BentoInkMuted = Color(0xFF52668A)
private val BentoCardBorder = Color(0xFFE2ECFA)
private val BentoIceBg = Color(0xFFEEF5FF)
private val BentoIceBorder = Color(0xFF9FC4FF)

private val EmeraldAccent = Color(0xFF059669)
private val EmeraldBright = Color(0xFF34D399)
private val EmeraldSoftBg = Color(0xFFF0FDF7)
private val EmeraldSoftBorder = Color(0xFFB7F0D4)
private val EmeraldBadgeBg = Color(0xFFD1FAE5)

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
 * Overlay profesional tipo Spotlight (Coach Marks) en lenguaje Midnight Glass + Pure-White Bento 2026
 * que oscurece el fondo y recorta con foco luminoso azul animado el componente real del paso actual.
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
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val paddingPx = with(density) { 8.dp.toPx() }
    val cornerRadiusPx = with(density) {
        if (step.target == GuidedTourTarget.CENTER_FAB) 40.dp.toPx() else 24.dp.toPx()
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
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    // Si el elemento iluminado está en la mitad superior, la tarjeta va abajo; si está abajo (FAB/NavBar), va arriba
    val placeCardAtTop = hasValidRect && ((targetRect.top + targetRect.bottom) / 2f) > (screenHeightPx * 0.52f)
    val cardShape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { /* Bloquea toques accidentales fuera de la tarjeta guía */ }
            }
    ) {
        // Fondo Midnight oscuro con recorte luminoso (BlendMode.Clear) sobre el componente objetivo
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color(0xDC020D29))

            if (hasValidRect && animRight > animLeft && animBottom > animTop) {
                val rectSize = Size(animRight - animLeft, animBottom - animTop)
                val topLeft = Offset(animLeft, animTop)
                val radius = CornerRadius(cornerRadiusPx, cornerRadiusPx)

                // Recorte transparente que deja visible el componente real
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = radius,
                    blendMode = BlendMode.Clear
                )

                // Halo exterior SkyGlow pulsante
                drawRoundRect(
                    color = SkyGlow.copy(alpha = 0.34f * pulseGlow),
                    topLeft = Offset(topLeft.x - 5.dp.toPx(), topLeft.y - 5.dp.toPx()),
                    size = Size(rectSize.width + 10.dp.toPx(), rectSize.height + 10.dp.toPx()),
                    cornerRadius = CornerRadius(cornerRadiusPx + 5.dp.toPx(), cornerRadiusPx + 5.dp.toPx()),
                    style = Stroke(width = 6.dp.toPx())
                )

                // Borde nítido luminoso SkyGlow → Azure → SkyGlow
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(SkySoftLabel, AzureAccent, SkyGlow)),
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = radius,
                    style = Stroke(width = 2.4.dp.toPx())
                )
            }
        }

        // Tarjeta flotante explicativa Midnight Glass + Pure-White Bento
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
                        top = if (placeCardAtTop) 58.dp else 0.dp,
                        bottom = if (placeCardAtTop) 0.dp else 18.dp
                    )
                    .shadow(
                        elevation = 24.dp,
                        shape = cardShape,
                        ambientColor = MidnightDeep.copy(alpha = 0.55f),
                        spotColor = CobaltPrimary.copy(alpha = 0.45f)
                    ),
                shape = cardShape,
                color = Color.White,
                border = BorderStroke(1.dp, BentoCardBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Cabecera Midnight Glass con indicador de pasos segmentado y botón Omitir
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(MidnightDeep, MidnightNavy, CobaltPrimary)
                                )
                            )
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(SkyGlow.copy(alpha = 0.24f), Color.Transparent),
                                    center = Offset(size.width * 0.90f, size.height * 0.15f),
                                    radius = size.width * 0.48f
                                ),
                                radius = size.width * 0.48f,
                                center = Offset(size.width * 0.90f, size.height * 0.15f)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                                ) {
                                    Text(
                                        text = "Paso ${currentStepIndex + 1} de ${steps.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = step.badge.uppercase(),
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    color = SkySoftLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSkip()
                                        },
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "Omitir",
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.88f),
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Barra segmentada de 5 pasos estilo moderno
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                steps.indices.forEach { index ->
                                    val segmentColor by animateColorAsState(
                                        targetValue = when {
                                            index < currentStepIndex -> EmeraldBright
                                            index == currentStepIndex -> SkyGlow
                                            else -> Color.White.copy(alpha = 0.20f)
                                        },
                                        animationSpec = tween(260),
                                        label = "tourSegment$index"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(if (index == currentStepIndex) 1.6f else 1f)
                                            .height(4.5.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(segmentColor)
                                    )
                                }
                            }
                        }
                    }

                    // Cuerpo Pure-White Bento con contenido animado
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        AnimatedContent(
                            targetState = step,
                            transitionSpec = {
                                (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 12 }) togetherWith
                                    (fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { -it / 12 })
                            },
                            label = "tourStepContent"
                        ) { activeStep ->
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .shadow(
                                                elevation = 6.dp,
                                                shape = RoundedCornerShape(14.dp),
                                                ambientColor = CobaltPrimary.copy(alpha = 0.26f),
                                                spotColor = CobaltPrimary.copy(alpha = 0.30f)
                                            )
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(MidnightDeep, MidnightNavy, AzureAccent)
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = activeStep.icon,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = activeStep.title,
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.3).sp,
                                        color = BentoInkTitle,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = activeStep.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BentoInkMuted,
                                    lineHeight = 20.5.sp
                                )

                                if (activeStep.primaryActionLabel != null) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onDirectAction(activeStep.target)
                                            },
                                        shape = RoundedCornerShape(16.dp),
                                        color = BentoIceBg,
                                        border = BorderStroke(1.dp, BentoIceBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = activeStep.primaryActionLabel,
                                                fontFamily = FinanzaDisplayFontFamily,
                                                fontSize = 13.5.sp,
                                                color = CobaltPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(CobaltPrimary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Controles Anterior / Siguiente / Finalizar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isFirst) {
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPrevious()
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, BentoCardBorder),
                                    modifier = Modifier
                                        .weight(0.42f)
                                        .height(46.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = null,
                                        tint = MidnightNavy,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Anterior",
                                        fontFamily = FinanzaDisplayFontFamily,
                                        color = MidnightNavy,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                }
                            }

                            val ctaShape = RoundedCornerShape(16.dp)
                            Surface(
                                modifier = Modifier
                                    .weight(if (isFirst) 1f else 0.58f)
                                    .height(46.dp)
                                    .shadow(
                                        elevation = 8.dp,
                                        shape = ctaShape,
                                        ambientColor = CobaltPrimary.copy(alpha = 0.28f),
                                        spotColor = CobaltPrimary.copy(alpha = 0.34f)
                                    )
                                    .clip(ctaShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNext()
                                    },
                                shape = ctaShape,
                                color = Color.Transparent
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(MidnightDeep, MidnightNavy, AzureAccent)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = if (isLast) "¡Entendido, empezar!" else "Siguiente",
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        if (!isLast) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class SetupCarouselStep(
    val number: Int,
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val icon: ImageVector,
    val completed: Boolean,
    val isActive: Boolean,
    val onClick: () -> Unit
)

/**
 * Carrusel horizontal moderno (estilo Revolut / Nubank 2026) en el Dashboard que detecta
 * automáticamente el progreso real del usuario y lo guía en orden:
 * 1) Crear primera cuenta, 2) Registrar primer movimiento, 3) Crear meta de ahorro.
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

    val haptic = LocalHapticFeedback.current
    val progressPct = ((completedCount / 3f) * 100f).toInt().coerceIn(0, 100)
    val nextStepIndex = when {
        !hasAccount -> 1
        !hasTransaction -> 2
        else -> 3
    }

    val stepStates = listOf(hasAccount, hasTransaction, hasSavingsGoal)
    val steps = listOf(
        SetupCarouselStep(
            number = 1,
            title = "Primera cuenta",
            subtitle = "Banco, efectivo o Yape/Plin",
            ctaLabel = "Crear cuenta",
            icon = Icons.Rounded.AccountBalance,
            completed = hasAccount,
            isActive = nextStepIndex == 1,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCreateAccount()
            }
        ),
        SetupCarouselStep(
            number = 2,
            title = "Primer movimiento",
            subtitle = "Activa tus gráficos del mes",
            ctaLabel = "Registrar",
            icon = Icons.Rounded.AddCircle,
            completed = hasTransaction,
            isActive = nextStepIndex == 2,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCreateTransaction()
            }
        ),
        SetupCarouselStep(
            number = 3,
            title = "Meta de ahorro",
            subtitle = "Fija un objetivo mensual",
            ctaLabel = "Crear meta",
            icon = Icons.Rounded.Savings,
            completed = hasSavingsGoal,
            isActive = nextStepIndex == 3,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCreateSavingsGoal()
            }
        )
    )

    val listState = rememberLazyListState()
    LaunchedEffect(nextStepIndex) {
        if (nextStepIndex == 3) {
            listState.animateScrollToItem(1)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Encabezado ligero y aireado directamente sobre el lienzo del Dashboard ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Primeros pasos",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        color = BentoInkTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFE6F0FF)
                    ) {
                        Text(
                            text = "$completedCount/3",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = CobaltPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    stepStates.forEachIndexed { idx, isDone ->
                        val stepNum = idx + 1
                        val isNext = !isDone && stepNum == nextStepIndex
                        val pillWidth by animateDpAsState(
                            targetValue = if (isNext) 28.dp else 16.dp,
                            animationSpec = tween(260),
                            label = "carouselBarWidth$idx"
                        )
                        val pillColor by animateColorAsState(
                            targetValue = when {
                                isDone -> EmeraldAccent
                                isNext -> CobaltPrimary
                                else -> Color(0xFFD5E3F9)
                            },
                            animationSpec = tween(260),
                            label = "carouselBarColor$idx"
                        )
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(4.5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(pillColor)
                        )
                    }
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "$progressPct%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = BentoInkMuted
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .shadow(
                            elevation = 3.dp,
                            shape = RoundedCornerShape(50),
                            ambientColor = MidnightNavy.copy(alpha = 0.08f),
                            spotColor = MidnightNavy.copy(alpha = 0.10f)
                        )
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onReplayTour()
                        },
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFDCE8FC))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = CobaltPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Tour",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = CobaltPrimary
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .size(32.dp)
                        .shadow(
                            elevation = 3.dp,
                            shape = CircleShape,
                            ambientColor = MidnightNavy.copy(alpha = 0.06f),
                            spotColor = MidnightNavy.copy(alpha = 0.08f)
                        )
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDismiss()
                        },
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, BentoCardBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Ocultar guía",
                            tint = BentoInkMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        // ── Carrusel horizontal deslizable de borde a borde ──
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(steps, key = { it.number }) { step ->
                SetupCarouselCard(step = step)
            }
        }
    }
}

@Composable
private fun SetupCarouselCard(step: SetupCarouselStep) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !step.completed) 0.965f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "carouselCardScale"
    )

    val cardShape = RoundedCornerShape(24.dp)

    when {
        step.isActive && !step.completed -> {
            // Tarjeta protagonista Midnight → Cobalt con pill blanco de acción
            Surface(
                modifier = Modifier
                    .width(178.dp)
                    .height(172.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .shadow(
                        elevation = 10.dp,
                        shape = cardShape,
                        ambientColor = CobaltPrimary.copy(alpha = 0.24f),
                        spotColor = CobaltPrimary.copy(alpha = 0.30f)
                    )
                    .clip(cardShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = step.onClick
                    ),
                shape = cardShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(MidnightDeep, MidnightNavy, AzureAccent)
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(SkyGlow.copy(alpha = 0.36f), Color.Transparent),
                                center = Offset(size.width * 0.92f, size.height * 0.08f),
                                radius = size.width * 0.62f
                            ),
                            radius = size.width * 0.62f,
                            center = Offset(size.width * 0.92f, size.height * 0.08f)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "0${step.number}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color(0xFFDBEAFE),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = step.title,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.2).sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = step.subtitle,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = step.ctaLabel,
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MidnightNavy,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MidnightNavy,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        step.completed -> {
            // Tarjeta completada en tono Esmeralda minimalista
            Surface(
                modifier = Modifier
                    .width(142.dp)
                    .height(172.dp),
                shape = cardShape,
                color = EmeraldSoftBg,
                border = BorderStroke(1.dp, EmeraldSoftBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(EmeraldBadgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Completado",
                                tint = EmeraldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Listo",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldAccent
                        )
                    }

                    Column {
                        Text(
                            text = step.title,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4B6358),
                            textDecoration = TextDecoration.LineThrough,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Completado",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldAccent
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(EmeraldBright.copy(alpha = 0.65f))
                    )
                }
            }
        }

        else -> {
            // Tarjeta pendiente Pure-White Bento con acceso directo
            Surface(
                modifier = Modifier
                    .width(158.dp)
                    .height(172.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .shadow(
                        elevation = 5.dp,
                        shape = cardShape,
                        ambientColor = MidnightNavy.copy(alpha = 0.07f),
                        spotColor = MidnightNavy.copy(alpha = 0.10f)
                    )
                    .clip(cardShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = step.onClick
                    ),
                shape = cardShape,
                color = Color.White,
                border = BorderStroke(1.dp, BentoCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color(0xFFEEF4FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = step.icon,
                                contentDescription = null,
                                tint = CobaltPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "0${step.number}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color(0xFF94A3B8)
                        )
                    }

                    Column {
                        Text(
                            text = step.title,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                            color = BentoInkTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = step.subtitle,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            color = Color(0xFF64748B),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Ir ahora",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AzureAccent
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = AzureAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
