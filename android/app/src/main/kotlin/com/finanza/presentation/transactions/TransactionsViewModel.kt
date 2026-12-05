package com.finanza.presentation.transactions

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.core.ocr.ParsedReceiptData
import com.finanza.core.ocr.ReceiptOcrScanner
import com.finanza.domain.model.Account
import com.finanza.domain.model.Category
import com.finanza.domain.model.PaymentMethod
import com.finanza.domain.model.TransactionItem
import com.finanza.domain.usecase.financial.CreateTransactionUseCase
import com.finanza.domain.usecase.financial.GetTransactionsUseCase
import com.finanza.domain.usecase.financial.ManageAccountsUseCase
import com.finanza.domain.usecase.financial.ManageCategoriesAndCatalogsUseCase
import com.finanza.domain.usecase.financial.VoidTransactionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QuickRegisterUiState(
    val kind: String = "EXPENSE",
    val amount: String = "",
    val description: String = "",
    val sourceOrMerchant: String = "",
    val notes: String = "",
    val accounts: List<Account> = emptyList(),
    val selectedAccountId: Long? = null,
    val allCategories: List<Category> = emptyList(),
    val selectedCategoryId: Long? = null,
    val paymentMethods: List<PaymentMethod> = emptyList(),
    val selectedPaymentMethodId: Short? = null,
    val receiptUri: Uri? = null,
    val isScanningReceipt: Boolean = false,
    val ocrBannerMessage: String? = null,
    val isSubmitting: Boolean = false,
    val isLoadingCatalogs: Boolean = true,
    val errorMessage: String? = null
) {
    val visibleCategories: List<Category>
        get() = allCategories.filter { it.flowType == kind }
}

data class MovementsUiState(
    val searchQuery: String = "",
    val selectedTypeFilter: String? = null, // null = todos, INCOME, EXPENSE, TRANSFER, SAVINGS, REVERSAL
    val selectedStatusFilter: String? = null, // null = todos, CONFIRMED, VOIDED
    val items: List<TransactionItem> = emptyList(),
    val page: Int = 0,
    val hasNext: Boolean = false,
    val isLoadingMore: Boolean = false,
    val contentState: UiState<List<TransactionItem>> = UiState.Loading,
    val selectedDetail: TransactionItem? = null
)

sealed interface TransactionEffect {
    data class ShowMessage(val message: String) : TransactionEffect
    data object SavedAndClose : TransactionEffect
}

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val getTransactionsUseCase: GetTransactionsUseCase,
    private val createTransactionUseCase: CreateTransactionUseCase,
    private val voidTransactionUseCase: VoidTransactionUseCase,
    private val manageAccountsUseCase: ManageAccountsUseCase,
    private val catalogsUseCase: ManageCategoriesAndCatalogsUseCase,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _quickState = MutableStateFlow(QuickRegisterUiState())
    val quickState: StateFlow<QuickRegisterUiState> = _quickState.asStateFlow()

    private val _movementsState = MutableStateFlow(MovementsUiState())
    val movementsState: StateFlow<MovementsUiState> = _movementsState.asStateFlow()

    private val _effects = MutableSharedFlow<TransactionEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<TransactionEffect> = _effects.asSharedFlow()

    init {
        loadCatalogsForQuickRegister()
        loadMovements(reset = true)
        viewModelScope.launch {
            eventsBus.events.collect {
                loadMovements(reset = true)
                loadCatalogsForQuickRegister()
            }
        }
    }

    fun loadCatalogsForQuickRegister() {
        viewModelScope.launch {
            _quickState.update { it.copy(isLoadingCatalogs = true) }
            coroutineScope {
                val accountsDeferred = async { manageAccountsUseCase.list(includeInactive = false) }
                val catsDeferred = async { catalogsUseCase.categories(null) }
                val pmDeferred = async { catalogsUseCase.paymentMethods() }

                val accountsRes = accountsDeferred.await()
                val catsRes = catsDeferred.await()
                val pmRes = pmDeferred.await()

                val activeAccounts = (accountsRes as? AppResult.Success)?.data?.accounts.orEmpty()
                val cats = (catsRes as? AppResult.Success)?.data.orEmpty()
                val methods = (pmRes as? AppResult.Success)?.data.orEmpty()

                _quickState.update { state ->
                    val defaultCat = cats.firstOrNull { it.flowType == state.kind }?.id
                    state.copy(
                        accounts = activeAccounts,
                        selectedAccountId = state.selectedAccountId ?: activeAccounts.firstOrNull()?.id,
                        allCategories = cats,
                        selectedCategoryId = state.selectedCategoryId?.takeIf { id ->
                            cats.any { it.id == id && it.flowType == state.kind }
                        } ?: defaultCat,
                        paymentMethods = methods,
                        selectedPaymentMethodId = state.selectedPaymentMethodId ?: methods.firstOrNull()?.id,
                        isLoadingCatalogs = false
                    )
                }
            }
        }
    }

    fun setKind(kind: String) {
        _quickState.update { state ->
            val firstCat = state.allCategories.firstOrNull { it.flowType == kind }?.id
            state.copy(kind = kind, selectedCategoryId = firstCat, errorMessage = null)
        }
    }

    fun setAmount(v: String) = _quickState.update { it.copy(amount = v, errorMessage = null) }
    fun setDescription(v: String) = _quickState.update { it.copy(description = v, errorMessage = null) }
    fun setSourceOrMerchant(v: String) = _quickState.update { it.copy(sourceOrMerchant = v) }
    fun setNotes(v: String) = _quickState.update { it.copy(notes = v) }
    fun selectAccount(id: Long) = _quickState.update { it.copy(selectedAccountId = id, errorMessage = null) }
    fun selectCategory(id: Long) = _quickState.update { it.copy(selectedCategoryId = id, errorMessage = null) }
    fun selectPaymentMethod(id: Short?) = _quickState.update { it.copy(selectedPaymentMethodId = id) }
    fun setReceiptUri(uri: Uri?) = _quickState.update { it.copy(receiptUri = uri) }
    fun clearOcrBanner() = _quickState.update { it.copy(ocrBannerMessage = null) }

    fun scanReceiptImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            _quickState.update { it.copy(isScanningReceipt = true, receiptUri = uri, errorMessage = null) }
            val result = ReceiptOcrScanner.scanUri(context, uri)
            result.onSuccess { parsed ->
                applyParsedReceipt(parsed, uri)
            }.onFailure { err ->
                _quickState.update {
                    it.copy(
                        isScanningReceipt = false,
                        ocrBannerMessage = null,
                        errorMessage = err.message ?: "No se pudo leer el comprobante; puedes llenar los datos manualmente"
                    )
                }
            }
        }
    }

    internal fun applyParsedReceipt(parsed: ParsedReceiptData, uri: Uri?) {
        _quickState.update { state ->
            val targetKind = parsed.kind
            val matchedAccount = parsed.preferredAccountHint?.let { hint ->
                state.accounts.firstOrNull { acc ->
                    acc.name.contains(hint, ignoreCase = true) ||
                        (acc.institutionName?.contains(hint, ignoreCase = true) == true)
                }
            } ?: state.accounts.firstOrNull { it.currency.equals(parsed.currency, ignoreCase = true) }

            val flowCategories = state.allCategories.filter { it.flowType == targetKind }
            val matchedCategory = parsed.suggestedCategoryHint?.let { hint ->
                flowCategories.firstOrNull { it.name.contains(hint, ignoreCase = true) }
            } ?: flowCategories.firstOrNull()

            val banner = buildString {
                append("Escaneado desde ${parsed.detectedSource}")
                if (!parsed.amount.isNullOrBlank()) append(" · ${parsed.currency} ${parsed.amount}")
                append(" · Revisa y confirma")
            }

            state.copy(
                kind = targetKind,
                amount = parsed.amount ?: state.amount,
                description = parsed.description.ifBlank { state.description },
                sourceOrMerchant = parsed.merchantOrCounterparty ?: state.sourceOrMerchant,
                selectedAccountId = matchedAccount?.id ?: state.selectedAccountId,
                selectedCategoryId = matchedCategory?.id ?: state.selectedCategoryId,
                receiptUri = uri ?: state.receiptUri,
                isScanningReceipt = false,
                ocrBannerMessage = banner,
                errorMessage = null
            )
        }
    }

    fun submitQuickTransaction() {
        val state = _quickState.value
        if (state.isSubmitting) return

        viewModelScope.launch {
            _quickState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val res = createTransactionUseCase(
                kind = state.kind,
                accountId = state.selectedAccountId,
                categoryId = state.selectedCategoryId,
                paymentMethodId = state.selectedPaymentMethodId,
                rawAmount = state.amount,
                description = state.description,
                sourceOrMerchant = state.sourceOrMerchant,
                notes = state.notes,
                receiptUri = state.receiptUri
            )
            when (res) {
                is AppResult.Success -> {
                    _quickState.update {
                        it.copy(
                            isSubmitting = false,
                            amount = "",
                            description = "",
                            sourceOrMerchant = "",
                            notes = "",
                            receiptUri = null,
                            ocrBannerMessage = null
                        )
                    }
                    _effects.emit(TransactionEffect.ShowMessage("Movimiento registrado correctamente"))
                    _effects.emit(TransactionEffect.SavedAndClose)
                }
                is AppResult.Error -> {
                    _quickState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
                }
            }
        }
    }

    // ---- Movimientos (Historial) ----

    fun onSearchQueryChanged(query: String) {
        _movementsState.update { it.copy(searchQuery = query) }
        loadMovements(reset = true)
    }

    fun selectTypeFilter(typeFilter: String?) {
        _movementsState.update { it.copy(selectedTypeFilter = typeFilter) }
        loadMovements(reset = true)
    }

    fun selectStatusFilter(statusFilter: String?) {
        _movementsState.update { it.copy(selectedStatusFilter = statusFilter) }
        loadMovements(reset = true)
    }

    fun openDetail(tx: TransactionItem?) {
        _movementsState.update { it.copy(selectedDetail = tx) }
    }

    fun loadMovements(reset: Boolean = false) {
        val current = _movementsState.value
        val nextPage = if (reset) 0 else current.page + 1

        viewModelScope.launch {
            if (reset) {
                _movementsState.update { it.copy(contentState = UiState.Loading) }
            } else {
                _movementsState.update { it.copy(isLoadingMore = true) }
            }

            val typeCodes = when (current.selectedTypeFilter) {
                "INCOME" -> listOf("INCOME")
                "EXPENSE" -> listOf("EXPENSE")
                "TRANSFER" -> listOf("TRANSFER_OUT", "TRANSFER_IN")
                "SAVINGS" -> listOf("SAVINGS_CONTRIBUTION", "SAVINGS_WITHDRAWAL")
                "REVERSAL" -> listOf("REVERSAL_CREDIT", "REVERSAL_DEBIT")
                else -> null
            }

            val res = getTransactionsUseCase(
                types = typeCodes,
                status = current.selectedStatusFilter,
                search = current.searchQuery.takeIf { it.isNotBlank() },
                page = nextPage
            )

            when (res) {
                is AppResult.Success -> {
                    val combined = if (reset) res.data.items else current.items + res.data.items
                    val ui = if (combined.isEmpty()) UiState.Empty else UiState.Success(combined)
                    _movementsState.update {
                        it.copy(
                            items = combined,
                            page = res.data.page,
                            hasNext = res.data.hasNext,
                            isLoadingMore = false,
                            contentState = ui
                        )
                    }
                }
                is AppResult.Error -> {
                    _movementsState.update {
                        it.copy(
                            isLoadingMore = false,
                            contentState = if (reset) UiState.Error(res.message) else it.contentState
                        )
                    }
                }
            }
        }
    }

    fun voidTransaction(id: Long, reason: String) {
        viewModelScope.launch {
            when (val res = voidTransactionUseCase(id, reason)) {
                is AppResult.Success -> {
                    _movementsState.update { it.copy(selectedDetail = null) }
                    _effects.emit(TransactionEffect.ShowMessage("Movimiento anulado y saldo revertido"))
                }
                is AppResult.Error -> {
                    _effects.emit(TransactionEffect.ShowMessage(res.message))
                }
            }
        }
    }
}
