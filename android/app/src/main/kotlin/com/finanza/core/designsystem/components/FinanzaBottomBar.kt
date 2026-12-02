package com.finanza.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily

enum class BottomNavSection(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("dashboard", "Inicio", Icons.Rounded.Home, Icons.Outlined.Home),
    MOVEMENTS("movements", "Movimientos", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    PRODUCTS("products", "Productos", Icons.Rounded.Layers, Icons.Outlined.Layers),
    MORE("more_options", "Más", Icons.Rounded.GridView, Icons.Outlined.GridView)
}

/**
 * Dock flotante de navegación estilo neo-banco 2026:
 * cápsula blanca elevada con borde azul hielo sutil, indicador activo en píldora suave animada,
 * feedback háptico al pulsar y botón central Midnight Glass `+` integrado con brillo radial.
 */
@Composable
fun FinanzaBottomBar(
    currentRoute: String?,
    onNavigate: (BottomNavSection) -> Unit,
    onQuickRegisterClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBottomBarBoundsChanged: (Rect) -> Unit = {},
    onCenterFabBoundsChanged: (Rect) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val dockShape = RoundedCornerShape(32.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { onBottomBarBoundsChanged(it.boundsInRoot()) }
                .shadow(
                    elevation = 16.dp,
                    shape = dockShape,
                    ambientColor = Color(0xFF02113B).copy(alpha = 0.14f),
                    spotColor = Color(0xFF02113B).copy(alpha = 0.18f)
                ),
            shape = dockShape,
            color = Color.White.copy(alpha = 0.98f),
            border = BorderStroke(1.dp, Color(0xFFE0EAFA))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                BottomNavDockItem(
                    section = BottomNavSection.HOME,
                    selected = currentRoute == BottomNavSection.HOME.route,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigate(BottomNavSection.HOME)
                    },
                    modifier = Modifier.weight(0.92f)
                )
                BottomNavDockItem(
                    section = BottomNavSection.MOVEMENTS,
                    selected = currentRoute == BottomNavSection.MOVEMENTS.route,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigate(BottomNavSection.MOVEMENTS)
                    },
                    modifier = Modifier.weight(1.16f)
                )

                Spacer(modifier = Modifier.width(2.dp))

                // Botón central Midnight Glass `+` integrado con aura luminosa y micro-escala táctil
                CenterQuickActionOrb(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQuickRegisterClick()
                    },
                    onBoundsChanged = onCenterFabBoundsChanged
                )

                Spacer(modifier = Modifier.width(2.dp))

                BottomNavDockItem(
                    section = BottomNavSection.PRODUCTS,
                    selected = currentRoute == BottomNavSection.PRODUCTS.route,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigate(BottomNavSection.PRODUCTS)
                    },
                    modifier = Modifier.weight(1.16f)
                )
                BottomNavDockItem(
                    section = BottomNavSection.MORE,
                    selected = currentRoute == BottomNavSection.MORE.route,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigate(BottomNavSection.MORE)
                    },
                    modifier = Modifier.weight(0.92f)
                )
            }
        }
    }
}

@Composable
private fun CenterQuickActionOrb(
    onClick: () -> Unit,
    onBoundsChanged: (Rect) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "centerOrbScale"
    )

    Box(
        modifier = Modifier
            .size(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) },
        contentAlignment = Alignment.Center
    ) {
        // Halo suave exterior azul cielo
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(Color(0xFF1F74E6).copy(alpha = 0.13f))
        )

        // Esfera Midnight-to-Cobalt Glass con brillo radial inferior
        Surface(
            modifier = Modifier
                .size(48.dp)
                .shadow(
                    elevation = if (isPressed) 4.dp else 10.dp,
                    shape = CircleShape,
                    ambientColor = Color(0xFF0047BA).copy(alpha = 0.42f),
                    spotColor = Color(0xFF0047BA).copy(alpha = 0.48f)
                )
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color(0xFF02113B),
                                0.42f to Color(0xFF03236B),
                                0.78f to Color(0xFF0047BA),
                                1.00f to Color(0xFF1F74E6)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF60B5FF).copy(alpha = 0.46f), Color.Transparent),
                            center = Offset(size.width * 0.50f, size.height * 0.92f),
                            radius = size.width * 0.62f
                        ),
                        radius = size.width * 0.62f,
                        center = Offset(size.width * 0.50f, size.height * 0.92f)
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Registrar movimiento rápido",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomNavDockItem(
    section: BottomNavSection,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val itemScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.92f
            selected -> 1.03f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "navItemScale"
    )
    val pillBg by animateColorAsState(
        targetValue = if (selected) Color(0xFFEEF4FF) else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "navPillBg"
    )
    val pillBorder by animateColorAsState(
        targetValue = if (selected) Color(0xFFD8E6FD) else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "navPillBorder"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) Color(0xFF0047BA) else Color(0xFF7B8AA8),
        animationSpec = tween(durationMillis = 180),
        label = "navIconTint"
    )
    val textTint by animateColorAsState(
        targetValue = if (selected) Color(0xFF061B4E) else Color(0xFF7B8AA8),
        animationSpec = tween(durationMillis = 180),
        label = "navTextTint"
    )

    val pillShape = RoundedCornerShape(22.dp)

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = itemScale
                scaleY = itemScale
            }
            .clip(pillShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = pillShape,
        color = pillBg,
        border = if (selected) BorderStroke(1.dp, pillBorder) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (selected) section.selectedIcon else section.unselectedIcon,
                contentDescription = section.label,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = section.label,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 10.sp,
                color = textTint,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
