package com.finanza.presentation.notifications

import android.app.Activity
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.finanza.core.common.DateTimeUtils
import com.finanza.core.common.UiState
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.NotificationItem
import kotlinx.coroutines.launch
import java.util.Locale

internal val NotifMidnightDeep = Color(0xFF02113B)
internal val NotifMidnightNavy = Color(0xFF03236B)
internal val NotifCobalt = Color(0xFF0047BA)
internal val NotifAzure = Color(0xFF1F74E6)
internal val NotifSkyGlow = Color(0xFF4CA2FF)
internal val NotifInkTitle = Color(0xFF061B4E)
internal val NotifInkMuted = Color(0xFF5E7196)
internal val NotifCardBorder = Color(0xFFE2ECFA)
internal val NotifSoftSurface = Color(0xFFF5F9FF)
internal val NotifSoftBorder = Color(0xFFE5EEFB)
internal val NotifIceBg = Color(0xFFEEF4FF)
internal val NotifIceBorder = Color(0xFFCFE0FF)
internal val NotifEmerald = Color(0xFF059669)
internal val NotifEmeraldBg = Color(0xFFE6F9F0)
internal val NotifRose = Color(0xFFE11D48)
internal val NotifRoseBg = Color(0xFFFFF0F3)
internal val NotifAmber = Color(0xFFD97706)
internal val NotifAmberBg = Color(0xFFFEF3C7)

private enum class NotificationCategoryFilter(val label: String) {
    ALL("Todas"),
    PAYMENTS_AND_BALANCE("Pagos y saldo"),
    BUDGET("Presupuestos"),
    SAVINGS("Ahorro"),
    RECURRING("Programadas"),
    SECURITY("Seguridad")
}

private data class NotificationVisualSpec(
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val categoryLabel: String
)

@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    initialTab: Int = 0,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // 0 = Bandeja de notificaciones, 1 = Configurar alertas push
    var activeTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var categoryFilter by rememberSaveable { mutableStateOf(NotificationCategoryFilter.ALL) }

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            if (eff is NotificationsEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    val openSettingsTab: () -> Unit = {
        if (state.preferences == null) viewModel.loadPreferences()
        activeTab = 1
    }

    if (activeTab == 1) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "notif_settings_hero") {
                NotificationsMidnightHero(
                    activeTab = activeTab,
                    unreadCount = state.unreadCount,
                    unreadOnly = state.unreadOnly,
                    isMarkingAll = state.isMarkingAll,
                    isCheckingAlerts = state.isCheckingAlerts,
                    onBack = onBack,
                    onSelectMainTab = { tab ->
                        if (tab == 1 && state.preferences == null) viewModel.loadPreferences()
                        activeTab = tab
                    },
                    onMarkAllRead = viewModel::markAllRead,
                    onCheckAlertsNow = viewModel::checkAlertsNow,
                    onSelectUnreadOnly = viewModel::setUnreadOnly
                )
            }
            item(key = "notif_settings_body") {
                val prefs = state.preferences
                if (prefs == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FinanzaLoadingState("Cargando configuración de alertas...")
                    }
                } else {
                    NotificationAlertSettingsContent(
                        initial = prefs,
                        isSaving = state.isSavingPrefs,
                        isCheckingAlerts = state.isCheckingAlerts,
                        onSave = { updated ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.savePreferences(updated)
                        },
                        onCheckNow = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.checkAlertsNow()
                        },
                        onFeedback = { msg ->
                            scope.launch { onShowMessage(msg) }
                        }
                    )
                }
            }
        }
        return
    }

    when (val content = state.contentState) {
        is UiState.Loading -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
            ) {
                NotificationsMidnightHero(
                    activeTab = activeTab,
                    unreadCount = state.unreadCount,
                    unreadOnly = state.unreadOnly,
                    isMarkingAll = state.isMarkingAll,
                    isCheckingAlerts = state.isCheckingAlerts,
                    onBack = onBack,
                    onSelectMainTab = { tab ->
                        if (tab == 1 && state.preferences == null) viewModel.loadPreferences()
                        activeTab = tab
                    },
                    onMarkAllRead = viewModel::markAllRead,
                    onCheckAlertsNow = viewModel::checkAlertsNow,
                    onSelectUnreadOnly = viewModel::setUnreadOnly
                )
                FinanzaLoadingState("Cargando alertas...")
            }
        }
        is UiState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
            ) {
                NotificationsMidnightHero(
                    activeTab = activeTab,
                    unreadCount = state.unreadCount,
                    unreadOnly = state.unreadOnly,
                    isMarkingAll = state.isMarkingAll,
                    isCheckingAlerts = state.isCheckingAlerts,
                    onBack = onBack,
                    onSelectMainTab = { tab ->
                        if (tab == 1 && state.preferences == null) viewModel.loadPreferences()
                        activeTab = tab
                    },
                    onMarkAllRead = viewModel::markAllRead,
                    onCheckAlertsNow = viewModel::checkAlertsNow,
                    onSelectUnreadOnly = viewModel::setUnreadOnly
                )
                FinanzaErrorState(content.message, onRetry = viewModel::refresh)
            }
        }
        is UiState.Empty -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .navigationBarsPadding()
            ) {
                NotificationsMidnightHero(
                    activeTab = activeTab,
                    unreadCount = state.unreadCount,
                    unreadOnly = state.unreadOnly,
                    isMarkingAll = state.isMarkingAll,
                    isCheckingAlerts = state.isCheckingAlerts,
                    onBack = onBack,
                    onSelectMainTab = { tab ->
                        if (tab == 1 && state.preferences == null) viewModel.loadPreferences()
                        activeTab = tab
                    },
                    onMarkAllRead = viewModel::markAllRead,
                    onCheckAlertsNow = viewModel::checkAlertsNow,
                    onSelectUnreadOnly = viewModel::setUnreadOnly
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NotificationsEmptyBentoCard(
                        isUnreadFilter = state.unreadOnly,
                        onOpenPreferences = openSettingsTab
                    )
                }
            }
        }
        is UiState.Success -> {
            val filteredItems = remember(content.data, categoryFilter) {
                when (categoryFilter) {
                    NotificationCategoryFilter.ALL -> content.data
                    NotificationCategoryFilter.PAYMENTS_AND_BALANCE -> content.data.filter {
                        it.notificationType == "PAYMENT_UPCOMING" || it.notificationType == "NEGATIVE_BALANCE"
                    }
                    NotificationCategoryFilter.BUDGET -> content.data.filter { it.notificationType.startsWith("BUDGET") }
                    NotificationCategoryFilter.SAVINGS -> content.data.filter { it.notificationType.startsWith("SAVINGS") }
                    NotificationCategoryFilter.RECURRING -> content.data.filter { it.notificationType.startsWith("RECURRING") }
                    NotificationCategoryFilter.SECURITY -> content.data.filter { it.notificationType.startsWith("SECURITY") }
                }
            }
            val groupedByDay = remember(filteredItems) {
                filteredItems.groupBy { item ->
                    DateTimeUtils.extractLocalDate(item.createdAt)
                }.entries.toList()
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Hero Midnight Glass con pestañas Bandeja / Configurar alertas
                item(key = "notif_hero") {
                    NotificationsMidnightHero(
                        activeTab = activeTab,
                        unreadCount = state.unreadCount,
                        unreadOnly = state.unreadOnly,
                        isMarkingAll = state.isMarkingAll,
                        isCheckingAlerts = state.isCheckingAlerts,
                        onBack = onBack,
                        onSelectMainTab = { tab ->
                            if (tab == 1 && state.preferences == null) viewModel.loadPreferences()
                            activeTab = tab
                        },
                        onMarkAllRead = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.markAllRead()
                        },
                        onCheckAlertsNow = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.checkAlertsNow()
                        },
                        onSelectUnreadOnly = viewModel::setUnreadOnly
                    )
                }

                // 2. Filtros rápidos por categoría de alerta
                item(key = "notif_category_filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NotificationCategoryFilter.entries.forEach { cat ->
                            val selected = categoryFilter == cat
                            val bg by animateColorAsState(
                                targetValue = if (selected) NotifMidnightNavy else Color.White,
                                animationSpec = tween(200),
                                label = "notifCatBg"
                            )
                            val fg by animateColorAsState(
                                targetValue = if (selected) Color.White else NotifInkTitle,
                                animationSpec = tween(200),
                                label = "notifCatFg"
                            )
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { categoryFilter = cat },
                                shape = RoundedCornerShape(50),
                                color = bg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) NotifMidnightNavy else NotifCardBorder
                                )
                            ) {
                                Text(
                                    text = cat.label,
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

                // 3. Listado agrupado por día o estado vacío del filtro
                if (filteredItems.isEmpty()) {
                    item(key = "notif_filter_empty") {
                        Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, NotifCardBorder)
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
                                            .background(NotifIceBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsNone,
                                            contentDescription = null,
                                            tint = NotifCobalt,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Sin alertas de ${categoryFilter.label.lowercase(Locale.forLanguageTag("es-PE"))}",
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = NotifInkTitle
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Prueba cambiar el filtro para ver otras notificaciones.",
                                        fontSize = 12.sp,
                                        color = NotifInkMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                } else {
                    groupedByDay.forEachIndexed { groupIdx, (date, dayItems) ->
                        item(key = "notif_day_${date?.toString() ?: groupIdx}") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (date != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = DateTimeUtils.formatDayGroupHeader(date)
                                                .uppercase(Locale.forLanguageTag("es-PE")),
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.8.sp,
                                            color = Color(0xFF64748B)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(1.dp)
                                                .background(Color(0xFFE3ECFA))
                                        )
                                    }
                                }

                                dayItems.forEach { item ->
                                    NotificationBentoCard(
                                        item = item,
                                        groupedByDay = date != null,
                                        onClick = {
                                            if (!item.isRead) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            viewModel.markAsRead(item)
                                        }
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

@Composable
private fun NotificationsMidnightHero(
    activeTab: Int,
    unreadCount: Long,
    unreadOnly: Boolean,
    isMarkingAll: Boolean,
    isCheckingAlerts: Boolean,
    onBack: () -> Unit,
    onSelectMainTab: (Int) -> Unit,
    onMarkAllRead: () -> Unit,
    onCheckAlertsNow: () -> Unit,
    onSelectUnreadOnly: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(NotifMidnightDeep, NotifMidnightNavy, NotifCobalt, NotifAzure)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NotifSkyGlow.copy(alpha = 0.34f),
                        NotifAzure.copy(alpha = 0.10f),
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
            // Top bar: back + título + botón verificar alertas
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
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

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeTab == 1) "ALERTAS PUSH Y AVISOS" else "CENTRO DE ALERTAS",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp,
                        color = Color(0xFFBAE6FD)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = if (activeTab == 1) "Configurar alertas" else "Notificaciones",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        color = Color.White
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                        .clickable(enabled = !isCheckingAlerts, onClick = onCheckAlertsNow),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCheckingAlerts) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Verificar alertas ahora",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Pestañas principales: Bandeja | Configurar alertas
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
                    val inboxLabel = if (unreadCount > 0) "Bandeja ($unreadCount)" else "Bandeja"
                    listOf(0 to inboxLabel, 1 to "Configurar alertas").forEach { (tabIdx, label) ->
                        val selected = activeTab == tabIdx
                        val bg by animateColorAsState(
                            targetValue = if (selected) Color.White else Color.Transparent,
                            animationSpec = tween(200),
                            label = "notifMainTabBg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) NotifMidnightNavy else Color.White.copy(alpha = 0.86f),
                            animationSpec = tween(200),
                            label = "notifMainTabFg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bg)
                                .clickable { onSelectMainTab(tabIdx) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = fg,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (activeTab == 0) {
                Spacer(modifier = Modifier.height(12.dp))

                // Banner de estado de bandeja + botón Marcar todas leídas
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        if (unreadCount > 0) Color(0xFFFB7185).copy(alpha = 0.22f)
                                        else Color(0xFF34D399).copy(alpha = 0.22f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (unreadCount > 0) Icons.Rounded.Notifications else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (unreadCount > 0) Color(0xFFFECDD3) else Color(0xFFA7F3D0),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = when {
                                        unreadCount == 0L -> "Todo al día"
                                        unreadCount == 1L -> "1 alerta sin leer"
                                        else -> "$unreadCount alertas sin leer"
                                    },
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Pagos próximos, saldo negativo y metas",
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.74f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (unreadCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = !isMarkingAll, onClick = onMarkAllRead),
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (isMarkingAll) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(13.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.DoneAll,
                                            contentDescription = null,
                                            tint = Color(0xFFBAE6FD),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = "Leer todo",
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Sub-filtro Todas / No leídas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val unreadLabel = if (unreadCount > 0) "Solo sin leer ($unreadCount)" else "Solo sin leer"
                    listOf(false to "Todas", true to unreadLabel).forEach { (onlyUnread, label) ->
                        val selected = unreadOnly == onlyUnread
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectUnreadOnly(onlyUnread) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) Color.White.copy(alpha = 0.40f) else Color.White.copy(alpha = 0.14f)
                            )
                        ) {
                            Text(
                                text = label,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationBentoCard(
    item: NotificationItem,
    groupedByDay: Boolean,
    onClick: () -> Unit
) {
    val visual = remember(item.notificationType) { notificationVisualSpec(item.notificationType) }
    val isUnread = !item.isRead
    val shape = RoundedCornerShape(22.dp)
    val timeText = remember(item.createdAt, groupedByDay) {
        if (groupedByDay) {
            DateTimeUtils.formatTimeOnly(item.createdAt).ifBlank {
                DateTimeUtils.formatInstantCompact(item.createdAt)
            }
        } else {
            DateTimeUtils.formatInstantCompact(item.createdAt)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isUnread) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = shape,
                        ambientColor = NotifCobalt.copy(alpha = 0.10f),
                        spotColor = NotifCobalt.copy(alpha = 0.14f)
                    )
                } else Modifier
            )
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (isUnread) Color.White else Color(0xFFF7FAFF),
        border = BorderStroke(
            width = if (isUnread) 1.2.dp else 1.dp,
            color = if (isUnread) NotifIceBorder else NotifSoftBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Medallón semántico squircle
            Box(modifier = Modifier.size(44.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(visual.bg)
                        .border(1.dp, visual.tint.copy(alpha = 0.22f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = null,
                        tint = visual.tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (isUnread) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(1.5.dp)
                            .clip(CircleShape)
                            .background(NotifCobalt)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Fila superior: etiqueta de categoría + hora
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = visual.bg
                        ) {
                            Text(
                                text = visual.categoryLabel,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = visual.tint,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (isUnread) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NotifIceBg
                            ) {
                                Text(
                                    text = "Nueva",
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NotifCobalt,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color(0xFF7B8CA8)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = item.title,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.sp,
                    fontWeight = if (isUnread) FontWeight.ExtraBold else FontWeight.Bold,
                    color = if (isUnread) NotifInkTitle else NotifInkTitle.copy(alpha = 0.78f),
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = NotifInkMuted,
                    lineHeight = 17.sp
                )

                if (isUnread) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = null,
                            tint = NotifAzure,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Toca para marcar como leída",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NotifAzure
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationsEmptyBentoCard(
    isUnreadFilter: Boolean,
    onOpenPreferences: () -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = NotifMidnightNavy.copy(alpha = 0.08f),
                spotColor = NotifMidnightNavy.copy(alpha = 0.11f)
            ),
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, NotifCardBorder)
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
                    .background(if (isUnreadFilter) NotifEmeraldBg else NotifIceBg)
                    .border(
                        1.dp,
                        if (isUnreadFilter) NotifEmerald.copy(alpha = 0.25f) else NotifIceBorder,
                        RoundedCornerShape(20.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isUnreadFilter) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsNone,
                    contentDescription = null,
                    tint = if (isUnreadFilter) NotifEmerald else NotifCobalt,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (isUnreadFilter) "Estás al día" else "Sin notificaciones aún",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = NotifInkTitle
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isUnreadFilter) {
                    "No tienes alertas pendientes por revisar en este momento."
                } else {
                    "Las alertas de presupuestos, ahorro, operaciones recurrentes y seguridad aparecerán aquí."
                },
                style = MaterialTheme.typography.bodySmall,
                color = NotifInkMuted,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(18.dp))
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenPreferences),
                shape = RoundedCornerShape(50),
                color = NotifIceBg,
                border = BorderStroke(1.dp, NotifIceBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = NotifCobalt,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Configurar preferencias",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = NotifMidnightNavy
                    )
                }
            }
        }
    }
}

private fun notificationVisualSpec(type: String): NotificationVisualSpec = when {
    type == "NEGATIVE_BALANCE" -> NotificationVisualSpec(
        icon = Icons.Rounded.WarningAmber,
        tint = NotifRose,
        bg = NotifRoseBg,
        categoryLabel = "Saldo negativo"
    )
    type == "PAYMENT_UPCOMING" -> NotificationVisualSpec(
        icon = Icons.Rounded.EventAvailable,
        tint = NotifAmber,
        bg = NotifAmberBg,
        categoryLabel = "Pago próximo"
    )
    type.startsWith("BUDGET") && type.contains("EXCEEDED") -> NotificationVisualSpec(
        icon = Icons.Rounded.AccountBalanceWallet,
        tint = NotifRose,
        bg = NotifRoseBg,
        categoryLabel = "Presupuesto"
    )
    type.startsWith("BUDGET") -> NotificationVisualSpec(
        icon = Icons.Rounded.AccountBalanceWallet,
        tint = NotifAmber,
        bg = NotifAmberBg,
        categoryLabel = "Presupuesto"
    )
    type.startsWith("SAVINGS") -> NotificationVisualSpec(
        icon = Icons.Rounded.Savings,
        tint = NotifEmerald,
        bg = NotifEmeraldBg,
        categoryLabel = "Ahorro"
    )
    type.startsWith("RECURRING") -> NotificationVisualSpec(
        icon = Icons.Rounded.Autorenew,
        tint = Color(0xFF0284C7),
        bg = Color(0xFFE0F2FE),
        categoryLabel = "Programada"
    )
    type.startsWith("SECURITY") -> NotificationVisualSpec(
        icon = Icons.Rounded.Security,
        tint = NotifRose,
        bg = NotifRoseBg,
        categoryLabel = "Seguridad"
    )
    else -> NotificationVisualSpec(
        icon = Icons.Rounded.Notifications,
        tint = NotifCobalt,
        bg = NotifIceBg,
        categoryLabel = "Sistema"
    )
}
