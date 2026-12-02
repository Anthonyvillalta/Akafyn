package com.finanza.presentation.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.domain.model.ReportPeriodOption
import com.finanza.domain.usecase.financial.GetDashboardUseCase
import com.finanza.domain.usecase.financial.ManageNotificationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

data class ProductsHubUiState(
    val isLoaded: Boolean = false,
    val currency: String = "PEN",
    val totalNetWorth: BigDecimal = BigDecimal.ZERO,
    val totalAccountsBalance: BigDecimal = BigDecimal.ZERO,
    val totalSavingsBalance: BigDecimal = BigDecimal.ZERO,
    val accountsCount: Int = 0,
    val savingsGoalsCount: Int = 0,
    val unreadNotifications: Long = 0L
)

@HiltViewModel
class ProductsViewModel @Inject constructor(
    private val getDashboardUseCase: GetDashboardUseCase,
    private val notificationsUseCase: ManageNotificationsUseCase,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductsHubUiState())
    val uiState: StateFlow<ProductsHubUiState> = _uiState.asStateFlow()

    init {
        refreshSummary()
        viewModelScope.launch {
            eventsBus.events.collect { refreshSummary() }
        }
    }

    fun refreshSummary() {
        viewModelScope.launch {
            when (val unread = notificationsUseCase.unreadCount()) {
                is AppResult.Success -> _uiState.update { it.copy(unreadNotifications = unread.data) }
                is AppResult.Error -> Unit
            }
            when (val res = getDashboardUseCase(ReportPeriodOption.THIS_MONTH, null, null)) {
                is AppResult.Success -> {
                    val summary = res.data
                    _uiState.update {
                        it.copy(
                            isLoaded = true,
                            currency = summary.baseCurrency,
                            totalNetWorth = summary.totalNetWorth,
                            totalAccountsBalance = summary.totalAccountsBalance,
                            totalSavingsBalance = summary.totalSavingsBalance,
                            accountsCount = summary.accounts.count { acc -> acc.status == "ACTIVE" },
                            savingsGoalsCount = summary.savingsGoals.size
                        )
                    }
                }
                is AppResult.Error -> Unit
            }
        }
    }
}
