package com.finanza.presentation.notifications

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.notifications.FinanzaNotificationHelper
import com.finanza.domain.model.NotificationPreferences
import java.util.Locale

private val leadDayPresets = listOf(
    0 to "Mismo día",
    1 to "1 día antes",
    3 to "3 días antes",
    7 to "1 semana antes",
    14 to "2 semanas"
)

/**
 * Pantalla completa de configuración de alertas Push (permiso nativo del dispositivo,
 * prueba push en 1 toque, anticipación flexible de 0 a 30 días, alertas por saldo negativo,
 * pagos de préstamos/tarjetas, operaciones programadas, presupuestos y ahorro).
 */
@Composable
internal fun NotificationAlertSettingsContent(
    initial: NotificationPreferences,
    isSaving: Boolean,
    isCheckingAlerts: Boolean,
    onSave: (NotificationPreferences) -> Unit,
    onCheckNow: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var prefs by remember(initial) { mutableStateOf(initial) }
    var hasSystemPushPermission by remember {
        mutableStateOf(FinanzaNotificationHelper.hasPushPermission(context))
    }

    // Actualiza el estado del permiso si el usuario vuelve desde Ajustes de Android
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasSystemPushPermission = FinanzaNotificationHelper.hasPushPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasSystemPushPermission = FinanzaNotificationHelper.hasPushPermission(context)
        if (granted && hasSystemPushPermission) {
            onFeedback("Permiso de notificaciones push activado")
        } else {
            FinanzaNotificationHelper.openSystemNotificationSettings(context)
        }
    }

    val requestPushPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            FinanzaNotificationHelper.openSystemNotificationSettings(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Estado de notificaciones Push en el dispositivo + botón Probar push
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = NotifMidnightNavy.copy(alpha = 0.08f),
                    spotColor = NotifMidnightNavy.copy(alpha = 0.10f)
                ),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(
                1.dp,
                if (hasSystemPushPermission) NotifEmerald.copy(alpha = 0.30f) else NotifAmber.copy(alpha = 0.45f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (hasSystemPushPermission) NotifEmeraldBg else NotifAmberBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (hasSystemPushPermission) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.NotificationsOff
                            },
                            contentDescription = null,
                            tint = if (hasSystemPushPermission) NotifEmerald else NotifAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasSystemPushPermission) {
                                "Push activo en este dispositivo"
                            } else {
                                "Activa las notificaciones push"
                            },
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NotifInkTitle
                        )
                        Text(
                            text = if (hasSystemPushPermission) {
                                "Recibirás avisos emergentes en la barra del teléfono incluso con la app cerrada."
                            } else {
                                "Otorga el permiso de Android para recibir alertas de pagos próximos y saldo negativo."
                            },
                            fontSize = 11.5.sp,
                            color = NotifInkMuted,
                            lineHeight = 16.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!hasSystemPushPermission) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = requestPushPermission),
                            shape = RoundedCornerShape(50),
                            color = NotifCobalt
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Permitir push",
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    val sent = FinanzaNotificationHelper.showTestNotification(
                                        context = context,
                                        leadDays = prefs.recurringReminderDaysBefore
                                    )
                                    onFeedback(
                                        if (sent) "Notificación push de prueba enviada"
                                        else "Activa el permiso de notificaciones en Ajustes"
                                    )
                                },
                            shape = RoundedCornerShape(50),
                            color = NotifIceBg,
                            border = BorderStroke(1.dp, NotifIceBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, null, tint = NotifCobalt, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Probar push",
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NotifCobalt
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = !isCheckingAlerts, onClick = onCheckNow),
                        shape = RoundedCornerShape(50),
                        color = NotifSoftSurface,
                        border = BorderStroke(1.dp, NotifCardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isCheckingAlerts) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    color = NotifCobalt,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Rounded.CheckCircle, null, tint = NotifInkTitle, modifier = Modifier.size(14.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Verificar ahora",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NotifInkTitle
                            )
                        }
                    }
                }
            }
        }

        // 2. Cuándo avisarte antes de cada pago (1 día antes, 1 semana antes, etc.)
        AlertSettingsCard(title = "Anticipación de avisos de pago") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(NotifIceBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Schedule, null, tint = NotifCobalt, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "¿Con cuánta anticipación avisarte?",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NotifInkTitle
                        )
                        Text(
                            text = buildLeadDaysExplanation(prefs.recurringReminderDaysBefore),
                            fontSize = 11.5.sp,
                            color = NotifCobalt,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 15.sp
                        )
                    }
                }

                // Presets rápidos (Mismo día, 1 día antes, 3 días, 1 semana antes, 2 semanas)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    leadDayPresets.forEach { (days, label) ->
                        val selected = prefs.recurringReminderDaysBefore == days
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    prefs = prefs.copy(recurringReminderDaysBefore = days)
                                },
                            shape = RoundedCornerShape(50),
                            color = if (selected) NotifCobalt else Color.White,
                            border = BorderStroke(1.dp, if (selected) NotifCobalt else NotifCardBorder)
                        ) {
                            Text(
                                text = label,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else NotifInkTitle,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Ajuste exacto personalizado (0 a 30 días)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Personalizado (0 a 30 días)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = NotifInkMuted
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.dp, NotifCardBorder, CircleShape)
                                .clickable(enabled = prefs.recurringReminderDaysBefore > 0) {
                                    prefs = prefs.copy(
                                        recurringReminderDaysBefore = (prefs.recurringReminderDaysBefore - 1).coerceAtLeast(0)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Disminuir días",
                                tint = if (prefs.recurringReminderDaysBefore > 0) NotifCobalt else Color(0xFFB0BDD4),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = NotifIceBg,
                            border = BorderStroke(1.dp, NotifIceBorder)
                        ) {
                            Text(
                                text = when (prefs.recurringReminderDaysBefore) {
                                    0 -> "Hoy (0)"
                                    1 -> "1 día"
                                    7 -> "7 días (1 sem.)"
                                    else -> "${prefs.recurringReminderDaysBefore} días"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = NotifCobalt,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.dp, NotifCardBorder, CircleShape)
                                .clickable(enabled = prefs.recurringReminderDaysBefore < 30) {
                                    prefs = prefs.copy(
                                        recurringReminderDaysBefore = (prefs.recurringReminderDaysBefore + 1).coerceAtMost(30)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Aumentar días",
                                tint = if (prefs.recurringReminderDaysBefore < 30) NotifCobalt else Color(0xFFB0BDD4),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Alertas financieras y de pagos
        AlertSettingsCard(title = "Qué alertas deseas recibir") {
            AlertToggleRow(
                title = "Saldo en negativo",
                subtitle = "Aviso push inmediato cuando una cuenta o tu balance quede en negativo",
                checked = prefs.negativeBalanceAlertsEnabled,
                onCheckedChange = { prefs = prefs.copy(negativeBalanceAlertsEnabled = it) }
            )
            AlertSettingsDivider()
            AlertToggleRow(
                title = "Pagos de préstamos y tarjetas",
                subtitle = "Recordatorios antes de tus cuotas de préstamos y vencimientos de tarjeta",
                checked = prefs.creditPaymentAlertsEnabled,
                onCheckedChange = { prefs = prefs.copy(creditPaymentAlertsEnabled = it) }
            )
            AlertSettingsDivider()
            AlertToggleRow(
                title = "Operaciones programadas",
                subtitle = "Pagos fijos, quincenales, cada 15 días, puntuales, Grati y CTS",
                checked = prefs.recurringRemindersEnabled,
                onCheckedChange = { prefs = prefs.copy(recurringRemindersEnabled = it) }
            )
            AlertSettingsDivider()
            AlertToggleRow(
                title = "Alertas de presupuesto",
                subtitle = "Avisos al 50%, 80%, 100% o cuando superes tu presupuesto",
                checked = prefs.budgetAlertsEnabled,
                onCheckedChange = { prefs = prefs.copy(budgetAlertsEnabled = it) }
            )
            AlertSettingsDivider()
            AlertToggleRow(
                title = "Objetivos de ahorro",
                subtitle = "Hitos de progreso y metas completadas",
                checked = prefs.savingsAlertsEnabled,
                onCheckedChange = { prefs = prefs.copy(savingsAlertsEnabled = it) }
            )
        }

        // 4. Resúmenes periódicos
        AlertSettingsCard(title = "Resúmenes periódicos") {
            AlertToggleRow(
                title = "Resumen semanal",
                subtitle = "Balance de ingresos y gastos cada semana",
                checked = prefs.weeklySummaryEnabled,
                onCheckedChange = { prefs = prefs.copy(weeklySummaryEnabled = it) }
            )
            AlertSettingsDivider()
            AlertToggleRow(
                title = "Resumen mensual",
                subtitle = "Cierre financiero y evolución de tu patrimonio",
                checked = prefs.monthlySummaryEnabled,
                onCheckedChange = { prefs = prefs.copy(monthlySummaryEnabled = it) }
            )
        }

        // 5. Canales de entrega
        AlertSettingsCard(title = "Canales de notificación") {
            AlertToggleRow(
                title = "Notificaciones Push en el celular",
                subtitle = "Alertas emergentes con sonido y sincronización automática en segundo plano",
                checked = prefs.pushNotificationsEnabled,
                onCheckedChange = { enabled ->
                    prefs = prefs.copy(pushNotificationsEnabled = enabled)
                    if (enabled && !hasSystemPushPermission) {
                        requestPushPermission()
                    }
                }
            )
            AlertSettingsDivider()
            AlertToggleRow(
                title = "Alertas por correo electrónico",
                subtitle = "Copias de alertas importantes enviadas a tu email",
                checked = prefs.emailNotificationsEnabled,
                onCheckedChange = { prefs = prefs.copy(emailNotificationsEnabled = it) }
            )
        }

        // 6. CTA Guardar configuración
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = NotifCobalt.copy(alpha = 0.28f),
                    spotColor = NotifCobalt.copy(alpha = 0.34f)
                )
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(NotifMidnightDeep, NotifCobalt, NotifAzure)))
                .clickable(enabled = !isSaving) { onSave(prefs) },
            contentAlignment = Alignment.Center
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.4.dp
                )
            } else {
                Text(
                    text = "Guardar configuración de alertas",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun AlertSettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(Locale.forLanguageTag("es-PE")),
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.9.sp,
            color = NotifInkMuted,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(1.dp, NotifCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp, vertical = 8.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun AlertToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = NotifInkTitle
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = NotifInkMuted,
                lineHeight = 15.sp
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NotifCobalt,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFD5E1F2),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun AlertSettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0xFFEAF0FA))
    )
}

private fun buildLeadDaysExplanation(days: Int): String = when (days) {
    0 -> "Te avisaremos el mismo día de vencimiento de cada pago."
    1 -> "Te avisaremos 1 día antes y el mismo día del vencimiento."
    7 -> "Te avisaremos 1 semana antes y 1 día antes del vencimiento."
    14 -> "Te avisaremos 2 semanas antes y 1 día antes del vencimiento."
    else -> "Te avisaremos $days días antes y 1 día antes de cada pago."
}
