package com.finanza.core.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.finanza.MainActivity
import com.finanza.R
import com.finanza.domain.model.NotificationItem
import com.finanza.presentation.navigation.FinanzaRoutes

/**
 * Helper nativo para notificaciones Push locales de Android (canales de alta prioridad,
 * heads-up banners, verificación de permiso Android 13+ y apertura directa a Notificaciones).
 */
object FinanzaNotificationHelper {

    const val CHANNEL_URGENT_ALERTS = "akafyn_urgent_alerts"
    const val CHANNEL_UPCOMING_PAYMENTS = "akafyn_upcoming_payments"
    const val CHANNEL_GENERAL_ALERTS = "akafyn_general_alerts"

    const val EXTRA_OPEN_ROUTE = "akafyn_open_route"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val urgentChannel = NotificationChannel(
            CHANNEL_URGENT_ALERTS,
            "Alertas urgentes y saldo negativo",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos inmediatos por saldo en negativo, presupuestos excedidos o cargos fallidos."
            enableVibration(true)
            setShowBadge(true)
        }

        val paymentsChannel = NotificationChannel(
            CHANNEL_UPCOMING_PAYMENTS,
            "Pagos próximos y vencimientos",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Recordatorios antes de tus pagos programados, cuotas de préstamos y tarjetas."
            enableVibration(true)
            setShowBadge(true)
        }

        val generalChannel = NotificationChannel(
            CHANNEL_GENERAL_ALERTS,
            "Presupuestos, ahorro y resúmenes",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Avances de presupuesto, metas de ahorro y resúmenes financieros."
            setShowBadge(true)
        }

        manager.createNotificationChannels(listOf(urgentChannel, paymentsChannel, generalChannel))
    }

    fun hasPushPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun openSystemNotificationSettings(context: Context) {
        val intent = Intent().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            } else {
                action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                data = android.net.Uri.fromParts("package", context.packageName, null)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    @SuppressLint("MissingPermission")
    fun showNotification(context: Context, item: NotificationItem): Boolean {
        if (!hasPushPermission(context)) return false
        ensureChannels(context)

        val channelId = resolveChannelId(item.notificationType)
        val priority = if (channelId == CHANNEL_GENERAL_ALERTS) {
            NotificationCompat.PRIORITY_DEFAULT
        } else {
            NotificationCompat.PRIORITY_HIGH
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ROUTE, FinanzaRoutes.NOTIFICATIONS)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            item.id.toInt().and(0x7FFFFFFF),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(item.title)
            .setContentText(item.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(item.body))
            .setSubText(resolveSubText(item.notificationType))
            .setPriority(priority)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        val notifId = (10_000 + (item.id % 900_000)).toInt()
        NotificationManagerCompat.from(context).notify(notifId, notification)
        return true
    }

    @SuppressLint("MissingPermission")
    fun showTestNotification(context: Context, leadDays: Int): Boolean {
        if (!hasPushPermission(context)) return false
        ensureChannels(context)

        val leadLabel = when (leadDays) {
            0 -> "el mismo día de cada vencimiento"
            1 -> "1 día antes de cada pago"
            7 -> "1 semana antes de cada pago"
            14 -> "2 semanas antes de cada pago"
            else -> "$leadDays días antes de cada pago"
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ROUTE, FinanzaRoutes.NOTIFICATION_SETTINGS)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            999_001,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = "Tus alertas push de Akafyn están activas. Te avisaremos $leadLabel y al instante si alguna cuenta queda en negativo."
        val notification = NotificationCompat.Builder(context, CHANNEL_UPCOMING_PAYMENTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Akafyn · Notificaciones Push activas")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSubText("Prueba de alerta")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(999_001, notification)
        return true
    }

    private fun resolveChannelId(type: String): String = when (type) {
        "NEGATIVE_BALANCE",
        "BUDGET_EXCEEDED",
        "BUDGET_100",
        "RECURRING_FAILED",
        "SECURITY_ALERT" -> CHANNEL_URGENT_ALERTS

        "PAYMENT_UPCOMING",
        "RECURRING_UPCOMING",
        "RECURRING_EXECUTED" -> CHANNEL_UPCOMING_PAYMENTS

        else -> CHANNEL_GENERAL_ALERTS
    }

    private fun resolveSubText(type: String): String = when {
        type == "NEGATIVE_BALANCE" -> "Saldo negativo"
        type == "PAYMENT_UPCOMING" -> "Pago próximo"
        type.startsWith("RECURRING") -> "Operación programada"
        type.startsWith("BUDGET") -> "Presupuesto"
        type.startsWith("SAVINGS") -> "Ahorro"
        type.startsWith("SECURITY") -> "Seguridad"
        else -> "Akafyn"
    }
}
