package com.finanza.presentation.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.core.notifications.NotificationSyncCoordinator
import com.finanza.domain.model.NotificationItem
import com.finanza.domain.model.NotificationPreferences
import com.finanza.domain.usecase.financial.ManageNotificationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationsUiState(
    val unreadOnly: Boolean = false,
    val unreadCount: Long = 0L,
    val contentState: UiState<List<NotificationItem>> = UiState.Loading,
    val preferences: NotificationPreferences? = null,
    val isSavingPrefs: Boolean = false,
    val isMarkingAll: Boolean = false,
    val isCheckingAlerts: Boolean = false
)

sealed interface NotificationsEffect {
    data class ShowMessage(val message: String) : NotificationsEffect
}

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val manageNotificationsUseCase: ManageNotificationsUseCase,
    private val notificationSyncCoordinator: NotificationSyncCoordinator,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<NotificationsEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<NotificationsEffect> = _effects.asSharedFlow()

    init {
        refresh()
        loadPreferences()
    }

    fun setUnreadOnly(unreadOnly: Boolean) {
        if (_uiState.value.unreadOnly == unreadOnly) return
        _uiState.update { it.copy(unreadOnly = unreadOnly, contentState = UiState.Loading) }
        refresh()
    }

    fun refresh() {
        val unreadOnly = _uiState.value.unreadOnly
        viewModelScope.launch {
            if (_uiState.value.contentState !is UiState.Success) {
                _uiState.update { it.copy(contentState = UiState.Loading) }
            }
            val listRes = manageNotificationsUseCase.list(unreadOnly = unreadOnly)
            val countRes = manageNotificationsUseCase.unreadCount()
            val unread = (countRes as? AppResult.Success)?.data ?: _uiState.value.unreadCount
            when (listRes) {
                is AppResult.Success -> {
                    val state = if (listRes.data.items.isEmpty()) UiState.Empty else UiState.Success(listRes.data.items)
                    _uiState.update { it.copy(unreadCount = unread, contentState = state) }
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(unreadCount = unread, contentState = UiState.Error(listRes.message))
                }
            }
        }
    }

    fun checkAlertsNow() {
        if (_uiState.value.isCheckingAlerts) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingAlerts = true) }
            val result = notificationSyncCoordinator.syncNow(triggerServerCheck = true)
            _uiState.update { it.copy(isCheckingAlerts = false) }
            if (result != null) {
                refresh()
                eventsBus.notifyDataChanged()
                val msg = when {
                    result.generatedCount == 1 -> "Se detectó 1 nueva alerta financiera"
                    result.generatedCount > 1 -> "Se detectaron ${result.generatedCount} nuevas alertas"
                    else -> "Alertas verificadas: estás al día"
                }
                _effects.emit(NotificationsEffect.ShowMessage(msg))
            } else {
                when (val fallback = manageNotificationsUseCase.checkAlertsNow()) {
                    is AppResult.Success -> {
                        refresh()
                        eventsBus.notifyDataChanged()
                        val count = fallback.data.generatedCount
                        val msg = if (count > 0) "Se generaron $count nuevas alertas" else "Alertas verificadas: estás al día"
                        _effects.emit(NotificationsEffect.ShowMessage(msg))
                    }
                    is AppResult.Error -> _effects.emit(NotificationsEffect.ShowMessage(fallback.message))
                }
            }
        }
    }

    fun loadPreferences() {
        viewModelScope.launch {
            when (val res = manageNotificationsUseCase.getPreferences()) {
                is AppResult.Success -> _uiState.update { it.copy(preferences = res.data) }
                is AppResult.Error -> _effects.emit(NotificationsEffect.ShowMessage(res.message))
            }
        }
    }

    fun markAsRead(item: NotificationItem) {
        if (item.isRead) return
        viewModelScope.launch {
            when (val res = manageNotificationsUseCase.markRead(item.id)) {
                is AppResult.Success -> {
                    eventsBus.notifyDataChanged()
                    refresh()
                }
                is AppResult.Error -> _effects.emit(NotificationsEffect.ShowMessage(res.message))
            }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            _uiState.update { it.copy(isMarkingAll = true) }
            when (val res = manageNotificationsUseCase.markAllRead()) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isMarkingAll = false, unreadCount = 0L) }
                    eventsBus.notifyDataChanged()
                    _effects.emit(NotificationsEffect.ShowMessage("Todas las notificaciones marcadas como leídas"))
                    refresh()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isMarkingAll = false) }
                    _effects.emit(NotificationsEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun savePreferences(updated: NotificationPreferences, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingPrefs = true) }
            when (val res = manageNotificationsUseCase.updatePreferences(updated)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSavingPrefs = false, preferences = res.data) }
                    notificationSyncCoordinator.onPreferencesUpdated(res.data)
                    refresh()
                    _effects.emit(NotificationsEffect.ShowMessage("Configuración de alertas guardada"))
                    onSuccess()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSavingPrefs = false) }
                    _effects.emit(NotificationsEffect.ShowMessage(res.message))
                }
            }
        }
    }
}
