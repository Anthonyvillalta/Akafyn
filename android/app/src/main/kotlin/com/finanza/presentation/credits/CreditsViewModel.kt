package com.finanza.presentation.credits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.domain.model.Account
import com.finanza.domain.model.CardPurchaseSimulation
import com.finanza.domain.model.Category
import com.finanza.domain.model.CreditCardItem
import com.finanza.domain.model.CreditsOverview
import com.finanza.domain.model.LoanItem
import com.finanza.domain.model.PaymentMethod
import com.finanza.domain.usecase.financial.ManageAccountsUseCase
import com.finanza.domain.usecase.financial.ManageCategoriesAndCatalogsUseCase
import com.finanza.domain.usecase.financial.ManageCreditsUseCase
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

data class CreditInstitutionPreset(
    val name: String,
    val colorHex: String
)

val loanLenderPresets: List<CreditInstitutionPreset> = listOf(
    CreditInstitutionPreset("Interbank", "#009C4A"),
    CreditInstitutionPreset("Mibanco", "#0D9488"),
    CreditInstitutionPreset("Caja Piura", "#C8102E"),
    CreditInstitutionPreset("BCP", "#002A8D"),
    CreditInstitutionPreset("BBVA", "#004481"),
    CreditInstitutionPreset("Scotiabank", "#DC2626"),
    CreditInstitutionPreset("Caja Arequipa", "#0369A1"),
    CreditInstitutionPreset("Caja Huancayo", "#B91C1C"),
    CreditInstitutionPreset("Otro", "#0047BA")
)

val cardIssuerPresets: List<CreditInstitutionPreset> = listOf(
    CreditInstitutionPreset("CMR Falabella", "#059669"),
    CreditInstitutionPreset("Banco Ripley", "#6D28D9"),
    CreditInstitutionPreset("Tarjeta Oh!", "#E11D48"),
    CreditInstitutionPreset("BCP", "#002A8D"),
    CreditInstitutionPreset("Interbank", "#009C4A"),
    CreditInstitutionPreset("BBVA", "#004481"),
    CreditInstitutionPreset("Scotiabank", "#DC2626"),
    CreditInstitutionPreset("iO", "#0EA5E9"),
    CreditInstitutionPreset("Otra", "#03236B")
)

val loanProductTypePresets: List<String> = listOf(
    "Préstamo Personal",
    "Crédito Refinanciado",
    "Compra de Deuda",
    "Préstamo Vehicular",
    "Crédito Hipotecario",
    "Capital de Trabajo",
    "Otro"
)

data class LoanFormSubmission(
    val editingLoanId: Long? = null,
    val lenderName: String,
    val name: String,
    val productType: String?,
    val contractNumber: String?,
    val disbursementDate: String?,
    val currency: String,
    val rawPrincipal: String,
    val rawFinancedAmount: String?,
    val rawInsuranceAmount: String?,
    val rawTotalInstallments: String,
    val rawPaidInstallments: String,
    val rawMonthlyInstallment: String?,
    val rawRemainingBalanceOverride: String?,
    val rawTea: String?,
    val rawTem: String?,
    val rawTcea: String?,
    val rawPaymentDay: String,
    val nextPaymentDate: String?,
    val colorHex: String,
    val notes: String?
)

data class CardPurchasePrefill(
    val card: CreditCardItem,
    val amount: String = "",
    val installments: Int = 1,
    val tea: String = "",
    val categoryId: Long? = null
)

data class CreditsUiState(
    val contentState: UiState<CreditsOverview> = UiState.Loading,
    val accounts: List<Account> = emptyList(),
    val expenseCategories: List<Category> = emptyList(),
    val paymentMethods: List<PaymentMethod> = emptyList(),
    val isSubmitting: Boolean = false,
    // Simulador de compra con tarjeta
    val simulatingCard: CreditCardItem? = null,
    val isSimulating: Boolean = false,
    val simulationResult: CardPurchaseSimulation? = null,
    val simulationError: String? = null
)

sealed interface CreditsEffect {
    data class ShowMessage(val message: String) : CreditsEffect
}

@HiltViewModel
class CreditsViewModel @Inject constructor(
    private val creditsUseCase: ManageCreditsUseCase,
    private val accountsUseCase: ManageAccountsUseCase,
    private val catalogsUseCase: ManageCategoriesAndCatalogsUseCase,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreditsUiState())
    val uiState: StateFlow<CreditsUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<CreditsEffect>()
    val effects: SharedFlow<CreditsEffect> = _effects.asSharedFlow()

    init {
        loadAll()
        viewModelScope.launch {
            eventsBus.events.collect { loadAll(silent = true) }
        }
    }

    fun loadAll(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent && _uiState.value.contentState !is UiState.Success) {
                _uiState.update { it.copy(contentState = UiState.Loading) }
            }

            coroutineScope {
                val overviewDef = async { creditsUseCase.getOverview() }
                val accountsDef = async { accountsUseCase.list(includeInactive = false) }
                val categoriesDef = async { catalogsUseCase.categories("EXPENSE") }
                val methodsDef = async { catalogsUseCase.paymentMethods() }

                val overviewRes = overviewDef.await()
                val accountsRes = accountsDef.await()
                val categoriesRes = categoriesDef.await()
                val methodsRes = methodsDef.await()

                val activeAccounts = (accountsRes as? AppResult.Success)?.data?.accounts ?: _uiState.value.accounts
                val expenseCats = (categoriesRes as? AppResult.Success)?.data
                    ?.filter { it.flowType == "EXPENSE" && it.active }
                    ?: _uiState.value.expenseCategories
                val methods = (methodsRes as? AppResult.Success)?.data ?: _uiState.value.paymentMethods

                _uiState.update { current ->
                    current.copy(
                        accounts = activeAccounts,
                        expenseCategories = expenseCats,
                        paymentMethods = methods,
                        contentState = when (overviewRes) {
                            is AppResult.Success -> UiState.Success(overviewRes.data)
                            is AppResult.Error -> if (current.contentState is UiState.Success) {
                                current.contentState
                            } else {
                                UiState.Error(overviewRes.message)
                            }
                        }
                    )
                }
            }
        }
    }

    fun saveLoan(form: LoanFormSubmission, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val res = if (form.editingLoanId == null) {
                creditsUseCase.createLoan(
                    lenderName = form.lenderName,
                    name = form.name,
                    productType = form.productType,
                    contractNumber = form.contractNumber,
                    disbursementDate = form.disbursementDate,
                    currency = form.currency,
                    rawPrincipal = form.rawPrincipal,
                    rawFinancedAmount = form.rawFinancedAmount,
                    rawInsuranceAmount = form.rawInsuranceAmount,
                    rawTotalInstallments = form.rawTotalInstallments,
                    rawPaidInstallments = form.rawPaidInstallments,
                    rawMonthlyInstallment = form.rawMonthlyInstallment,
                    rawRemainingBalanceOverride = form.rawRemainingBalanceOverride,
                    rawTea = form.rawTea,
                    rawTem = form.rawTem,
                    rawTcea = form.rawTcea,
                    rawPaymentDay = form.rawPaymentDay,
                    nextPaymentDate = form.nextPaymentDate,
                    colorHex = form.colorHex,
                    notes = form.notes
                )
            } else {
                creditsUseCase.updateLoan(
                    loanId = form.editingLoanId,
                    lenderName = form.lenderName,
                    name = form.name,
                    productType = form.productType,
                    contractNumber = form.contractNumber,
                    disbursementDate = form.disbursementDate,
                    currency = form.currency,
                    rawPrincipal = form.rawPrincipal,
                    rawFinancedAmount = form.rawFinancedAmount,
                    rawInsuranceAmount = form.rawInsuranceAmount,
                    rawTotalInstallments = form.rawTotalInstallments,
                    rawPaidInstallments = form.rawPaidInstallments,
                    rawMonthlyInstallment = form.rawMonthlyInstallment,
                    rawRemainingBalanceOverride = form.rawRemainingBalanceOverride,
                    rawTea = form.rawTea,
                    rawTem = form.rawTem,
                    rawTcea = form.rawTcea,
                    rawPaymentDay = form.rawPaymentDay,
                    nextPaymentDate = form.nextPaymentDate,
                    colorHex = form.colorHex,
                    notes = form.notes
                )
            }
            when (res) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    val msg = if (form.editingLoanId == null) {
                        "Préstamo '${res.data.name}' registrado"
                    } else {
                        "Préstamo '${res.data.name}' actualizado"
                    }
                    _effects.emit(CreditsEffect.ShowMessage(msg))
                    onDone()
                    loadAll(silent = true)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(CreditsEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun payLoan(
        loan: LoanItem,
        accountId: Long?,
        rawAmount: String?,
        paymentType: String,
        paymentMethodId: Short?,
        notes: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (
                val res = creditsUseCase.payLoan(
                    loanId = loan.id,
                    accountId = accountId,
                    rawAmount = rawAmount,
                    paymentType = paymentType,
                    paymentMethodId = paymentMethodId,
                    notes = notes
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    val msg = if (res.data.status == "PAID_OFF") {
                        "¡Felicidades! Liquidaste '${loan.name}'"
                    } else {
                        "Pago de '${loan.name}' registrado"
                    }
                    _effects.emit(CreditsEffect.ShowMessage(msg))
                    onDone()
                    loadAll(silent = true)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(CreditsEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun deleteLoan(loanId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val res = creditsUseCase.deleteLoan(loanId)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(CreditsEffect.ShowMessage("Préstamo eliminado"))
                    onDone()
                    loadAll(silent = true)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(CreditsEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun createCreditCard(
        issuerName: String,
        name: String,
        lastFourDigits: String?,
        currency: String,
        rawCreditLimit: String,
        rawInitialUsed: String,
        rawClosingDay: String,
        rawPaymentDueDay: String,
        rawTea: String?,
        colorHex: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (
                val res = creditsUseCase.createCreditCard(
                    issuerName = issuerName,
                    name = name,
                    lastFourDigits = lastFourDigits,
                    currency = currency,
                    rawCreditLimit = rawCreditLimit,
                    rawInitialUsed = rawInitialUsed,
                    rawClosingDay = rawClosingDay,
                    rawPaymentDueDay = rawPaymentDueDay,
                    rawTea = rawTea,
                    colorHex = colorHex
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(CreditsEffect.ShowMessage("Tarjeta '${res.data.name}' agregada"))
                    onDone()
                    loadAll(silent = true)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(CreditsEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun openSimulator(card: CreditCardItem) {
        _uiState.update {
            it.copy(
                simulatingCard = card,
                isSimulating = false,
                simulationResult = null,
                simulationError = null
            )
        }
    }

    fun closeSimulator() {
        _uiState.update {
            it.copy(
                simulatingCard = null,
                isSimulating = false,
                simulationResult = null,
                simulationError = null
            )
        }
    }

    fun runPurchaseSimulation(
        cardId: Long,
        rawAmount: String,
        installments: Int,
        rawTea: String?,
        categoryId: Long?
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSimulating = true, simulationError = null) }
            when (
                val res = creditsUseCase.simulateCardPurchase(
                    cardId = cardId,
                    rawAmount = rawAmount,
                    installments = installments,
                    rawTea = rawTea,
                    categoryId = categoryId
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSimulating = false,
                            simulationResult = res.data,
                            simulationError = null
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSimulating = false,
                            simulationResult = null,
                            simulationError = res.message
                        )
                    }
                }
            }
        }
    }

    fun registerCardPurchase(
        cardId: Long,
        categoryId: Long?,
        merchant: String,
        description: String,
        rawAmount: String,
        installments: Int,
        rawTea: String?,
        notes: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (
                val res = creditsUseCase.registerCardPurchase(
                    cardId = cardId,
                    categoryId = categoryId,
                    merchant = merchant,
                    description = description,
                    rawAmount = rawAmount,
                    installments = installments,
                    rawTea = rawTea,
                    notes = notes
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(CreditsEffect.ShowMessage("Compra registrada en ${res.data.name}"))
                    onDone()
                    loadAll(silent = true)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(CreditsEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun payCreditCard(
        card: CreditCardItem,
        accountId: Long?,
        rawAmount: String,
        paymentMethodId: Short?,
        notes: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (
                val res = creditsUseCase.payCreditCard(
                    cardId = card.id,
                    accountId = accountId,
                    rawAmount = rawAmount,
                    paymentMethodId = paymentMethodId,
                    notes = notes
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(CreditsEffect.ShowMessage("Pago registrado en ${card.name}. Línea liberada."))
                    onDone()
                    loadAll(silent = true)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(CreditsEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun deleteCreditCard(cardId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val res = creditsUseCase.deleteCreditCard(cardId)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(CreditsEffect.ShowMessage("Tarjeta eliminada"))
                    onDone()
                    loadAll(silent = true)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(CreditsEffect.ShowMessage(res.message))
                }
            }
        }
    }
}
