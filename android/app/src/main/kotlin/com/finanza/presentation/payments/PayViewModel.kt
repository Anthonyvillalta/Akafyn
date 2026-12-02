package com.finanza.presentation.payments

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.ValidationUtils
import com.finanza.domain.model.Account
import com.finanza.domain.model.Category
import com.finanza.domain.model.CreditCardItem
import com.finanza.domain.model.LoanItem
import com.finanza.domain.model.PaymentMethod
import com.finanza.domain.model.RecurringItem
import com.finanza.domain.model.ReportPeriodOption
import com.finanza.domain.model.TransactionItem
import com.finanza.domain.usecase.financial.CreateTransactionUseCase
import com.finanza.domain.usecase.financial.GetDashboardUseCase
import com.finanza.domain.usecase.financial.GetTransactionsUseCase
import com.finanza.domain.usecase.financial.ManageAccountsUseCase
import com.finanza.domain.usecase.financial.ManageCategoriesAndCatalogsUseCase
import com.finanza.domain.usecase.financial.ManageCreditsUseCase
import com.finanza.domain.usecase.financial.ManageRecurringUseCase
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
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class PayServicePreset(
    val key: String,
    val label: String,
    val defaultConcept: String,
    val categoryKeywords: List<String>
)

val payServicePresets: List<PayServicePreset> = listOf(
    PayServicePreset("luz", "Luz", "Recibo de luz", listOf("servicio", "hogar", "luz", "vivienda")),
    PayServicePreset("agua", "Agua", "Recibo de agua", listOf("servicio", "hogar", "agua", "vivienda")),
    PayServicePreset("internet", "Internet", "Internet hogar", listOf("servicio", "internet", "hogar", "tecnolog")),
    PayServicePreset("celular", "Celular", "Plan móvil", listOf("servicio", "telecom", "celular", "comunic")),
    PayServicePreset("alquiler", "Alquiler", "Alquiler", listOf("vivienda", "alquiler", "hogar")),
    PayServicePreset("tarjeta", "Tarjeta", "Pago de tarjeta", listOf("financ", "deuda", "tarjeta", "banco", "pago")),
    PayServicePreset("streaming", "Streaming", "Suscripción streaming", listOf("suscrip", "entreten", "ocio", "stream")),
    PayServicePreset("otro", "Otro", "", listOf("otro", "varios", "general"))
)

data class PaymentVoucher(
    val title: String,
    val merchant: String?,
    val amount: BigDecimal,
    val currency: String,
    val accountName: String,
    val remainingAccountBalance: BigDecimal?,
    val categoryName: String,
    val paymentMethodName: String?,
    val referenceCode: String?,
    val paidAtLabel: String,
    val isScheduledBill: Boolean,
    val nextDueDateLabel: String? = null,
    val reminderCreated: Boolean = false
)

data class PayUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val baseCurrency: String = "PEN",
    val paidThisMonthTotal: BigDecimal = BigDecimal.ZERO,
    val accounts: List<Account> = emptyList(),
    val expenseCategories: List<Category> = emptyList(),
    val paymentMethods: List<PaymentMethod> = emptyList(),
    val pendingBills: List<RecurringItem> = emptyList(),
    val activeLoans: List<LoanItem> = emptyList(),
    val activeCardsWithDebt: List<CreditCardItem> = emptyList(),
    val recentPayments: List<TransactionItem> = emptyList(),
    // Formulario de pago directo (en ModalBottomSheet)
    val showDirectPaySheet: Boolean = false,
    val selectedPresetKey: String? = null,
    val amount: String = "",
    val selectedAccountId: Long? = null,
    val selectedCategoryId: Long? = null,
    val selectedPaymentMethodId: Short? = null,
    val concept: String = "",
    val merchant: String = "",
    val notes: String = "",
    val receiptUri: Uri? = null,
    val remindMonthly: Boolean = false,
    val formError: String? = null,
    val isSubmitting: Boolean = false,
    // Sheet de confirmación de recibo pendiente
    val payingBill: RecurringItem? = null,
    val billAmount: String = "",
    val billAccountId: Long? = null,
    val billPaymentMethodId: Short? = null,
    val billNotes: String = "",
    val billError: String? = null,
    val isPayingBill: Boolean = false,
    // Constancia de pago completado
    val completedVoucher: PaymentVoucher? = null
) {
    val selectedAccount: Account?
        get() = accounts.firstOrNull { it.id == selectedAccountId }

    val parsedAmount: BigDecimal?
        get() = ValidationUtils.parsePositiveAmount(amount)

    val hasInsufficientBalanceForDirectPay: Boolean
        get() {
            val acc = selectedAccount ?: return false
            val amt = parsedAmount ?: return false
            return !acc.allowNegative && amt > acc.currentBalance
        }

    val pendingBillsTotal: BigDecimal
        get() = pendingBills.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.nextExecutionAmount) }
}

sealed interface PayEffect {
    data class ShowMessage(val message: String) : PayEffect
}

@HiltViewModel
class PayViewModel @Inject constructor(
    private val manageAccountsUseCase: ManageAccountsUseCase,
    private val catalogsUseCase: ManageCategoriesAndCatalogsUseCase,
    private val createTransactionUseCase: CreateTransactionUseCase,
    private val getTransactionsUseCase: GetTransactionsUseCase,
    private val recurringUseCase: ManageRecurringUseCase,
    private val creditsUseCase: ManageCreditsUseCase,
    private val getDashboardUseCase: GetDashboardUseCase,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(PayUiState())
    val uiState: StateFlow<PayUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<PayEffect>()
    val effects: SharedFlow<PayEffect> = _effects.asSharedFlow()

    init {
        loadAll()
        viewModelScope.launch {
            eventsBus.events.collect { loadAll(silent = true) }
        }
    }

    fun loadAll(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent && _uiState.value.accounts.isEmpty()) {
                _uiState.update { it.copy(isLoading = true, loadError = null) }
            }

            coroutineScope {
                val accountsDeferred = async { manageAccountsUseCase.list(includeInactive = false) }
                val categoriesDeferred = async { catalogsUseCase.categories("EXPENSE") }
                val methodsDeferred = async { catalogsUseCase.paymentMethods() }
                val recurringDeferred = async { recurringUseCase.list() }
                val creditsDeferred = async { creditsUseCase.getOverview() }
                val recentDeferred = async {
                    getTransactionsUseCase(
                        types = listOf("EXPENSE"),
                        status = "CONFIRMED",
                        page = 0
                    )
                }
                val dashboardDeferred = async { getDashboardUseCase(ReportPeriodOption.THIS_MONTH) }

                val accountsRes = accountsDeferred.await()
                val categoriesRes = categoriesDeferred.await()
                val methodsRes = methodsDeferred.await()
                val recurringRes = recurringDeferred.await()
                val creditsRes = creditsDeferred.await()
                val recentRes = recentDeferred.await()
                val dashboardRes = dashboardDeferred.await()

                if (accountsRes is AppResult.Error && _uiState.value.accounts.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = accountsRes.message
                        )
                    }
                    return@coroutineScope
                }

                val activeAccounts = (accountsRes as? AppResult.Success)?.data?.accounts
                    ?: _uiState.value.accounts
                val baseCurrency = (dashboardRes as? AppResult.Success)?.data?.baseCurrency
                    ?: (accountsRes as? AppResult.Success)?.data?.baseCurrency
                    ?: activeAccounts.firstOrNull()?.currency
                    ?: _uiState.value.baseCurrency
                val expenseCategories = (categoriesRes as? AppResult.Success)?.data
                    ?.filter { it.flowType == "EXPENSE" && it.active }
                    ?: _uiState.value.expenseCategories
                val methods = (methodsRes as? AppResult.Success)?.data
                    ?: _uiState.value.paymentMethods
                val pendingBills = (recurringRes as? AppResult.Success)?.data
                    ?.filter { it.kind == "EXPENSE" && it.active && !it.completed }
                    ?.sortedBy { it.nextExecutionDate }
                    ?: _uiState.value.pendingBills
                val creditsOverview = (creditsRes as? AppResult.Success)?.data
                val activeLoans = creditsOverview?.loans
                    ?.filter { it.status == "ACTIVE" && it.remainingBalance > BigDecimal.ZERO }
                    ?: _uiState.value.activeLoans
                val activeCardsWithDebt = creditsOverview?.creditCards
                    ?.filter { it.status == "ACTIVE" && it.usedAmount > BigDecimal.ZERO }
                    ?: _uiState.value.activeCardsWithDebt
                val recentPayments = (recentRes as? AppResult.Success)?.data?.items
                    ?.filter { it.typeCode == "EXPENSE" && it.status == "CONFIRMED" }
                    ?.take(6)
                    ?: _uiState.value.recentPayments
                val paidThisMonth = (dashboardRes as? AppResult.Success)?.data?.totalExpense
                    ?: _uiState.value.paidThisMonthTotal

                _uiState.update { current ->
                    val resolvedAccountId = current.selectedAccountId
                        ?.takeIf { id -> activeAccounts.any { it.id == id } }
                        ?: activeAccounts.firstOrNull()?.id
                    val resolvedCategoryId = current.selectedCategoryId
                        ?.takeIf { id -> expenseCategories.any { it.id == id } }
                        ?: expenseCategories.firstOrNull()?.id
                    val resolvedMethodId = current.selectedPaymentMethodId
                        ?.takeIf { id -> methods.any { it.id == id } }
                        ?: methods.firstOrNull()?.id

                    current.copy(
                        isLoading = false,
                        loadError = null,
                        baseCurrency = baseCurrency,
                        paidThisMonthTotal = paidThisMonth,
                        accounts = activeAccounts,
                        expenseCategories = expenseCategories,
                        paymentMethods = methods,
                        pendingBills = pendingBills,
                        activeLoans = activeLoans,
                        activeCardsWithDebt = activeCardsWithDebt,
                        recentPayments = recentPayments,
                        selectedAccountId = resolvedAccountId,
                        selectedCategoryId = resolvedCategoryId,
                        selectedPaymentMethodId = resolvedMethodId
                    )
                }
            }
        }
    }

    fun openDirectPaySheet(preset: PayServicePreset? = null) {
        _uiState.update { state ->
            state.copy(
                showDirectPaySheet = true,
                formError = null
            )
        }
        if (preset != null) {
            selectPreset(preset)
        }
    }

    fun dismissDirectPaySheet() {
        if (_uiState.value.isSubmitting) return
        _uiState.update { it.copy(showDirectPaySheet = false, formError = null) }
    }

    fun startAnotherPayment() {
        _uiState.update {
            it.copy(
                completedVoucher = null,
                showDirectPaySheet = true,
                formError = null
            )
        }
    }

    fun selectPreset(preset: PayServicePreset) {
        _uiState.update { state ->
            val currentPresetDefault = payServicePresets
                .firstOrNull { it.key == state.selectedPresetKey }
                ?.defaultConcept
                .orEmpty()
            val shouldReplaceConcept = state.concept.isBlank() || state.concept == currentPresetDefault
            val matchedCategoryId = findBestCategoryId(state.expenseCategories, preset.categoryKeywords)
                ?: state.selectedCategoryId
                ?: state.expenseCategories.firstOrNull()?.id

            state.copy(
                selectedPresetKey = preset.key,
                concept = if (shouldReplaceConcept) preset.defaultConcept else state.concept,
                selectedCategoryId = matchedCategoryId,
                formError = null
            )
        }
    }

    fun setAmount(raw: String) {
        val cleaned = raw.replace(",", ".").filter { it.isDigit() || it == '.' }
        val parts = cleaned.split('.')
        val normalized = when {
            parts.size <= 1 -> cleaned.take(10)
            else -> "${parts[0].take(8)}.${parts[1].take(2)}"
        }
        _uiState.update { it.copy(amount = normalized, formError = null) }
    }

    fun addQuickAmount(delta: BigDecimal) {
        _uiState.update { state ->
            val base = ValidationUtils.parsePositiveAmount(state.amount) ?: BigDecimal.ZERO
            val updated = base.add(delta).setScale(2, RoundingMode.HALF_UP)
            val formatted = if (updated.stripTrailingZeros().scale() <= 0) {
                updated.toBigInteger().toString()
            } else {
                updated.toPlainString()
            }
            state.copy(amount = formatted, formError = null)
        }
    }

    fun clearAmount() = _uiState.update { it.copy(amount = "", formError = null) }
    fun selectAccount(accountId: Long) = _uiState.update { it.copy(selectedAccountId = accountId, formError = null) }
    fun selectCategory(categoryId: Long) = _uiState.update { it.copy(selectedCategoryId = categoryId, formError = null) }
    fun selectPaymentMethod(methodId: Short?) = _uiState.update { it.copy(selectedPaymentMethodId = methodId) }
    fun setConcept(value: String) = _uiState.update { it.copy(concept = value, formError = null) }
    fun setMerchant(value: String) = _uiState.update { it.copy(merchant = value, formError = null) }
    fun setNotes(value: String) = _uiState.update { it.copy(notes = value) }
    fun setReceiptUri(uri: Uri?) = _uiState.update { it.copy(receiptUri = uri) }
    fun setRemindMonthly(enabled: Boolean) = _uiState.update { it.copy(remindMonthly = enabled) }

    fun repeatPayment(tx: TransactionItem) {
        val amountText = tx.amount.stripTrailingZeros().let {
            if (it.scale() <= 0) it.toBigInteger().toString() else tx.amount.setScale(2, RoundingMode.HALF_UP).toPlainString()
        }
        _uiState.update { state ->
            val validAccountId = tx.accountId.takeIf { id -> state.accounts.any { it.id == id } }
                ?: state.selectedAccountId
            val validCategoryId = tx.categoryId?.takeIf { id -> state.expenseCategories.any { it.id == id } }
                ?: state.selectedCategoryId
            val validMethodId = tx.paymentMethodId?.takeIf { id -> state.paymentMethods.any { it.id == id } }
                ?: state.selectedPaymentMethodId

            state.copy(
                showDirectPaySheet = true,
                selectedPresetKey = null,
                amount = amountText,
                concept = tx.description,
                merchant = tx.sourceOrMerchant.orEmpty(),
                notes = "",
                receiptUri = null,
                remindMonthly = false,
                selectedAccountId = validAccountId,
                selectedCategoryId = validCategoryId,
                selectedPaymentMethodId = validMethodId,
                formError = null
            )
        }
    }

    fun submitDirectPayment() {
        val state = _uiState.value
        if (state.isSubmitting) return

        val account = state.selectedAccount
        if (account == null) {
            _uiState.update { it.copy(formError = "Selecciona una cuenta para realizar el pago") }
            return
        }
        val category = state.expenseCategories.firstOrNull { it.id == state.selectedCategoryId }
        if (category == null) {
            _uiState.update { it.copy(formError = "Selecciona una categoría de gasto") }
            return
        }
        val amount = ValidationUtils.parsePositiveAmount(state.amount)
        if (amount == null) {
            _uiState.update { it.copy(formError = "Ingresa un monto válido mayor a cero") }
            return
        }
        if (!account.allowNegative && amount > account.currentBalance) {
            _uiState.update { it.copy(formError = "Saldo insuficiente en ${account.name}") }
            return
        }

        val resolvedConcept = state.concept.trim().ifBlank {
            state.merchant.trim().takeIf { it.isNotBlank() }?.let { "Pago a $it" }
                ?: payServicePresets.firstOrNull { it.key == state.selectedPresetKey }?.defaultConcept.orEmpty()
        }
        if (resolvedConcept.length < 2) {
            _uiState.update { it.copy(formError = "Indica qué estás pagando (mínimo 2 caracteres)") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, formError = null) }
            val result = createTransactionUseCase(
                kind = "EXPENSE",
                accountId = account.id,
                categoryId = category.id,
                paymentMethodId = state.selectedPaymentMethodId,
                rawAmount = state.amount,
                description = resolvedConcept,
                sourceOrMerchant = state.merchant.trim().ifBlank { null },
                notes = state.notes.trim().ifBlank { null },
                receiptUri = state.receiptUri
            )

            when (result) {
                is AppResult.Success -> {
                    val tx = result.data
                    var reminderCreated = false
                    var nextDueLabel: String? = null

                    if (state.remindMonthly) {
                        val today = LocalDate.now()
                        val nextMonthDate = today.plusMonths(1)
                        val recRes = recurringUseCase.create(
                            kind = "EXPENSE",
                            accountId = account.id,
                            categoryId = category.id,
                            title = resolvedConcept,
                            rawAmount = amount.toPlainString(),
                            frequency = "MONTHLY",
                            startDate = nextMonthDate.toString(),
                            firstDayOfMonth = today.dayOfMonth.coerceIn(1, 31),
                            endOfMonth = false,
                            paymentMethodId = state.selectedPaymentMethodId
                        )
                        if (recRes is AppResult.Success) {
                            reminderCreated = true
                            nextDueLabel = formatShortDate(recRes.data.nextExecutionDate)
                        }
                    }

                    val methodName = state.paymentMethods
                        .firstOrNull { it.id == state.selectedPaymentMethodId }
                        ?.name
                    val remaining = account.currentBalance.subtract(tx.amount)

                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            showDirectPaySheet = false,
                            selectedPresetKey = null,
                            amount = "",
                            concept = "",
                            merchant = "",
                            notes = "",
                            receiptUri = null,
                            remindMonthly = false,
                            formError = null,
                            completedVoucher = PaymentVoucher(
                                title = resolvedConcept,
                                merchant = state.merchant.trim().ifBlank { null },
                                amount = tx.amount,
                                currency = account.currency,
                                accountName = account.name,
                                remainingAccountBalance = remaining,
                                categoryName = category.name,
                                paymentMethodName = methodName,
                                referenceCode = tx.referenceCode,
                                paidAtLabel = formatTodayLabel(),
                                isScheduledBill = false,
                                nextDueDateLabel = nextDueLabel,
                                reminderCreated = reminderCreated
                            )
                        )
                    }
                    loadAll(silent = true)
                }

                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            formError = result.message
                        )
                    }
                }
            }
        }
    }

    // ---- Confirmación de pago de recibo pendiente ----

    fun openBillPaymentSheet(bill: RecurringItem) {
        val state = _uiState.value
        val formattedAmt = bill.nextExecutionAmount.stripTrailingZeros().let {
            if (it.scale() <= 0) it.toBigInteger().toString()
            else bill.nextExecutionAmount.setScale(2, RoundingMode.HALF_UP).toPlainString()
        }
        val defaultAccountId = bill.accountId.takeIf { id -> state.accounts.any { it.id == id } }
            ?: state.accounts.firstOrNull()?.id

        _uiState.update {
            it.copy(
                payingBill = bill,
                billAmount = formattedAmt,
                billAccountId = defaultAccountId,
                billPaymentMethodId = state.selectedPaymentMethodId ?: state.paymentMethods.firstOrNull()?.id,
                billNotes = "",
                billError = null,
                isPayingBill = false
            )
        }
    }

    fun dismissBillPaymentSheet() {
        if (_uiState.value.isPayingBill) return
        _uiState.update {
            it.copy(
                payingBill = null,
                billAmount = "",
                billNotes = "",
                billError = null
            )
        }
    }

    fun setBillAmount(raw: String) {
        val cleaned = raw.replace(",", ".").filter { it.isDigit() || it == '.' }
        val parts = cleaned.split('.')
        val normalized = when {
            parts.size <= 1 -> cleaned.take(10)
            else -> "${parts[0].take(8)}.${parts[1].take(2)}"
        }
        _uiState.update { it.copy(billAmount = normalized, billError = null) }
    }

    fun restoreBillDefaultAmount() {
        val bill = _uiState.value.payingBill ?: return
        val formatted = bill.nextExecutionAmount.stripTrailingZeros().let {
            if (it.scale() <= 0) it.toBigInteger().toString()
            else bill.nextExecutionAmount.setScale(2, RoundingMode.HALF_UP).toPlainString()
        }
        _uiState.update { it.copy(billAmount = formatted, billError = null) }
    }

    fun selectBillAccount(accountId: Long) = _uiState.update { it.copy(billAccountId = accountId, billError = null) }
    fun selectBillPaymentMethod(methodId: Short?) = _uiState.update { it.copy(billPaymentMethodId = methodId) }
    fun setBillNotes(notes: String) = _uiState.update { it.copy(billNotes = notes) }

    fun confirmBillPayment() {
        val state = _uiState.value
        val bill = state.payingBill ?: return
        if (state.isPayingBill) return

        val account = state.accounts.firstOrNull { it.id == state.billAccountId }
        if (account == null) {
            _uiState.update { it.copy(billError = "Selecciona una cuenta para pagar este recibo") }
            return
        }
        val amount = ValidationUtils.parsePositiveAmount(state.billAmount)
        if (amount == null) {
            _uiState.update { it.copy(billError = "Ingresa un monto válido mayor a cero") }
            return
        }
        if (!account.allowNegative && amount > account.currentBalance) {
            _uiState.update { it.copy(billError = "Saldo insuficiente en ${account.name}") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isPayingBill = true, billError = null) }
            val result = recurringUseCase.executeNow(
                id = bill.id,
                rawAmount = state.billAmount,
                accountId = account.id,
                paymentMethodId = state.billPaymentMethodId,
                notes = state.billNotes.trim().ifBlank { null }
            )

            when (result) {
                is AppResult.Success -> {
                    val updated = result.data
                    val methodName = state.paymentMethods
                        .firstOrNull { it.id == state.billPaymentMethodId }
                        ?.name
                    val remaining = account.currentBalance.subtract(amount)
                    val nextDue = if (updated.active && !updated.completed) {
                        formatShortDate(updated.nextExecutionDate)
                    } else {
                        null
                    }

                    _uiState.update {
                        it.copy(
                            isPayingBill = false,
                            payingBill = null,
                            billAmount = "",
                            billNotes = "",
                            billError = null,
                            completedVoucher = PaymentVoucher(
                                title = bill.title,
                                merchant = null,
                                amount = amount,
                                currency = account.currency,
                                accountName = account.name,
                                remainingAccountBalance = remaining,
                                categoryName = bill.categoryName,
                                paymentMethodName = methodName,
                                referenceCode = null,
                                paidAtLabel = formatTodayLabel(),
                                isScheduledBill = true,
                                nextDueDateLabel = nextDue,
                                reminderCreated = false
                            )
                        )
                    }
                    loadAll(silent = true)
                }

                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isPayingBill = false,
                            billError = result.message
                        )
                    }
                }
            }
        }
    }

    fun dismissVoucher() {
        _uiState.update { it.copy(completedVoucher = null) }
    }

    private fun findBestCategoryId(categories: List<Category>, keywords: List<String>): Long? {
        if (categories.isEmpty()) return null
        for (keyword in keywords) {
            val match = categories.firstOrNull { cat ->
                cat.name.lowercase(Locale.forLanguageTag("es-PE")).contains(keyword)
            }
            if (match != null) return match.id
        }
        return null
    }

    private fun formatShortDate(isoDate: String): String = runCatching {
        val date = LocalDate.parse(isoDate)
        date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-PE")))
    }.getOrDefault(isoDate)

    private fun formatTodayLabel(): String =
        LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-PE")))
}
