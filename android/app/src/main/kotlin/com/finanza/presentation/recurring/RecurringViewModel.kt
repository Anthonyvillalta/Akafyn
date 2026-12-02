package com.finanza.presentation.recurring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.domain.model.Account
import com.finanza.domain.model.Category
import com.finanza.domain.model.RecurringItem
import com.finanza.domain.usecase.financial.ManageAccountsUseCase
import com.finanza.domain.usecase.financial.ManageCategoriesAndCatalogsUseCase
import com.finanza.domain.usecase.financial.ManageRecurringUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

data class RecurringUiState(
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val contentState: UiState<List<RecurringItem>> = UiState.Loading,
    val isSubmitting: Boolean = false
)

sealed interface RecurringEffect {
    data class ShowMessage(val message: String) : RecurringEffect
}

@HiltViewModel
class RecurringViewModel @Inject constructor(
    private val recurringUseCase: ManageRecurringUseCase,
    private val accountsUseCase: ManageAccountsUseCase,
    private val catalogsUseCase: ManageCategoriesAndCatalogsUseCase,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecurringUiState())
    val uiState: StateFlow<RecurringUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<RecurringEffect>()
    val effects: SharedFlow<RecurringEffect> = _effects.asSharedFlow()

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
            val accs = (accountsUseCase.list(false) as? AppResult.Success)?.data?.accounts.orEmpty()
            val cats = (catalogsUseCase.categories(null) as? AppResult.Success)?.data.orEmpty()
            val listRes = recurringUseCase.list()

            _uiState.update {
                it.copy(
                    accounts = accs,
                    categories = cats,
                    contentState = when (listRes) {
                        is AppResult.Success -> if (listRes.data.isEmpty()) UiState.Empty else UiState.Success(listRes.data)
                        is AppResult.Error -> UiState.Error(listRes.message)
                    }
                )
            }
        }
    }

    fun create(
        kind: String,
        accountId: Long?,
        categoryId: Long?,
        title: String,
        rawAmount: String,
        frequency: String,
        startDate: String,
        rawSecondAmount: String? = null,
        firstDayOfMonth: Int? = null,
        firstMonthOfYear: Int? = null,
        secondDayOfMonth: Int? = null,
        secondMonthOfYear: Int? = null,
        endOfMonth: Boolean = false,
        firstSplitPercentage: BigDecimal? = null,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (
                val res = recurringUseCase.create(
                    kind = kind,
                    accountId = accountId,
                    categoryId = categoryId,
                    title = title,
                    rawAmount = rawAmount,
                    frequency = frequency,
                    startDate = startDate,
                    rawSecondAmount = rawSecondAmount,
                    firstDayOfMonth = firstDayOfMonth,
                    firstMonthOfYear = firstMonthOfYear,
                    secondDayOfMonth = secondDayOfMonth,
                    secondMonthOfYear = secondMonthOfYear,
                    endOfMonth = endOfMonth,
                    firstSplitPercentage = firstSplitPercentage
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(RecurringEffect.ShowMessage("Programación recurrente creada"))
                    onDone()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(RecurringEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun update(
        id: Long,
        accountId: Long?,
        categoryId: Long?,
        title: String,
        rawAmount: String,
        frequency: String,
        rawSecondAmount: String? = null,
        firstDayOfMonth: Int? = null,
        firstMonthOfYear: Int? = null,
        secondDayOfMonth: Int? = null,
        secondMonthOfYear: Int? = null,
        endOfMonth: Boolean = false,
        firstSplitPercentage: BigDecimal? = null,
        startDate: String? = null,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (
                val res = recurringUseCase.update(
                    id = id,
                    accountId = accountId,
                    categoryId = categoryId,
                    title = title,
                    rawAmount = rawAmount,
                    frequency = frequency,
                    rawSecondAmount = rawSecondAmount,
                    firstDayOfMonth = firstDayOfMonth,
                    firstMonthOfYear = firstMonthOfYear,
                    secondDayOfMonth = secondDayOfMonth,
                    secondMonthOfYear = secondMonthOfYear,
                    endOfMonth = endOfMonth,
                    firstSplitPercentage = firstSplitPercentage,
                    startDate = startDate
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(RecurringEffect.ShowMessage("Programación actualizada"))
                    onDone()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(RecurringEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun toggleActive(item: RecurringItem) {
        viewModelScope.launch {
            when (val res = recurringUseCase.toggleActive(item.id, item.active)) {
                is AppResult.Success -> loadAll()
                is AppResult.Error -> _effects.emit(RecurringEffect.ShowMessage(res.message))
            }
        }
    }

    fun executeNow(id: Long) {
        viewModelScope.launch {
            when (val res = recurringUseCase.executeNow(id)) {
                is AppResult.Success -> _effects.emit(RecurringEffect.ShowMessage("Operación recurrente registrada"))
                is AppResult.Error -> _effects.emit(RecurringEffect.ShowMessage(res.message))
            }
        }
    }
}
