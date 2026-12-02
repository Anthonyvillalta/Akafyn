package com.finanza.presentation.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.domain.model.BudgetItem
import com.finanza.domain.model.Category
import com.finanza.domain.usecase.financial.ManageBudgetsUseCase
import com.finanza.domain.usecase.financial.ManageCategoriesAndCatalogsUseCase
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

data class BudgetsUiState(
    val showHistory: Boolean = false,
    val expenseCategories: List<Category> = emptyList(),
    val contentState: UiState<List<BudgetItem>> = UiState.Loading,
    val isSubmitting: Boolean = false
)

sealed interface BudgetEffect {
    data class ShowMessage(val message: String) : BudgetEffect
}

@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val manageBudgetsUseCase: ManageBudgetsUseCase,
    private val catalogsUseCase: ManageCategoriesAndCatalogsUseCase,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(BudgetsUiState())
    val uiState: StateFlow<BudgetsUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<BudgetEffect>()
    val effects: SharedFlow<BudgetEffect> = _effects.asSharedFlow()

    init {
        loadBudgets()
        loadCategories()
        viewModelScope.launch {
            eventsBus.events.collect { loadBudgets() }
        }
    }

    private fun loadCategories() {
        viewModelScope.launch {
            val res = catalogsUseCase.categories("EXPENSE")
            if (res is AppResult.Success) {
                _uiState.update { it.copy(expenseCategories = res.data) }
            }
        }
    }

    fun toggleTab(showHistory: Boolean) {
        _uiState.update { it.copy(showHistory = showHistory) }
        loadBudgets()
    }

    fun loadBudgets() {
        val showHist = _uiState.value.showHistory
        viewModelScope.launch {
            if (_uiState.value.contentState !is UiState.Success) {
                _uiState.update { it.copy(contentState = UiState.Loading) }
            }
            val res = if (showHist) manageBudgetsUseCase.listHistory() else manageBudgetsUseCase.listActive()
            when (res) {
                is AppResult.Success -> {
                    val state = if (res.data.isEmpty()) UiState.Empty else UiState.Success(res.data)
                    _uiState.update { it.copy(contentState = state) }
                }
                is AppResult.Error -> _uiState.update { it.copy(contentState = UiState.Error(res.message)) }
            }
        }
    }

    fun createBudget(
        name: String,
        categoryId: Long?,
        periodType: String,
        rawAmount: String,
        startDate: String,
        endDate: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val res = manageBudgetsUseCase.create(name, categoryId, periodType, rawAmount, startDate, endDate)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(BudgetEffect.ShowMessage("Presupuesto '${res.data.name}' creado"))
                    onSuccess()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(BudgetEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun archiveBudget(id: Long) {
        viewModelScope.launch {
            when (val res = manageBudgetsUseCase.archive(id)) {
                is AppResult.Success -> _effects.emit(BudgetEffect.ShowMessage("Presupuesto archivado"))
                is AppResult.Error -> _effects.emit(BudgetEffect.ShowMessage(res.message))
            }
        }
    }
}
