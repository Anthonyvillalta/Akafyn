package com.finanza.core.notifications

import android.content.Context
import com.finanza.core.common.AppResult
import com.finanza.core.datastore.UserPreferencesDataStore
import com.finanza.core.security.SessionManager
import com.finanza.domain.model.AlertCheckResult
import com.finanza.domain.model.NotificationPreferences
import com.finanza.domain.repository.NotificationRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordina la verificación periódica y en primer plano de alertas desde el backend,
 * respetando las preferencias del usuario y evitando duplicar notificaciones push locales.
 */
@Singleton
class NotificationSyncCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessionManager: SessionManager,
    private val notificationRepository: NotificationRepository,
    private val preferencesDataStore: UserPreferencesDataStore
) {
    private val syncMutex = Mutex()

    suspend fun syncNow(triggerServerCheck: Boolean = true): AlertCheckResult? = syncMutex.withLock {
        val session = sessionManager.currentSession()
        if (!session.isAuthenticated) {
            NotificationSyncWorker.cancelPeriodicSync(context)
            return@withLock null
        }

        val prefsRes = notificationRepository.getPreferences()
        val prefs = (prefsRes as? AppResult.Success)?.data
        val pushEnabled = prefs?.pushNotificationsEnabled ?: true

        if (pushEnabled) {
            NotificationSyncWorker.schedulePeriodicSync(context)
        } else {
            NotificationSyncWorker.cancelPeriodicSync(context)
        }

        val checkResult: AlertCheckResult? = if (triggerServerCheck) {
            when (val res = notificationRepository.checkAlertsNow()) {
                is AppResult.Success -> res.data
                is AppResult.Error -> fallbackUnreadSnapshot()
            }
        } else {
            fallbackUnreadSnapshot()
        }

        if (checkResult != null && pushEnabled && FinanzaNotificationHelper.hasPushPermission(context)) {
            deliverNewPushNotifications(checkResult)
        }

        checkResult
    }

    suspend fun onPreferencesUpdated(prefs: NotificationPreferences): AlertCheckResult? {
        if (prefs.pushNotificationsEnabled) {
            NotificationSyncWorker.schedulePeriodicSync(context)
            return syncNow(triggerServerCheck = true)
        } else {
            NotificationSyncWorker.cancelPeriodicSync(context)
            return null
        }
    }

    fun onLoggedOut() {
        NotificationSyncWorker.cancelPeriodicSync(context)
    }

    private suspend fun fallbackUnreadSnapshot(): AlertCheckResult? {
        val listRes = notificationRepository.listNotifications(unreadOnly = true)
        return (listRes as? AppResult.Success)?.data?.let { paged ->
            AlertCheckResult(
                generatedCount = 0,
                unreadCount = paged.totalElements,
                unreadNotifications = paged.items
            )
        }
    }

    private suspend fun deliverNewPushNotifications(result: AlertCheckResult) {
        val lastDeliveredId = preferencesDataStore.getLastPushedNotificationId()
        val unseen = result.unreadNotifications
            .filter { !it.isRead && it.id > lastDeliveredId }
            .sortedBy { it.id }

        if (unseen.isEmpty()) return

        // Si es la primera sincronización con muchas alertas acumuladas, muestra hasta las 4 más recientes
        val toDisplay = if (unseen.size > 4) unseen.takeLast(4) else unseen
        var deliveredAny = false
        for (item in toDisplay) {
            if (FinanzaNotificationHelper.showNotification(context, item)) {
                deliveredAny = true
            }
        }
        if (deliveredAny) {
            preferencesDataStore.setLastPushedNotificationId(unseen.maxOf { it.id })
        }
    }
}
