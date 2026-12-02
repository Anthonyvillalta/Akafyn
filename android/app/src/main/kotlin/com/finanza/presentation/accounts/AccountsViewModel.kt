package com.finanza.presentation.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.domain.model.Account
import com.finanza.domain.model.AccountsSummary
import com.finanza.domain.model.TransactionItem
import com.finanza.domain.usecase.financial.GetTransactionsUseCase
import com.finanza.domain.usecase.financial.ManageAccountsUseCase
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

data class AccountsUiState(
    val contentState: UiState<AccountsSummary> = UiState.Loading,
    val selectedAccountForMovements: Account? = null,
    val accountMovements: List<TransactionItem> = emptyList(),
    val isSubmitting: Boolean = false
)

sealed interface AccountsEffect {
    data class ShowMessage(val message: String) : AccountsEffect
}

@HiltViewModel
class AccountsViewModel @Inject constructor(
    private val manageAccountsUseCase: ManageAccountsUseCase,
    private val getTransactionsUseCase: GetTransactionsUseCase,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(AccountsUiState())
    val uiState: StateFlow<AccountsUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<AccountsEffect>()
    val effects: SharedFlow<AccountsEffect> = _effects.asSharedFlow()

    init {
        loadAccounts()
        viewModelScope.launch {
            eventsBus.events.collect { loadAccounts() }
        }
    }

    fun loadAccounts() {
        viewModelScope.launch {
            if (_uiState.value.contentState !is UiState.Success) {
                _uiState.update { it.copy(contentState = UiState.Loading) }
            }
            when (val res = manageAccountsUseCase.list(includeInactive = true)) {
                is AppResult.Success -> {
                    val state = if (res.data.accounts.isEmpty()) UiState.Empty else UiState.Success(res.data)
                    _uiState.update { it.copy(contentState = state) }
                }
                is AppResult.Error -> _uiState.update { it.copy(contentState = UiState.Error(res.message)) }
            }
        }
    }

    fun createAccount(
        name: String,
        accountType: String,
        institutionName: String?,
        currency: String,
        initialBalance: String,
        allowNegative: Boolean,
        colorHex: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val res = manageAccountsUseCase.create(name, accountType, institutionName, currency, initialBalance, allowNegative, colorHex)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(AccountsEffect.ShowMessage("Cuenta '${res.data.name}' creada"))
                    onSuccess()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(AccountsEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun updateAccount(
        id: Long,
        name: String,
        accountType: String,
        institutionName: String?,
        allowNegative: Boolean,
        colorHex: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val res = manageAccountsUseCase.update(id, name, accountType, institutionName, allowNegative, colorHex)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(AccountsEffect.ShowMessage("Cuenta actualizada"))
                    onSuccess()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(AccountsEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun toggleStatus(account: Account) {
        viewModelScope.launch {
            val active = account.status == "ACTIVE"
            when (val res = manageAccountsUseCase.toggleActive(account.id, active)) {
                is AppResult.Success -> _effects.emit(
                    AccountsEffect.ShowMessage(if (active) "Cuenta desactivada" else "Cuenta reactivada")
                )
                is AppResult.Error -> _effects.emit(AccountsEffect.ShowMessage(res.message))
            }
        }
    }

    fun openAccountMovements(account: Account?) {
        _uiState.update { it.copy(selectedAccountForMovements = account, accountMovements = emptyList()) }
        if (account != null) {
            viewModelScope.launch {
                val res = getTransactionsUseCase(accountId = account.id, page = 0)
                if (res is AppResult.Success) {
                    _uiState.update { it.copy(accountMovements = res.data.items) }
                }
            }
        }
    }
}
