package com.finanza.notification.dto

import com.finanza.notification.entity.NotificationType
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import java.time.Instant

data class NotificationDto(
    val id: Long,
    val notificationType: NotificationType,
    val title: String,
    val body: String,
    val referenceEntity: String?,
    val referenceId: Long?,
    val isRead: Boolean,
    val readAt: Instant?,
    val createdAt: Instant
)

data class UnreadCountDto(
    val unreadCount: Long
)

data class NotificationPreferenceDto(
    val budgetAlertsEnabled: Boolean,
    val savingsAlertsEnabled: Boolean,
    val negativeBalanceAlertsEnabled: Boolean = true,
    val recurringRemindersEnabled: Boolean,
    val creditPaymentAlertsEnabled: Boolean = true,
    val weeklySummaryEnabled: Boolean,
    val monthlySummaryEnabled: Boolean,
    val emailNotificationsEnabled: Boolean,
    val pushNotificationsEnabled: Boolean,
    val recurringReminderDaysBefore: Int
)

data class UpdateNotificationPreferencesRequest(
    val budgetAlertsEnabled: Boolean,
    val savingsAlertsEnabled: Boolean,
    val negativeBalanceAlertsEnabled: Boolean = true,
    val recurringRemindersEnabled: Boolean,
    val creditPaymentAlertsEnabled: Boolean = true,
    val weeklySummaryEnabled: Boolean,
    val monthlySummaryEnabled: Boolean,
    val emailNotificationsEnabled: Boolean,
    val pushNotificationsEnabled: Boolean,

    @field:Min(value = 0, message = "Los días de anticipación no pueden ser negativos")
    @field:Max(value = 30, message = "Los días de anticipación no pueden exceder 30")
    val recurringReminderDaysBefore: Int = 1
)

data class AlertCheckResultDto(
    val generatedCount: Int,
    val unreadCount: Long,
    val unreadNotifications: List<NotificationDto>
)
