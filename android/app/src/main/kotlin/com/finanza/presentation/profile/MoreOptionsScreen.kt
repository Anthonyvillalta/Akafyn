package com.finanza.presentation.profile

import android.app.Activity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.BuildConfig
import com.finanza.core.common.UiState
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.UserProfile

private val MoreMidnightDeep = Color(0xFF02113B)
private val MoreMidnightNavy = Color(0xFF03236B)
private val MoreCobalt = Color(0xFF0047BA)
private val MoreAzure = Color(0xFF1F74E6)
private val MoreSkyGlow = Color(0xFF4CA2FF)
private val MoreInkTitle = Color(0xFF061B4E)
private val MoreInkMuted = Color(0xFF5E7196)
private val MoreCardBorder = Color(0xFFE2ECFA)
private val MoreSoftSurface = Color(0xFFF5F9FF)
private val MoreSoftBorder = Color(0xFFE5EEFB)
private val MoreIceBg = Color(0xFFEEF4FF)
private val MoreIceBorder = Color(0xFFCFE0FF)
private val MoreEmerald = Color(0xFF059669)
private val MoreEmeraldBg = Color(0xFFE6F9F0)
private val MoreRose = Color(0xFFE11D48)
private val MoreRoseBg = Color(0xFFFFF0F3)

private data class MoreModuleItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val tag: String,
    val tagBg: Color,
    val tagFg: Color,
    val gradient: List<Color>,
    val onClick: () -> Unit
)

/**
 * Pantalla de la pestaña inferior "Más": agrupa el acceso al perfil, los módulos financieros
 * (incluyendo el submenú dedicado de Categorías) y la guía interactiva paso a paso.
 */
@Composable
fun MoreOptionsScreen(
    onOpenAccounts: () -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenSavings: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenNotificationSettings: () -> Unit = {},
    onOpenCategories: () -> Unit = {},
    onOpenCredits: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenPersonalDebts: () -> Unit = {},
    onStartGuidedTour: () -> Unit = {},
    onShowMessage: suspend (String) -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            if (eff is ProfileEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    val userProfile = (state.profileState as? UiState.Success)?.data
    val categoriesCount = state.categories.size
    val customCount = remember(state.categories) { state.categories.count { !it.isSystem } }

    val moduleShortcuts = listOf(
        MoreModuleItem(
            icon = Icons.Rounded.CalendarMonth,
            title = "Calendario y saldo libre",
            subtitle = "Proyección 15/30/60d, pagos y Safe-to-Spend",
            tag = "Nuevo",
            tagBg = MoreIceBg,
            tagFg = MoreCobalt,
            gradient = listOf(MoreMidnightDeep, MoreCobalt, MoreAzure),
            onClick = onOpenCalendar
        ),
        MoreModuleItem(
            icon = Icons.Rounded.AutoAwesome,
            title = "Salud financiera y radar",
            subtitle = "Score 0–100, insights y gastos hormiga",
            tag = "Score",
            tagBg = MoreEmeraldBg,
            tagFg = MoreEmerald,
            gradient = listOf(Color(0xFF047857), MoreEmerald, Color(0xFF10B981)),
            onClick = onOpenInsights
        ),
        MoreModuleItem(
            icon = Icons.Rounded.People,
            title = "Deudas personales",
            subtitle = "Me deben / Debo con abonos y WhatsApp",
            tag = "Amigos",
            tagBg = Color(0xFFF3E8FF),
            tagFg = Color(0xFF7C3AED),
            gradient = listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFFA78BFA)),
            onClick = onOpenPersonalDebts
        ),
        MoreModuleItem(
            icon = Icons.Rounded.AccountBalance,
            title = "Cuentas financieras",
            subtitle = "Tarjetas, saldos y activación por cuenta",
            tag = "Saldos",
            tagBg = MoreIceBg,
            tagFg = MoreCobalt,
            gradient = listOf(MoreMidnightDeep, MoreCobalt, MoreAzure),
            onClick = onOpenAccounts
        ),
        MoreModuleItem(
            icon = Icons.Rounded.SwapHoriz,
            title = "Transferencias",
            subtitle = "Entre cuentas propias y multimoneda",
            tag = "FX",
            tagBg = Color(0xFFE0F2FE),
            tagFg = Color(0xFF0284C7),
            gradient = listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF38BDF8)),
            onClick = onOpenTransfers
        ),
        MoreModuleItem(
            icon = Icons.Rounded.Savings,
            title = "Objetivos de ahorro",
            subtitle = "Metas, aportes y progreso contable",
            tag = "Metas",
            tagBg = MoreEmeraldBg,
            tagFg = MoreEmerald,
            gradient = listOf(Color(0xFF047857), MoreEmerald, Color(0xFF10B981)),
            onClick = onOpenSavings
        ),
        MoreModuleItem(
            icon = Icons.Rounded.CreditCard,
            title = "Créditos y préstamos",
            subtitle = "Préstamos, tarjetas en cuotas y simulador",
            tag = "Simulador",
            tagBg = Color(0xFFFFF7ED),
            tagFg = Color(0xFFD97706),
            gradient = listOf(Color(0xFF92400E), Color(0xFFD97706), Color(0xFFF59E0B)),
            onClick = onOpenCredits
        ),
        MoreModuleItem(
            icon = Icons.Rounded.Autorenew,
            title = "Operaciones recurrentes",
            subtitle = "Quincenas, pagos puntuales, Grati y CTS",
            tag = "Auto",
            tagBg = Color(0xFFEEF2FF),
            tagFg = Color(0xFF4F46E5),
            gradient = listOf(Color(0xFF312E81), Color(0xFF4F46E5), Color(0xFF818CF8)),
            onClick = onOpenRecurring
        ),
        MoreModuleItem(
            icon = Icons.Rounded.Category,
            title = "Categorías",
            subtitle = "Personaliza rubros de gastos e ingresos",
            tag = if (categoriesCount > 0) "$categoriesCount rubros" else "Rubros",
            tagBg = Color(0xFFF3E8FF),
            tagFg = Color(0xFF7C3AED),
            gradient = listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFFA78BFA)),
            onClick = onOpenCategories
        ),
        MoreModuleItem(
            icon = Icons.Rounded.Notifications,
            title = "Centro de notificaciones",
            subtitle = "Bandeja de alertas de pagos, saldo y presupuesto",
            tag = "Alertas",
            tagBg = MoreRoseBg,
            tagFg = MoreRose,
            gradient = listOf(Color(0xFF9F1239), MoreRose, Color(0xFFFB7185)),
            onClick = onOpenNotifications
        ),
        MoreModuleItem(
            icon = Icons.Rounded.NotificationsActive,
            title = "Configurar alertas push",
            subtitle = "Avisos 1 día o 1 semana antes, saldo negativo y push",
            tag = "Push",
            tagBg = MoreIceBg,
            tagFg = MoreCobalt,
            gradient = listOf(MoreMidnightDeep, MoreCobalt, MoreAzure),
            onClick = onOpenNotificationSettings
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Midnight Glass con perfil del usuario y accesos rápidos
        item(key = "more_hero") {
            MoreOptionsMidnightHero(
                profile = userProfile,
                categoriesCount = categoriesCount,
                customCategoriesCount = customCount,
                onOpenProfile = onOpenProfile,
                onOpenCategories = onOpenCategories,
                onStartGuidedTour = onStartGuidedTour
            )
        }

        // 2. Tarjeta Bento: Módulos y submenús financieros
        item(key = "more_modules") {
            MoreBentoCard(modifier = Modifier.padding(horizontal = 18.dp)) {
                MoreCardHeader(
                    icon = Icons.Rounded.GridView,
                    eyebrow = "ACCESOS DIRECTOS",
                    title = "Módulos y personalización"
                )
                Spacer(modifier = Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    moduleShortcuts.forEach { item ->
                        MoreModuleTile(item = item)
                    }
                }
            }
        }

        // 3. Tarjeta Bento: Guía interactiva
        item(key = "more_tour_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(26.dp),
                        ambientColor = MoreMidnightNavy.copy(alpha = 0.08f),
                        spotColor = MoreMidnightNavy.copy(alpha = 0.11f)
                    )
                    .clip(RoundedCornerShape(26.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onStartGuidedTour()
                    },
                shape = RoundedCornerShape(26.dp),
                color = Color.White,
                border = BorderStroke(1.dp, MoreCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(Color(0xFFF4F8FF), Color.White)))
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(MoreMidnightDeep, MoreCobalt, MoreAzure))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = Color(0xFFBAE6FD),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GUÍA INTERACTIVA",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = MoreAzure
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = "Recorrido paso a paso",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MoreInkTitle
                        )
                        Text(
                            text = "Repite el tour interactivo del panel principal",
                            fontSize = 11.5.sp,
                            color = MoreInkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MoreIceBg,
                        border = BorderStroke(1.dp, MoreIceBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Iniciar",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MoreCobalt
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MoreCobalt,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Pie discreto de versión
        item(key = "more_version_footer") {
            Text(
                text = "AKAFYN · v${BuildConfig.VERSION_NAME}",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MoreInkMuted.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun MoreOptionsMidnightHero(
    profile: UserProfile?,
    categoriesCount: Int,
    customCategoriesCount: Int,
    onOpenProfile: () -> Unit,
    onOpenCategories: () -> Unit,
    onStartGuidedTour: () -> Unit
) {
    val initials = remember(profile?.fullName) {
        val parts = profile?.fullName?.trim()?.split(Regex("\\s+")).orEmpty().filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "FN"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(MoreMidnightDeep, MoreMidnightNavy, MoreCobalt, MoreAzure)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MoreSkyGlow.copy(alpha = 0.34f),
                        MoreAzure.copy(alpha = 0.10f),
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
            Text(
                text = "PERSONALIZACIÓN Y ACCESOS",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.1.sp,
                color = Color(0xFFBAE6FD)
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = "Más opciones",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Tarjeta translúcida de perfil del usuario con acceso directo
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenProfile),
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .border(1.2.dp, Color.White.copy(alpha = 0.34f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profile != null) {
                            Text(
                                text = initials,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.fullName ?: "Mi perfil Akafyn",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = profile?.email ?: "Cuenta, biometría, privacidad y sesiones",
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = profile?.defaultCurrency ?: "Perfil",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Abrir perfil",
                                tint = Color(0xFFBAE6FD),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Píldoras resumen rápidas clicables
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MoreHeroMetricPill(
                    text = if (categoriesCount > 0) "$categoriesCount categorías" else "Categorías",
                    onClick = onOpenCategories,
                    modifier = Modifier.weight(1f)
                )
                MoreHeroMetricPill(
                    text = "$customCategoriesCount personalizadas",
                    onClick = onOpenCategories,
                    modifier = Modifier.weight(1f)
                )
                MoreHeroMetricPill(
                    text = "Guía rápida",
                    onClick = onStartGuidedTour,
                    highlighted = true
                )
            }
        }
    }
}

@Composable
private fun MoreHeroMetricPill(
    text: String,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(50),
        color = if (highlighted) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.11f),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = if (highlighted) 0.30f else 0.18f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = if (highlighted) Color.White else Color(0xFFDBEAFE),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun MoreBentoCard(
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
                ambientColor = MoreMidnightNavy.copy(alpha = 0.09f),
                spotColor = MoreMidnightNavy.copy(alpha = 0.12f)
            ),
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, MoreCardBorder)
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
private fun MoreCardHeader(
    icon: ImageVector,
    eyebrow: String,
    title: String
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
                    ambientColor = MoreCobalt.copy(alpha = 0.28f),
                    spotColor = MoreCobalt.copy(alpha = 0.30f)
                )
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(MoreMidnightDeep, MoreCobalt, MoreAzure))),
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
                color = MoreAzure
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = title,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp,
                color = MoreInkTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MoreModuleTile(item: MoreModuleItem) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(100),
        label = "moreModuleScale"
    )
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(20.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                item.onClick()
            },
        shape = shape,
        color = MoreSoftSurface,
        border = BorderStroke(1.dp, MoreSoftBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(item.gradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = item.title,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MoreInkTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(shape = RoundedCornerShape(50), color = item.tagBg) {
                        Text(
                            text = item.tag,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = item.tagFg,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.subtitle,
                    fontSize = 11.5.sp,
                    color = MoreInkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, Color(0xFFDCE7FA), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MoreCobalt,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}
