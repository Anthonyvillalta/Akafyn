package com.finanza.presentation.products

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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme

private val ProdMidnightDeep = Color(0xFF02113B)
private val ProdMidnightNavy = Color(0xFF03236B)
private val ProdCobalt = Color(0xFF0047BA)
private val ProdAzure = Color(0xFF1F74E6)
private val ProdSkyGlow = Color(0xFF4CA2FF)
private val ProdInkTitle = Color(0xFF061B4E)
private val ProdInkMuted = Color(0xFF5E7196)
private val ProdCardBorder = Color(0xFFE2ECFA)
private val ProdSoftSurface = Color(0xFFF4F8FF)
private val ProdSoftBorder = Color(0xFFE5EEFB)

private data class ProductGridItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val footerMetric: String,
    val accentStart: Color,
    val accentEnd: Color,
    val pillBg: Color,
    val pillFg: Color,
    val onClick: () -> Unit
)

private data class ServiceRowItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val badgeBg: Color,
    val badgeFg: Color,
    val iconGradient: List<Color>,
    val onClick: () -> Unit
)

@Composable
fun ProductsScreen(
    onOpenAccounts: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenSavings: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenCredits: () -> Unit = {},
    onOpenRecurring: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenCalendar: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenPersonalDebts: () -> Unit = {},
    viewModel: ProductsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val view = LocalView.current
    var amountsVisible by rememberSaveable { mutableStateOf(true) }

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose {}
    }

    val masked = remember(state.currency) { "${CurrencyFormatter.symbolFor(state.currency)} ••••" }
    val accountsMetric = when {
        !state.isLoaded -> "PEN · USD · EUR"
        amountsVisible -> CurrencyFormatter.format(state.totalAccountsBalance, state.currency)
        else -> masked
    }
    val savingsMetric = when {
        !state.isLoaded -> "Sin duplicación"
        amountsVisible -> CurrencyFormatter.format(state.totalSavingsBalance, state.currency)
        else -> masked
    }
    val accountsBadge = if (state.isLoaded && state.accountsCount > 0) {
        if (state.accountsCount == 1) "1 activa" else "${state.accountsCount} activas"
    } else "Saldos"
    val savingsBadge = if (state.isLoaded && state.savingsGoalsCount > 0) {
        if (state.savingsGoalsCount == 1) "1 meta" else "${state.savingsGoalsCount} metas"
    } else "Metas"

    val gridProducts = listOf(
        ProductGridItem(
            icon = Icons.Rounded.AccountBalance,
            title = "Cuentas financieras",
            subtitle = "Bancos, efectivo y billeteras",
            badgeText = accountsBadge,
            footerMetric = accountsMetric,
            accentStart = ProdMidnightDeep,
            accentEnd = ProdAzure,
            pillBg = Color(0xFFEEF4FF),
            pillFg = ProdCobalt,
            onClick = onOpenAccounts
        ),
        ProductGridItem(
            icon = Icons.Rounded.AccountBalanceWallet,
            title = "Presupuestos",
            subtitle = "Límites con alertas al 50%, 80% y 100%",
            badgeText = "Control",
            footerMetric = "Gestionar límites",
            accentStart = Color(0xFF3730A3),
            accentEnd = Color(0xFF6366F1),
            pillBg = Color(0xFFEEF2FF),
            pillFg = Color(0xFF4F46E5),
            onClick = onOpenBudgets
        ),
        ProductGridItem(
            icon = Icons.Rounded.Savings,
            title = "Objetivos de ahorro",
            subtitle = "Aportes contables y avance",
            badgeText = savingsBadge,
            footerMetric = savingsMetric,
            accentStart = Color(0xFF047857),
            accentEnd = Color(0xFF10B981),
            pillBg = Color(0xFFECFDF5),
            pillFg = Color(0xFF059669),
            onClick = onOpenSavings
        ),
        ProductGridItem(
            icon = Icons.Rounded.BarChart,
            title = "Estadísticas y reportes",
            subtitle = "Flujo, gráficos y PDF/Excel",
            badgeText = "PDF · XLS",
            footerMetric = "Ver analítica",
            accentStart = Color(0xFF0369A1),
            accentEnd = Color(0xFF38BDF8),
            pillBg = Color(0xFFE0F2FE),
            pillFg = Color(0xFF0284C7),
            onClick = onOpenStatistics
        )
    )

    val operationalServices = listOf(
        ServiceRowItem(
            icon = Icons.Rounded.CalendarMonth,
            title = "Calendario y saldo libre",
            subtitle = "Proyección 15/30/60d, pagos próximos y Safe-to-Spend",
            badgeText = "30 días",
            badgeBg = Color(0xFFEEF4FF),
            badgeFg = ProdCobalt,
            iconGradient = listOf(ProdMidnightDeep, ProdCobalt, ProdAzure),
            onClick = onOpenCalendar
        ),
        ServiceRowItem(
            icon = Icons.Rounded.AutoAwesome,
            title = "Salud financiera y radar",
            subtitle = "Score 0–100, resumen inteligente y gastos hormiga",
            badgeText = "Score",
            badgeBg = Color(0xFFECFDF5),
            badgeFg = Color(0xFF059669),
            iconGradient = listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF10B981)),
            onClick = onOpenInsights
        ),
        ServiceRowItem(
            icon = Icons.Rounded.People,
            title = "Deudas personales",
            subtitle = "Control de Me deben / Debo con abonos y WhatsApp",
            badgeText = "Amigos",
            badgeBg = Color(0xFFF3E8FF),
            badgeFg = Color(0xFF7C3AED),
            iconGradient = listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFFA78BFA)),
            onClick = onOpenPersonalDebts
        ),
        ServiceRowItem(
            icon = Icons.Rounded.CreditCard,
            title = "Créditos y préstamos",
            subtitle = "Préstamos, tarjetas en cuotas y simulador presupuestario",
            badgeText = "Simulador",
            badgeBg = Color(0xFFFFF7ED),
            badgeFg = Color(0xFFD97706),
            iconGradient = listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF10B981)),
            onClick = onOpenCredits
        ),
        ServiceRowItem(
            icon = Icons.Rounded.SwapHoriz,
            title = "Transferencias entre cuentas",
            subtitle = "Envíos atómicos con tipo de cambio explícito",
            badgeText = "Multimoneda",
            badgeBg = Color(0xFFEEF4FF),
            badgeFg = ProdCobalt,
            iconGradient = listOf(ProdMidnightDeep, ProdCobalt, ProdAzure),
            onClick = onOpenTransfers
        ),
        ServiceRowItem(
            icon = Icons.Rounded.Autorenew,
            title = "Operaciones recurrentes",
            subtitle = "Quincenas, pagos puntuales, Grati y CTS automáticos",
            badgeText = "Automático",
            badgeBg = Color(0xFFE0F2FE),
            badgeFg = Color(0xFF0284C7),
            iconGradient = listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF38BDF8)),
            onClick = onOpenRecurring
        ),
        ServiceRowItem(
            icon = Icons.Rounded.Notifications,
            title = "Centro de notificaciones",
            subtitle = "Alertas de presupuestos, metas y recordatorios",
            badgeText = if (state.unreadNotifications > 0) {
                if (state.unreadNotifications == 1L) "1 nueva" else "${state.unreadNotifications} nuevas"
            } else "Al día",
            badgeBg = if (state.unreadNotifications > 0) Color(0xFFFFF0F3) else Color(0xFFECFDF5),
            badgeFg = if (state.unreadNotifications > 0) Color(0xFFE11D48) else Color(0xFF059669),
            iconGradient = if (state.unreadNotifications > 0) {
                listOf(Color(0xFF9F1239), Color(0xFFE11D48), Color(0xFFFB7185))
            } else {
                listOf(Color(0xFF312E81), Color(0xFF4F46E5), Color(0xFF818CF8))
            },
            onClick = onOpenNotifications
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Hub Midnight Glass con patrimonio consolidado y accesos rápidos
        item(key = "products_hero") {
            ProductsHubMidnightHero(
                state = state,
                amountsVisible = amountsVisible,
                onToggleVisibility = { amountsVisible = !amountsVisible },
                onOpenNotifications = onOpenNotifications,
                onOpenTransfers = onOpenTransfers,
                onOpenRecurring = onOpenRecurring,
                onOpenStatistics = onOpenStatistics
            )
        }

        // 2. Cuadrícula Bento 2×2 — Gestión Patrimonial
        item(key = "products_wealth_grid") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "GESTIÓN PATRIMONIAL",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = ProdAzure
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = "Tus productos clave",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 17.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp,
                            color = ProdInkTitle
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFEEF4FF),
                        border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                    ) {
                        Text(
                            text = "4 módulos",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProdCobalt,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Fila superior 2×2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProductBentoGridTile(
                        item = gridProducts[0],
                        modifier = Modifier.weight(1f)
                    )
                    ProductBentoGridTile(
                        item = gridProducts[1],
                        modifier = Modifier.weight(1f)
                    )
                }

                // Fila inferior 2×2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProductBentoGridTile(
                        item = gridProducts[2],
                        modifier = Modifier.weight(1f)
                    )
                    ProductBentoGridTile(
                        item = gridProducts[3],
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Tarjeta Bento unificada — Operaciones y servicios
        item(key = "products_services_card") {
            val cardShape = RoundedCornerShape(28.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = cardShape,
                        ambientColor = ProdMidnightNavy.copy(alpha = 0.09f),
                        spotColor = ProdMidnightNavy.copy(alpha = 0.12f)
                    ),
                shape = cardShape,
                color = Color.White,
                border = BorderStroke(1.dp, ProdCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = "OPERACIONES Y SERVICIOS",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = ProdAzure
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Automatiza tu dinero",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        color = ProdInkTitle
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        operationalServices.forEach { service ->
                            ProductServiceTile(item = service)
                        }
                    }
                }
            }
        }

        // 4. Tarjeta de acceso rápido a Reportes ejecutivos PDF / Excel
        item(key = "products_export_callout") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenStatistics),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, ProdCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFFF4F8FF), Color.White)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(listOf(ProdMidnightDeep, ProdCobalt, ProdAzure))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFBAE6FD),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "¿Necesitas tu reporte mensual?",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ProdInkTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Descarga tu estado financiero en PDF o Excel en segundos.",
                            fontSize = 11.5.sp,
                            color = ProdInkMuted,
                            maxLines = 2,
                            lineHeight = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFEEF4FF),
                        border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Abrir",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProdCobalt
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = ProdCobalt,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductsHubMidnightHero(
    state: ProductsHubUiState,
    amountsVisible: Boolean,
    onToggleVisibility: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenStatistics: () -> Unit
) {
    val masked = "${CurrencyFormatter.symbolFor(state.currency)} ••••••"
    val netWorthText = if (amountsVisible) {
        CurrencyFormatter.format(state.totalNetWorth, state.currency)
    } else {
        masked
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        ProdMidnightDeep,
                        ProdMidnightNavy,
                        ProdCobalt,
                        ProdAzure
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ProdSkyGlow.copy(alpha = 0.36f),
                        ProdAzure.copy(alpha = 0.10f),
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
            drawCircle(
                color = Color.White.copy(alpha = 0.04f),
                radius = size.width * 0.62f,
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
            // Encabezado superior + privacidad + campana con contador
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ECOSISTEMA AKAFYN",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp,
                        color = Color(0xFFBAE6FD)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "Productos",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 24.sp,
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

                    Box(modifier = Modifier.size(38.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                .clickable(onClick = onOpenNotifications),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Notificaciones",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (state.unreadNotifications > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF02113B))
                                    .padding(1.5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFB7185))
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Resumen patrimonial consolidado en vivo
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.11f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 15.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.isLoaded) "PATRIMONIO CONSOLIDADO" else "CENTRO FINANCIERO",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = Color(0xFFBAE6FD)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        if (state.isLoaded) {
                            Text(
                                text = productsTwoToneAmount(netWorthText, Color.White, 0.58f, amountsVisible),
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
                        } else {
                            Text(
                                text = "Cuentas, metas y reportes",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    if (state.isLoaded) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HeroCountPill(
                                text = if (state.accountsCount == 1) "1 cuenta" else "${state.accountsCount} cuentas"
                            )
                            HeroCountPill(
                                text = if (state.savingsGoalsCount == 1) "1 meta" else "${state.savingsGoalsCount} metas"
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3 accesos rápidos de operación translúcidos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroShortcutPill(
                    icon = Icons.Rounded.SwapHoriz,
                    label = "Transferir",
                    onClick = onOpenTransfers,
                    modifier = Modifier.weight(1f)
                )
                HeroShortcutPill(
                    icon = Icons.Rounded.Autorenew,
                    label = "Recurrentes",
                    onClick = onOpenRecurring,
                    modifier = Modifier.weight(1f)
                )
                HeroShortcutPill(
                    icon = Icons.Rounded.BarChart,
                    label = "Reportes",
                    onClick = onOpenStatistics,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroCountPill(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.20f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun HeroShortcutPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFBAE6FD),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProductBentoGridTile(
    item: ProductGridItem,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "productGridScale"
    )
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(26.dp)

    Surface(
        modifier = modifier
            .height(176.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (isPressed) 3.dp else 9.dp,
                shape = shape,
                ambientColor = ProdMidnightNavy.copy(alpha = 0.08f),
                spotColor = ProdMidnightNavy.copy(alpha = 0.11f)
            )
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                item.onClick()
            },
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, ProdCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(15.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Fila superior: medallón degradado + píldora contextual
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .shadow(
                            elevation = 5.dp,
                            shape = RoundedCornerShape(14.dp),
                            ambientColor = item.accentEnd.copy(alpha = 0.25f),
                            spotColor = item.accentEnd.copy(alpha = 0.30f)
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(listOf(item.accentStart, item.accentEnd))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = item.pillBg
                ) {
                    Text(
                        text = item.badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = item.pillFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                    )
                }
            }

            // Bloque central: título + descripción breve
            Column {
                Text(
                    text = item.title,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                    color = ProdInkTitle,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = item.subtitle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = ProdInkMuted,
                    lineHeight = 14.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Pie con métrica en vivo o acción + flecha
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.footerMetric,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = item.pillFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(item.pillBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = item.pillFg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductServiceTile(item: ServiceRowItem) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "serviceRowScale"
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
        color = ProdSoftSurface,
        border = BorderStroke(1.dp, ProdSoftBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(item.iconGradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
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
                        letterSpacing = (-0.2).sp,
                        color = ProdInkTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = item.badgeBg
                    ) {
                        Text(
                            text = item.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = item.badgeFg,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = item.subtitle,
                    fontSize = 11.5.sp,
                    color = ProdInkMuted,
                    lineHeight = 15.sp,
                    maxLines = 2,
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
                    tint = ProdCobalt,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

private fun productsTwoToneAmount(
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
