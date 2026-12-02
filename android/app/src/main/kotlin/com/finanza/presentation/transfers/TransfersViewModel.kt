package com.finanza.presentation.transfers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.domain.model.Account
import com.finanza.domain.model.ExchangeRate
import com.finanza.domain.model.TransferItem
import com.finanza.domain.usecase.financial.ManageAccountsUseCase
import com.finanza.domain.usecase.financial.ManageTransfersUseCase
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
import java.math.RoundingMode
import javax.inject.Inject

data class TransfersUiState(
    val accounts: List<Account> = emptyList(),
    val rates: List<ExchangeRate> = emptyList(),
    val sourceAccountId: Long? = null,
    val destAccountId: Long? = null,
    val amount: String = "",
    val exchangeRate: String = "",
    val description: String = "",
    val isSubmitting: Boolean = false,
    val historyState: UiState<List<TransferItem>> = UiState.Loading
) {
    val sourceAccount: Account? get() = accounts.firstOrNull { it.id == sourceAccountId }
    val destAccount: Account? get() = accounts.firstOrNull { it.id == destAccountId }
    val requiresExchangeRate: Boolean
        get() = sourceAccount != null && destAccount != null && sourceAccount!!.currency != destAccount!!.currency

    val convertedPreview: BigDecimal?
        get() {
            val amt = amount.trim().replace(",", ".").toBigDecimalOrNull() ?: return null
            if (!requiresExchangeRate) return amt
            val rate = exchangeRate.trim().replace(",", ".").toBigDecimalOrNull() ?: return null
            return amt.multiply(rate).setScale(2, RoundingMode.HALF_UP)
        }
}

sealed interface TransferEffect {
    data class ShowMessage(val message: String) : TransferEffect
}

@HiltViewModel
class TransfersViewModel @Inject constructor(
    private val manageAccountsUseCase: ManageAccountsUseCase,
    private val manageTransfersUseCase: ManageTransfersUseCase,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransfersUiState())
    val uiState: StateFlow<TransfersUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<TransferEffect>()
    val effects: SharedFlow<TransferEffect> = _effects.asSharedFlow()

    init {
        loadAll()
        viewModelScope.launch {
            eventsBus.events.collect { loadAll() }
        }
    }

    fun loadAll() {
        viewModelScope.launch {
            val accRes = manageAccountsUseCase.list(includeInactive = false)
            val rateRes = manageTransfersUseCase.getRates()
            val histRes = manageTransfersUseCase.list(0)

            val accounts = (accRes as? AppResult.Success)?.data?.accounts.orEmpty()
            val rates = (rateRes as? AppResult.Success)?.data.orEmpty()

            _uiState.update { s ->
                val srcId = s.sourceAccountId ?: accounts.firstOrNull()?.id
                val dstId = s.destAccountId ?: accounts.firstOrNull { it.id != srcId }?.id
                s.copy(
                    accounts = accounts,
                    rates = rates,
                    sourceAccountId = srcId,
                    destAccountId = dstId,
                    historyState = when (histRes) {
                        is AppResult.Success -> if (histRes.data.items.isEmpty()) UiState.Empty else UiState.Success(histRes.data.items)
                        is AppResult.Error -> UiState.Error(histRes.message)
                    }
                )
            }
            prefillRateIfNeeded()
        }
    }

    fun selectSource(id: Long) {
        _uiState.update { it.copy(sourceAccountId = id) }
        prefillRateIfNeeded()
    }

    fun selectDestination(id: Long) {
        _uiState.update { it.copy(destAccountId = id) }
        prefillRateIfNeeded()
    }

    fun swapAccounts() {
        _uiState.update { s ->
            s.copy(
                sourceAccountId = s.destAccountId,
                destAccountId = s.sourceAccountId
            )
        }
        prefillRateIfNeeded()
    }

    fun setAmount(v: String) = _uiState.update { it.copy(amount = v) }
    fun setExchangeRate(v: String) = _uiState.update { it.copy(exchangeRate = v) }
    fun setDescription(v: String) = _uiState.update { it.copy(description = v) }

    private fun prefillRateIfNeeded() {
        val s = _uiState.value
        val src = s.sourceAccount ?: return
        val dst = s.destAccount ?: return
        if (src.currency == dst.currency) {
            _uiState.update { it.copy(exchangeRate = "") }
            return
        }
        val direct = s.rates.firstOrNull { it.baseCurrency == src.currency && it.targetCurrency == dst.currency }
        val inverse = s.rates.firstOrNull { it.baseCurrency == dst.currency && it.targetCurrency == src.currency }
        val computed = direct?.rate
            ?: inverse?.let { BigDecimal.ONE.divide(it.rate, 4, RoundingMode.HALF_UP) }
        if (computed != null) {
            _uiState.update { it.copy(exchangeRate = computed.toPlainString()) }
        }
    }

    fun executeTransfer() {
        val s = _uiState.value
        if (s.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val res = manageTransfersUseCase.execute(
                sourceAccountId = s.sourceAccountId,
                destinationAccountId = s.destAccountId,
                rawAmount = s.amount,
                rawExchangeRate = if (s.requiresExchangeRate) s.exchangeRate else null,
                description = s.description
            )
            when (res) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, amount = "", description = "") }
                    _effects.emit(TransferEffect.ShowMessage("Transferencia ejecutada correctamente"))
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(TransferEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun voidTransfer(id: Long, reason: String) {
        viewModelScope.launch {
            when (val res = manageTransfersUseCase.voidTransfer(id, reason)) {
                is AppResult.Success -> _effects.emit(TransferEffect.ShowMessage("Transferencia anulada"))
                is AppResult.Error -> _effects.emit(TransferEffect.ShowMessage(res.message))
            }
        }
    }
}
