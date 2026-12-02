package com.finanza.presentation.savings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.domain.model.Account
import com.finanza.domain.model.SavingsContribution
import com.finanza.domain.model.SavingsGoal
import com.finanza.domain.usecase.financial.ManageAccountsUseCase
import com.finanza.domain.usecase.financial.ManageSavingsUseCase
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

data class SavingsUiState(
    val accounts: List<Account> = emptyList(),
    val contentState: UiState<List<SavingsGoal>> = UiState.Loading,
    val selectedGoalContributions: Pair<SavingsGoal, List<SavingsContribution>>? = null,
    val isSubmitting: Boolean = false
)

sealed interface SavingsEffect {
    data class ShowMessage(val message: String) : SavingsEffect
}

@HiltViewModel
class SavingsViewModel @Inject constructor(
    private val manageSavingsUseCase: ManageSavingsUseCase,
    private val manageAccountsUseCase: ManageAccountsUseCase,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(SavingsUiState())
    val uiState: StateFlow<SavingsUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<SavingsEffect>()
    val effects: SharedFlow<SavingsEffect> = _effects.asSharedFlow()

    init {
        loadAll()
        viewModelScope.launch {
            eventsBus.events.collect { loadAll() }
        }
    }

    fun loadAll() {
        viewModelScope.launch {
            if (_uiState.value.contentState !is UiState.Success) {
                _uiState.update { it.copy(contentState = UiState.Loading) }
            }
            val accRes = manageAccountsUseCase.list(includeInactive = false)
            val goalsRes = manageSavingsUseCase.listGoals()

            val accounts = (accRes as? AppResult.Success)?.data?.accounts.orEmpty()
            _uiState.update { s ->
                s.copy(
                    accounts = accounts,
                    contentState = when (goalsRes) {
                        is AppResult.Success -> if (goalsRes.data.isEmpty()) UiState.Empty else UiState.Success(goalsRes.data)
                        is AppResult.Error -> UiState.Error(goalsRes.message)
                    }
                )
            }
        }
    }

    fun createGoal(
        name: String,
        rawTarget: String,
        linkedAccountId: Long?,
        targetDate: String?,
        colorHex: String = "#0047BA",
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val res = manageSavingsUseCase.createGoal(name, rawTarget, linkedAccountId, targetDate, colorHex)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(SavingsEffect.ShowMessage("Objetivo '${res.data.name}' creado"))
                    onDone()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(SavingsEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun contribute(goalId: Long, accountId: Long?, rawAmount: String, notes: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val res = manageSavingsUseCase.contribute(goalId, accountId, rawAmount, notes)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(SavingsEffect.ShowMessage("Aporte registrado correctamente"))
                    onDone()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(SavingsEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun withdraw(goalId: Long, accountId: Long?, rawAmount: String, notes: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val res = manageSavingsUseCase.withdraw(goalId, accountId, rawAmount, notes)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(SavingsEffect.ShowMessage("Retiro transferido a tu cuenta"))
                    onDone()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(SavingsEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun markCompleted(goalId: Long) {
        viewModelScope.launch {
            when (val res = manageSavingsUseCase.complete(goalId)) {
                is AppResult.Success -> _effects.emit(SavingsEffect.ShowMessage("¡Objetivo marcado como completado!"))
                is AppResult.Error -> _effects.emit(SavingsEffect.ShowMessage(res.message))
            }
        }
    }

    fun openContributions(goal: SavingsGoal?) {
        if (goal == null) {
            _uiState.update { it.copy(selectedGoalContributions = null) }
            return
        }
        viewModelScope.launch {
            val res = manageSavingsUseCase.listContributions(goal.id)
            if (res is AppResult.Success) {
                _uiState.update { it.copy(selectedGoalContributions = goal to res.data.items) }
            }
        }
    }
}
