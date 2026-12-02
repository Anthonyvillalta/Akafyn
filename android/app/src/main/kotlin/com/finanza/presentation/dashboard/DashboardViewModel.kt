package com.finanza.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.core.security.SessionManager
import com.finanza.domain.model.DashboardSummary
import com.finanza.domain.model.ReportPeriodOption
import com.finanza.domain.usecase.financial.GetDashboardUseCase
import com.finanza.domain.usecase.financial.ManageNotificationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class DashboardUiState(
    val userName: String = "",
    val selectedPeriod: ReportPeriodOption = ReportPeriodOption.THIS_MONTH,
    val customStartDate: String = LocalDate.now().withDayOfMonth(1).toString(),
    val customEndDate: String = LocalDate.now().toString(),
    val unreadNotifications: Long = 0L,
    val contentState: UiState<DashboardSummary> = UiState.Loading
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getDashboardUseCase: GetDashboardUseCase,
    private val notificationsUseCase: ManageNotificationsUseCase,
    private val sessionManager: SessionManager,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val session = sessionManager.currentSession()
            _uiState.update { it.copy(userName = session.fullName) }
            loadDashboard()
        }
        viewModelScope.launch {
            eventsBus.events.collect {
                loadDashboard()
            }
        }
    }

    fun selectPeriod(period: ReportPeriodOption) {
        _uiState.update { it.copy(selectedPeriod = period) }
        if (period != ReportPeriodOption.CUSTOM) {
            loadDashboard()
        }
    }

    fun applyCustomRange(startDate: String, endDate: String) {
        _uiState.update {
            it.copy(
                selectedPeriod = ReportPeriodOption.CUSTOM,
                customStartDate = startDate,
                customEndDate = endDate
            )
        }
        loadDashboard()
    }

    fun loadDashboard() {
        val current = _uiState.value
        viewModelScope.launch {
            if (current.contentState !is UiState.Success) {
                _uiState.update { it.copy(contentState = UiState.Loading) }
            }
            val start = if (current.selectedPeriod == ReportPeriodOption.CUSTOM) current.customStartDate else null
            val end = if (current.selectedPeriod == ReportPeriodOption.CUSTOM) current.customEndDate else null

            when (val unread = notificationsUseCase.unreadCount()) {
                is AppResult.Success -> _uiState.update { it.copy(unreadNotifications = unread.data) }
                is AppResult.Error -> Unit
            }

            when (val res = getDashboardUseCase(current.selectedPeriod, start, end)) {
                is AppResult.Success -> _uiState.update { it.copy(contentState = UiState.Success(res.data)) }
                is AppResult.Error -> _uiState.update { it.copy(contentState = UiState.Error(res.message, res.errorCode)) }
            }
        }
    }
}
