package com.finanza.notification.service

import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.response.PageResponse
import com.finanza.notification.dto.NotificationDto
import com.finanza.notification.dto.NotificationPreferenceDto
import com.finanza.notification.dto.UnreadCountDto
import com.finanza.notification.dto.UpdateNotificationPreferencesRequest
import com.finanza.notification.entity.NotificationEntity
import com.finanza.notification.entity.NotificationPreferenceEntity
import com.finanza.notification.entity.NotificationType
import com.finanza.notification.repository.NotificationPreferenceRepository
import com.finanza.notification.repository.NotificationRepository
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class NotificationService(
    private val notificationRepository: NotificationRepository,
    private val preferenceRepository: NotificationPreferenceRepository
) {

    @Transactional(readOnly = true)
    fun listNotifications(userId: Long, unreadOnly: Boolean, page: Int, size: Int): PageResponse<NotificationDto> {
        val pageable = PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 100))
        val pageData = if (unreadOnly) {
            notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId, pageable)
        } else {
            notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
        }
        return PageResponse.from(pageData) { it.toDto() }
    }

    @Transactional(readOnly = true)
    fun countUnread(userId: Long): UnreadCountDto =
        UnreadCountDto(notificationRepository.countByUserIdAndIsReadFalse(userId))

    @Transactional
    fun markAsRead(userId: Long, notificationId: Long): NotificationDto {
        val notif = notificationRepository.findByIdAndUserId(notificationId, userId)
            ?: throw ResourceNotFoundException("Notificación no encontrada")
        if (!notif.isRead) {
            notif.isRead = true
            notif.readAt = Instant.now()
            notificationRepository.save(notif)
        }
        return notif.toDto()
    }

    @Transactional
    fun markAllAsRead(userId: Long): Int =
        notificationRepository.markAllAsRead(userId, Instant.now())

    @Transactional
    fun getPreferences(userId: Long): NotificationPreferenceDto {
        val prefs = preferenceRepository.findByUserId(userId)
            ?: preferenceRepository.save(NotificationPreferenceEntity(userId = userId))
        return prefs.toDto()
    }

    @Transactional
    fun updatePreferences(userId: Long, request: UpdateNotificationPreferencesRequest): NotificationPreferenceDto {
        val prefs = preferenceRepository.findByUserId(userId)
            ?: NotificationPreferenceEntity(userId = userId)

        prefs.budgetAlertsEnabled = request.budgetAlertsEnabled
        prefs.savingsAlertsEnabled = request.savingsAlertsEnabled
        prefs.negativeBalanceAlertsEnabled = request.negativeBalanceAlertsEnabled
        prefs.recurringRemindersEnabled = request.recurringRemindersEnabled
        prefs.creditPaymentAlertsEnabled = request.creditPaymentAlertsEnabled
        prefs.weeklySummaryEnabled = request.weeklySummaryEnabled
        prefs.monthlySummaryEnabled = request.monthlySummaryEnabled
        prefs.emailNotificationsEnabled = request.emailNotificationsEnabled
        prefs.pushNotificationsEnabled = request.pushNotificationsEnabled
        prefs.recurringReminderDaysBefore = request.recurringReminderDaysBefore
        prefs.updatedAt = Instant.now()

        return preferenceRepository.save(prefs).toDto()
    }

    @Transactional
    fun dispatchOnceSince(
        userId: Long,
        type: NotificationType,
        title: String,
        body: String,
        referenceEntity: String,
        referenceId: Long?,
        since: Instant
    ): NotificationEntity? {
        if (notificationRepository.existsByUserIdAndNotificationTypeAndReferenceEntityAndReferenceIdAndCreatedAtGreaterThanEqual(
                userId = userId,
                notificationType = type,
                referenceEntity = referenceEntity,
                referenceId = referenceId,
                createdAt = since
            )
        ) {
            return null
        }
        return dispatch(
            userId = userId,
            type = type,
            title = title,
            body = body,
            referenceEntity = referenceEntity,
            referenceId = referenceId
        )
    }

    @Transactional
    fun dispatch(
        userId: Long,
        type: NotificationType,
        title: String,
        body: String,
        referenceEntity: String? = null,
        referenceId: Long? = null
    ): NotificationEntity? {
        val prefs = preferenceRepository.findByUserId(userId)
        val enabled = when (type) {
            NotificationType.BUDGET_50,
            NotificationType.BUDGET_80,
            NotificationType.BUDGET_100,
            NotificationType.BUDGET_EXCEEDED -> prefs?.budgetAlertsEnabled ?: true

            NotificationType.SAVINGS_MILESTONE,
            NotificationType.SAVINGS_COMPLETED -> prefs?.savingsAlertsEnabled ?: true

            NotificationType.NEGATIVE_BALANCE -> prefs?.negativeBalanceAlertsEnabled ?: true

            NotificationType.RECURRING_UPCOMING,
            NotificationType.RECURRING_EXECUTED,
            NotificationType.RECURRING_FAILED -> prefs?.recurringRemindersEnabled ?: true

            NotificationType.PAYMENT_UPCOMING -> prefs?.creditPaymentAlertsEnabled ?: true

            NotificationType.FINANCIAL_SUMMARY -> (prefs?.weeklySummaryEnabled ?: true) || (prefs?.monthlySummaryEnabled ?: true)
            NotificationType.SECURITY_ALERT,
            NotificationType.SYSTEM -> true
        }

        if (!enabled) return null

        return notificationRepository.save(
            NotificationEntity(
                userId = userId,
                notificationType = type,
                title = title.take(140),
                body = body,
                referenceEntity = referenceEntity,
                referenceId = referenceId
            )
        )
    }

    private fun NotificationEntity.toDto(): NotificationDto = NotificationDto(
        id = requireNotNull(id),
        notificationType = notificationType,
        title = title,
        body = body,
        referenceEntity = referenceEntity,
        referenceId = referenceId,
        isRead = isRead,
        readAt = readAt,
        createdAt = createdAt
    )

    private fun NotificationPreferenceEntity.toDto(): NotificationPreferenceDto = NotificationPreferenceDto(
        budgetAlertsEnabled = budgetAlertsEnabled,
        savingsAlertsEnabled = savingsAlertsEnabled,
        negativeBalanceAlertsEnabled = negativeBalanceAlertsEnabled,
        recurringRemindersEnabled = recurringRemindersEnabled,
        creditPaymentAlertsEnabled = creditPaymentAlertsEnabled,
        weeklySummaryEnabled = weeklySummaryEnabled,
        monthlySummaryEnabled = monthlySummaryEnabled,
        emailNotificationsEnabled = emailNotificationsEnabled,
        pushNotificationsEnabled = pushNotificationsEnabled,
        recurringReminderDaysBefore = recurringReminderDaysBefore
    )
}
