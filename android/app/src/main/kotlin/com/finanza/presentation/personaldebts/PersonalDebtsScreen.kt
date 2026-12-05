package com.finanza.presentation.personaldebts

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.common.DateTimeUtils
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.core.common.ValidationUtils
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.Account
import com.finanza.domain.model.PersonalDebtItem
import com.finanza.domain.model.PersonalDebtsOverview
import com.finanza.domain.repository.PersonalDebtRepository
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
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URLEncoder
import java.time.LocalDate
import javax.inject.Inject

data class PersonalDebtsUiState(
    val contentState: UiState<PersonalDebtsOverview> = UiState.Loading,
    val accounts: List<Account> = emptyList(),
    val isSubmitting: Boolean = false
)

sealed interface PersonalDebtEffect {
    data class ShowMessage(val message: String) : PersonalDebtEffect
}

@HiltViewModel
class PersonalDebtsViewModel @Inject constructor(
    private val debtRepository: PersonalDebtRepository,
    private val manageAccountsUseCase: ManageAccountsUseCase,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(PersonalDebtsUiState())
    val uiState: StateFlow<PersonalDebtsUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<PersonalDebtEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<PersonalDebtEffect> = _effects.asSharedFlow()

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
            val overviewRes = debtRepository.getOverview()
            val accountsRes = manageAccountsUseCase.list(includeInactive = false)
            val accounts = (accountsRes as? AppResult.Success)?.data?.accounts.orEmpty()
            _uiState.update { s ->
                s.copy(
                    accounts = accounts,
                    contentState = when (overviewRes) {
                        is AppResult.Success -> UiState.Success(overviewRes.data)
                        is AppResult.Error -> UiState.Error(overviewRes.message)
                    }
                )
            }
        }
    }

    fun createDebt(
        direction: String,
        counterpartyName: String,
        counterpartyPhone: String?,
        concept: String,
        currency: String,
        rawAmount: String,
        rawRatePct: String,
        interestPeriod: String,
        rawTermCount: String,
        rawTermDays: String?,
        dueDate: String?,
        disbursementAccountId: Long?,
        notes: String?,
        onDone: () -> Unit
    ) {
        val parsed = ValidationUtils.parsePositiveAmount(rawAmount)
        if (counterpartyName.trim().length < 2) {
            _effects.tryEmit(PersonalDebtEffect.ShowMessage("Ingresa el nombre de la persona"))
            return
        }
        if (concept.trim().length < 2) {
            _effects.tryEmit(PersonalDebtEffect.ShowMessage("Ingresa el concepto"))
            return
        }
        if (parsed == null) {
            _effects.tryEmit(PersonalDebtEffect.ShowMessage("Ingresa un capital válido mayor a cero"))
            return
        }
        val rate = if (interestPeriod == "NONE") {
            BigDecimal.ZERO
        } else {
            rawRatePct.trim().replace(",", ".").toBigDecimalOrNull()?.coerceAtLeast(BigDecimal.ZERO) ?: BigDecimal.ZERO
        }
        if (interestPeriod != "NONE" && rate <= BigDecimal.ZERO) {
            _effects.tryEmit(PersonalDebtEffect.ShowMessage("Ingresa una tasa de interés mayor a 0% o selecciona Sin interés"))
            return
        }
        val termCount = rawTermCount.trim().toIntOrNull()?.coerceIn(1, 365) ?: 1
        val termDays = rawTermDays?.trim()?.toIntOrNull()?.takeIf { it in 1..1825 }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (
                val res = debtRepository.createDebt(
                    direction = direction,
                    counterpartyName = counterpartyName,
                    counterpartyPhone = counterpartyPhone,
                    concept = concept,
                    currency = currency,
                    amount = parsed,
                    interestRatePct = rate,
                    interestPeriod = interestPeriod,
                    termCount = termCount,
                    termDays = termDays,
                    startDate = LocalDate.now().toString(),
                    dueDate = dueDate,
                    disbursementAccountId = disbursementAccountId,
                    notes = notes
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(PersonalDebtEffect.ShowMessage("Préstamo personal registrado"))
                    onDone()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(PersonalDebtEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun recordPayment(
        debtId: Long,
        rawAmount: String,
        accountId: Long?,
        renewAfterPayment: Boolean,
        rawNextRatePct: String?,
        notes: String?,
        onDone: () -> Unit
    ) {
        val parsed = ValidationUtils.parsePositiveAmount(rawAmount)
        if (parsed == null) {
            _effects.tryEmit(PersonalDebtEffect.ShowMessage("Ingresa un monto válido"))
            return
        }
        val nextRate = rawNextRatePct?.trim()?.replace(",", ".")?.toBigDecimalOrNull()?.takeIf { it >= BigDecimal.ZERO }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (
                val res = debtRepository.recordPayment(
                    debtId = debtId,
                    amount = parsed,
                    accountId = accountId,
                    renewAfterPayment = renewAfterPayment,
                    nextPeriodRatePct = nextRate,
                    notes = notes
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    val msg = if (renewAfterPayment) {
                        "Interés registrado y nuevo periodo generado"
                    } else {
                        "Abono registrado correctamente"
                    }
                    _effects.emit(PersonalDebtEffect.ShowMessage(msg))
                    onDone()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(PersonalDebtEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun extendDebt(
        debtId: Long,
        rawExtraPeriods: String,
        rawExtraDays: String?,
        rawRatePct: String?,
        applyOnRemaining: Boolean,
        notes: String?,
        onDone: () -> Unit
    ) {
        val periods = rawExtraPeriods.trim().toIntOrNull()?.coerceIn(1, 365) ?: 1
        val days = rawExtraDays?.trim()?.toIntOrNull()?.takeIf { it in 1..1825 }
        val rate = rawRatePct?.trim()?.replace(",", ".")?.toBigDecimalOrNull()?.takeIf { it >= BigDecimal.ZERO }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (
                val res = debtRepository.extendDebt(
                    debtId = debtId,
                    extraPeriods = periods,
                    extraDays = days,
                    interestRatePct = rate,
                    applyOnRemaining = applyOnRemaining,
                    notes = notes
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(PersonalDebtEffect.ShowMessage("Plazo renovado con nuevo interés"))
                    onDone()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(PersonalDebtEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun deleteDebt(debtId: Long) {
        viewModelScope.launch {
            when (val res = debtRepository.deleteDebt(debtId)) {
                is AppResult.Success -> _effects.emit(PersonalDebtEffect.ShowMessage("Registro eliminado"))
                is AppResult.Error -> _effects.emit(PersonalDebtEffect.ShowMessage(res.message))
            }
        }
    }
}

private val DebtMidnightDeep = Color(0xFF02113B)
private val DebtMidnightNavy = Color(0xFF03236B)
private val DebtCobalt = Color(0xFF0047BA)
private val DebtAzure = Color(0xFF1F74E6)
private val DebtInkTitle = Color(0xFF061B4E)
private val DebtInkMuted = Color(0xFF52668A)
private val DebtBorder = Color(0xFFE2ECFA)
private val DebtSoftBg = Color(0xFFF5F9FF)
private val DebtEmerald = Color(0xFF059669)
private val DebtRose = Color(0xFFE11D48)
private val DebtAmber = Color(0xFFD97706)
private val DebtViolet = Color(0xFF7C3AED)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalDebtsScreen(
    onBack: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    viewModel: PersonalDebtsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val context = LocalContext.current

    var selectedTab by remember { mutableStateOf("RECEIVABLE") } // RECEIVABLE, PAYABLE, SETTLED
    var showCreateSheet by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<PersonalDebtItem?>(null) }
    var extendTarget by remember { mutableStateOf<PersonalDebtItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            if (eff is PersonalDebtEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!state.isSubmitting) showCreateSheet = false },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            dragHandle = null
        ) {
            CreatePersonalDebtSheet(
                initialDirection = if (selectedTab == "PAYABLE") "PAYABLE" else "RECEIVABLE",
                accounts = state.accounts,
                isSubmitting = state.isSubmitting,
                onDismiss = { if (!state.isSubmitting) showCreateSheet = false },
                onSave = { dir, name, phone, concept, curr, amt, rate, period, termCount, termDays, due, disburseAccId, notes ->
                    viewModel.createDebt(
                        direction = dir,
                        counterpartyName = name,
                        counterpartyPhone = phone,
                        concept = concept,
                        currency = curr,
                        rawAmount = amt,
                        rawRatePct = rate,
                        interestPeriod = period,
                        rawTermCount = termCount,
                        rawTermDays = termDays,
                        dueDate = due,
                        disbursementAccountId = disburseAccId,
                        notes = notes
                    ) {
                        showCreateSheet = false
                    }
                }
            )
        }
    }

    paymentTarget?.let { target ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!state.isSubmitting) paymentTarget = null },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            dragHandle = null
        ) {
            RecordDebtPaymentSheet(
                debt = target,
                accounts = state.accounts,
                isSubmitting = state.isSubmitting,
                onDismiss = { if (!state.isSubmitting) paymentTarget = null },
                onConfirm = { amt, accId, renew, nextRate, notes ->
                    viewModel.recordPayment(target.id, amt, accId, renew, nextRate, notes) {
                        paymentTarget = null
                    }
                }
            )
        }
    }

    extendTarget?.let { target ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!state.isSubmitting) extendTarget = null },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            dragHandle = null
        ) {
            ExtendPersonalDebtSheet(
                debt = target,
                isSubmitting = state.isSubmitting,
                onDismiss = { if (!state.isSubmitting) extendTarget = null },
                onConfirm = { periods, days, rate, onRemaining, notes ->
                    viewModel.extendDebt(target.id, periods, days, rate, onRemaining, notes) {
                        extendTarget = null
                    }
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DebtMidnightDeep)
                .statusBarsPadding()
        )

        when (val content = state.contentState) {
            is UiState.Loading -> {
                PersonalDebtsHero(overview = null, onBack = onBack, onAdd = { showCreateSheet = true })
                FinanzaLoadingState("Cargando préstamos personales...")
            }
            is UiState.Error -> {
                PersonalDebtsHero(overview = null, onBack = onBack, onAdd = { showCreateSheet = true })
                FinanzaErrorState(content.message, onRetry = viewModel::loadAll)
            }
            is UiState.Empty -> Unit
            is UiState.Success -> {
                val overview = content.data
                val filtered = overview.items.filter { item ->
                    when (selectedTab) {
                        "SETTLED" -> item.status == "SETTLED"
                        "PAYABLE" -> item.status != "SETTLED" && item.direction == "PAYABLE"
                        else -> item.status != "SETTLED" && item.direction == "RECEIVABLE"
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        PersonalDebtsHero(
                            overview = overview,
                            onBack = onBack,
                            onAdd = { showCreateSheet = true }
                        )
                    }

                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            shape = RoundedCornerShape(50),
                            color = Color.White,
                            border = BorderStroke(1.dp, DebtBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    Triple("RECEIVABLE", "Me deben", overview.openReceivableCount),
                                    Triple("PAYABLE", "Debo", overview.openPayableCount),
                                    Triple("SETTLED", "Saldadas", overview.settledCount)
                                ).forEach { (key, label, count) ->
                                    val active = selectedTab == key
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (active) DebtMidnightNavy else Color.Transparent)
                                            .clickable { selectedTab = key }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$label ($count)",
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) Color.White else DebtInkMuted,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, DebtBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.People,
                                        contentDescription = null,
                                        tint = DebtCobalt,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = when (selectedTab) {
                                            "PAYABLE" -> "No tienes préstamos pendientes por pagar"
                                            "SETTLED" -> "Aún no tienes deudas saldadas"
                                            else -> "Nadie te debe dinero ahora"
                                        },
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DebtInkTitle,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Registra préstamos con o sin interés (semanal, quincenal, mensual o por días) y controla cobros, intereses y renovaciones.",
                                        fontSize = 12.sp,
                                        color = DebtInkMuted,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { showCreateSheet = true },
                                        shape = RoundedCornerShape(50),
                                        color = DebtMidnightNavy
                                    ) {
                                        Text(
                                            text = "+ Nuevo préstamo / deuda",
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { debt ->
                            PersonalDebtBentoCard(
                                debt = debt,
                                onPay = { paymentTarget = debt },
                                onExtend = { extendTarget = debt },
                                onWhatsAppRemind = { shareWhatsAppReminder(context, debt) },
                                onDelete = { viewModel.deleteDebt(debt.id) },
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalDebtsHero(
    overview: PersonalDebtsOverview?,
    onBack: () -> Unit,
    onAdd: () -> Unit
) {
    val heroShape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(14.dp, heroShape, ambientColor = DebtMidnightDeep.copy(alpha = 0.25f))
            .clip(heroShape)
            .background(Brush.verticalGradient(listOf(DebtMidnightDeep, DebtMidnightNavy, DebtCobalt, DebtAzure)))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF4CA2FF).copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.92f),
                    radius = size.width * 0.70f
                ),
                radius = size.width * 0.70f,
                center = Offset(size.width * 0.5f, size.height * 0.92f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = "Préstamos y deudas",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onAdd),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Nueva deuda",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (overview != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Balance neto entre personas",
                    fontSize = 12.5.sp,
                    color = Color.White.copy(alpha = 0.76f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = CurrencyFormatter.format(overview.netBalance, overview.baseCurrency, showSign = true),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 33.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (overview.netBalance >= BigDecimal.ZERO) Color(0xFF6EE7B7) else Color(0xFFFDA4AF)
                )

                if (overview.totalExpectedInterestReceivable > BigDecimal.ZERO || overview.totalExpectedInterestPayable > BigDecimal.ZERO) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        val txt = buildString {
                            if (overview.totalExpectedInterestReceivable > BigDecimal.ZERO) {
                                append("Ganancia en intereses: +${CurrencyFormatter.format(overview.totalExpectedInterestReceivable, overview.baseCurrency)}")
                            }
                            if (overview.totalExpectedInterestPayable > BigDecimal.ZERO) {
                                if (isNotEmpty()) append(" · ")
                                append("Intereses por pagar: ${CurrencyFormatter.format(overview.totalExpectedInterestPayable, overview.baseCurrency)}")
                            }
                        }
                        Text(
                            text = txt,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFDCFCE7),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Me deben", fontSize = 11.sp, color = Color.White.copy(alpha = 0.78f))
                            Text(
                                text = CurrencyFormatter.format(overview.totalReceivable, overview.baseCurrency),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color(0xFF6EE7B7),
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Debo", fontSize = 11.sp, color = Color.White.copy(alpha = 0.78f))
                            Text(
                                text = CurrencyFormatter.format(overview.totalPayable, overview.baseCurrency),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color(0xFFFDA4AF),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalDebtBentoCard(
    debt: PersonalDebtItem,
    onPay: () -> Unit,
    onExtend: () -> Unit,
    onWhatsAppRemind: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isReceivable = debt.direction == "RECEIVABLE"
    val isSettled = debt.status == "SETTLED"
    val hasInterest = debt.interestRatePct > BigDecimal.ZERO || debt.interestAmount > BigDecimal.ZERO
    val accent = when {
        isSettled -> DebtEmerald
        isReceivable -> DebtEmerald
        else -> DebtRose
    }
    val progress = (debt.progressPercentage.toFloat() / 100f).coerceIn(0f, 1f)
    val cardShape = RoundedCornerShape(22.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(5.dp, cardShape, ambientColor = DebtMidnightNavy.copy(alpha = 0.06f)),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, DebtBorder)
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = debt.counterpartyName.take(2).uppercase(),
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                }
                Spacer(modifier = Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = debt.counterpartyName,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DebtInkTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (hasInterest) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFF3E8FF)
                            ) {
                                Text(
                                    text = formatRateBadge(debt),
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DebtViolet,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = debt.concept,
                        fontSize = 11.5.sp,
                        color = DebtInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = CurrencyFormatter.format(
                            if (isSettled) debt.totalAmount else debt.remainingAmount,
                            debt.currency
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accent
                    )
                    Text(
                        text = if (isSettled) "Saldada" else if (isReceivable) "por cobrar" else "por pagar",
                        fontSize = 10.5.sp,
                        color = DebtInkMuted
                    )
                }
            }

            // Franja de fecha de vencimiento / estado
            if (!isSettled && debt.dueDate != null) {
                Spacer(modifier = Modifier.height(9.dp))
                val days = debt.daysUntilDue
                val (dueText, dueBg, dueFg) = when {
                    days != null && days < 0L -> Triple(
                        "Vencida hace ${-days} ${if (-days == 1L) "día" else "días"} · ${DateTimeUtils.formatLocalDate(debt.dueDate)}",
                        Color(0xFFFFF0F3),
                        DebtRose
                    )
                    days == 0L -> Triple(
                        "Vence hoy · ${DateTimeUtils.formatLocalDate(debt.dueDate)}",
                        Color(0xFFFFF7ED),
                        DebtAmber
                    )
                    days != null && days <= 5L -> Triple(
                        "Vence en $days ${if (days == 1L) "día" else "días"} · ${DateTimeUtils.formatLocalDate(debt.dueDate)}",
                        Color(0xFFEEF4FF),
                        DebtCobalt
                    )
                    else -> Triple(
                        "Fecha de pago: ${DateTimeUtils.formatLocalDate(debt.dueDate)}",
                        DebtSoftBg,
                        DebtInkMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = dueBg
                ) {
                    Text(
                        text = dueText,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = dueFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Desglose de capital + interés si el préstamo tiene interés
            if (hasInterest) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = DebtSoftBg,
                    border = BorderStroke(1.dp, DebtBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniLoanMetric(
                            label = if (isSettled) "Capital" else "Capital vivo",
                            value = CurrencyFormatter.format(
                                if (isSettled) debt.originalAmount else debt.remainingPrincipal,
                                debt.currency
                            ),
                            valueColor = DebtInkTitle
                        )
                        MiniLoanMetric(
                            label = if (isSettled) "Interés total" else "Interés pend.",
                            value = "+${CurrencyFormatter.format(if (isSettled) debt.interestAmount else debt.pendingInterestAmount, debt.currency)}",
                            valueColor = if (isReceivable) DebtEmerald else DebtAmber
                        )
                        MiniLoanMetric(
                            label = "Total pactado",
                            value = CurrencyFormatter.format(debt.totalAmount, debt.currency),
                            valueColor = DebtCobalt
                        )
                    }
                }
            }

            if (!isSettled && debt.paidAmount > BigDecimal.ZERO) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFE8F0FC))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceAtLeast(0.05f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(accent)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Abonado: ${CurrencyFormatter.format(debt.paidAmount, debt.currency)} de ${CurrencyFormatter.format(debt.totalAmount, debt.currency)} (${debt.progressPercentage.setScale(0, RoundingMode.HALF_UP)}%)",
                    fontSize = 11.sp,
                    color = DebtInkMuted
                )
            }

            Spacer(modifier = Modifier.height(11.dp))
            HorizontalDivider(color = Color(0xFFEDF3FC))
            Spacer(modifier = Modifier.height(9.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (!isSettled) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onPay),
                                shape = RoundedCornerShape(50),
                                color = DebtMidnightNavy
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Payments,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isReceivable) "Cobrar" else "Pagar",
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        if (hasInterest) {
                            item {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable(onClick = onExtend),
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFF3E8FF),
                                    border = BorderStroke(1.dp, Color(0xFFDDD6FE))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Autorenew,
                                            contentDescription = null,
                                            tint = DebtViolet,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Renovar",
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DebtViolet
                                        )
                                    }
                                }
                            }
                        }

                        if (isReceivable) {
                            item {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable(onClick = onWhatsAppRemind),
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFE6F9F0),
                                    border = BorderStroke(1.dp, Color(0xFFB7F0D4))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = null,
                                            tint = DebtEmerald,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Recordar",
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DebtEmerald
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = DebtEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Completada",
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DebtEmerald
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Eliminar",
                    tint = DebtInkMuted,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onDelete)
                )
            }
        }
    }
}

@Composable
private fun MiniLoanMetric(
    label: String,
    value: String,
    valueColor: Color
) {
    Column {
        Text(
            text = label,
            fontSize = 10.sp,
            color = DebtInkMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor
        )
    }
}

private fun formatRateBadge(debt: PersonalDebtItem): String {
    val rateTxt = debt.interestRatePct.stripTrailingZeros().toPlainString()
    return when (debt.interestPeriod) {
        "WEEKLY" -> "$rateTxt% Semanal"
        "BIWEEKLY" -> "$rateTxt% Quincenal"
        "MONTHLY" -> "$rateTxt% Mensual"
        "DAILY" -> "$rateTxt% Diario"
        "FIXED" -> debt.termDays?.let { "$rateTxt% · ${it}d" } ?: "$rateTxt% Fijo"
        else -> "$rateTxt%"
    }
}

@Composable
private fun CreatePersonalDebtSheet(
    initialDirection: String,
    accounts: List<Account>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        direction: String,
        counterpartyName: String,
        phone: String?,
        concept: String,
        currency: String,
        amount: String,
        ratePct: String,
        interestPeriod: String,
        termCount: String,
        termDays: String?,
        dueDate: String?,
        disbursementAccountId: Long?,
        notes: String?
    ) -> Unit
) {
    var direction by remember { mutableStateOf(initialDirection) }
    var counterparty by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var concept by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("PEN") }
    var interestPeriod by remember { mutableStateOf("MONTHLY") } // NONE, MONTHLY, BIWEEKLY, WEEKLY, FIXED, DAILY
    var ratePct by remember { mutableStateOf("20") }
    var termCount by remember { mutableStateOf("1") }
    var termDays by remember { mutableStateOf("15") }
    var selectedNoInterestDays by remember { mutableStateOf<Long?>(15L) }
    var disbursementAccountId by remember { mutableStateOf<Long?>(null) }

    val today = remember { LocalDate.now() }
    val principalPreview = amount.replace(",", ".").toBigDecimalOrNull() ?: BigDecimal.ZERO
    val ratePreview = if (interestPeriod == "NONE") BigDecimal.ZERO else (ratePct.replace(",", ".").toBigDecimalOrNull() ?: BigDecimal.ZERO)
    val countPreview = (termCount.toIntOrNull() ?: 1).coerceAtLeast(1)
    val daysPreview = (termDays.toIntOrNull() ?: 15).coerceAtLeast(1)

    val interestPreview = when (interestPeriod) {
        "NONE" -> BigDecimal.ZERO
        "FIXED" -> principalPreview.multiply(ratePreview).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
        else -> principalPreview.multiply(ratePreview).multiply(BigDecimal.valueOf(countPreview.toLong()))
            .divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
    }
    val totalPreview = principalPreview.add(interestPreview)
    val dueDatePreview: LocalDate? = when (interestPeriod) {
        "NONE" -> selectedNoInterestDays?.let { today.plusDays(it) }
        "FIXED" -> today.plusDays(daysPreview.toLong())
        "DAILY" -> today.plusDays(countPreview.toLong())
        "WEEKLY" -> today.plusWeeks(countPreview.toLong())
        "BIWEEKLY" -> today.plusDays(15L * countPreview)
        "MONTHLY" -> today.plusMonths(countPreview.toLong())
        else -> null
    }

    val periodOptions = listOf(
        "NONE" to "Sin interés",
        "MONTHLY" to "Mensual",
        "BIWEEKLY" to "Quincenal",
        "WEEKLY" to "Semanal",
        "FIXED" to "Por días (fijo)",
        "DAILY" to "Diario"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Nuevo préstamo / deuda",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DebtInkTitle
            )
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Cerrar",
                tint = DebtInkMuted,
                modifier = Modifier
                    .size(22.dp)
                    .clickable(enabled = !isSubmitting, onClick = onDismiss)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("RECEIVABLE" to "Yo presto (Me deben)", "PAYABLE" to "Me prestan (Debo)").forEach { (dir, label) ->
                val active = direction == dir
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { direction = dir },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) (if (dir == "RECEIVABLE") DebtEmerald else DebtRose) else DebtSoftBg,
                    border = BorderStroke(1.dp, if (active) Color.Transparent else DebtBorder)
                ) {
                    Text(
                        text = label,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else DebtInkTitle,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                    )
                }
            }
        }

        OutlinedTextField(
            value = counterparty,
            onValueChange = { counterparty = it },
            label = { Text("Persona") },
            placeholder = { Text("Ej. Carlos Pérez") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DebtCobalt, unfocusedBorderColor = DebtBorder)
        )

        OutlinedTextField(
            value = concept,
            onValueChange = { concept = it },
            label = { Text("Concepto") },
            placeholder = { Text("Ej. Préstamo personal, Capital") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DebtCobalt, unfocusedBorderColor = DebtBorder)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = amount,
                onValueChange = { raw ->
                    val cleaned = raw.replace(",", ".")
                    if (cleaned.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))) amount = cleaned
                },
                label = { Text("Capital ($currency)") },
                placeholder = { Text("Ej. 1000") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DebtCobalt, unfocusedBorderColor = DebtBorder)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("PEN", "USD").forEach { curr ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { currency = curr },
                        shape = RoundedCornerShape(10.dp),
                        color = if (currency == curr) DebtMidnightNavy else DebtSoftBg
                    ) {
                        Text(
                            text = curr,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (currency == curr) Color.White else DebtInkTitle,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Modalidad de interés
        Text(
            text = "Interés y modalidad de cobro",
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = DebtInkTitle
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(periodOptions) { (code, lbl) ->
                val active = interestPeriod == code
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            interestPeriod = code
                            if (code == "BIWEEKLY" && ratePct == "20") ratePct = "15"
                            if (code == "MONTHLY" && ratePct == "15") ratePct = "20"
                            if (code == "WEEKLY" && ratePct == "20") ratePct = "10"
                        },
                    shape = RoundedCornerShape(50),
                    color = if (active) DebtMidnightNavy else DebtSoftBg,
                    border = BorderStroke(1.dp, if (active) DebtMidnightNavy else DebtBorder)
                ) {
                    Text(
                        text = lbl,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else DebtInkTitle,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        if (interestPeriod != "NONE") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val rateLabel = when (interestPeriod) {
                    "WEEKLY" -> "Tasa % / sem."
                    "BIWEEKLY" -> "Tasa % / quinc."
                    "MONTHLY" -> "Tasa % / mes"
                    "DAILY" -> "Tasa % / día"
                    else -> "Tasa única %"
                }
                OutlinedTextField(
                    value = ratePct,
                    onValueChange = { raw ->
                        val cleaned = raw.replace(",", ".")
                        if (cleaned.matches(Regex("^\\d{0,3}(\\.\\d{0,2})?$"))) ratePct = cleaned
                    },
                    label = { Text(rateLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DebtCobalt, unfocusedBorderColor = DebtBorder)
                )

                if (interestPeriod == "FIXED") {
                    OutlinedTextField(
                        value = termDays,
                        onValueChange = { raw ->
                            if (raw.matches(Regex("^\\d{0,4}$"))) termDays = raw
                        },
                        label = { Text("Días de plazo") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DebtCobalt, unfocusedBorderColor = DebtBorder)
                    )
                } else {
                    val countLabel = when (interestPeriod) {
                        "WEEKLY" -> "N° semanas"
                        "BIWEEKLY" -> "N° quincenas"
                        "MONTHLY" -> "N° meses"
                        else -> "N° días"
                    }
                    OutlinedTextField(
                        value = termCount,
                        onValueChange = { raw ->
                            if (raw.matches(Regex("^\\d{0,3}$"))) termCount = raw
                        },
                        label = { Text(countLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DebtCobalt, unfocusedBorderColor = DebtBorder)
                    )
                }
            }

            // Chips rápidos de tasa
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("5", "10", "15", "20", "25", "30")) { preset ->
                    val active = ratePct == preset
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { ratePct = preset },
                        shape = RoundedCornerShape(50),
                        color = if (active) Color(0xFFF3E8FF) else Color.White,
                        border = BorderStroke(1.dp, if (active) DebtViolet else DebtBorder)
                    ) {
                        Text(
                            text = "$preset%",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) DebtViolet else DebtInkMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Calculadora en vivo
            if (principalPreview > BigDecimal.ZERO) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFEEF4FF),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                ) {
                    Column(
                        modifier = Modifier.padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Capital", fontSize = 12.sp, color = DebtInkMuted)
                            Text(
                                CurrencyFormatter.format(principalPreview, currency),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DebtInkTitle
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Interés (${ratePct.ifBlank { "0" }}%)",
                                fontSize = 12.sp,
                                color = DebtInkMuted
                            )
                            Text(
                                text = "+${CurrencyFormatter.format(interestPreview, currency)}",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (direction == "RECEIVABLE") DebtEmerald else DebtAmber
                            )
                        }
                        HorizontalDivider(color = Color(0xFFDBEAFE), modifier = Modifier.padding(vertical = 2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (direction == "RECEIVABLE") "Total a cobrar" else "Total a pagar",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DebtInkTitle
                            )
                            Text(
                                text = CurrencyFormatter.format(totalPreview, currency),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DebtCobalt
                            )
                        }
                        dueDatePreview?.let { d ->
                            Text(
                                text = "Fecha de pago calculada: ${DateTimeUtils.formatLocalDate(d.toString())}",
                                fontSize = 11.sp,
                                color = DebtInkMuted
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Fecha límite estimada",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = DebtInkTitle
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Sin fecha" to null, "En 7 días" to 7L, "En 15 días" to 15L, "En 30 días" to 30L)) { (lbl, days) ->
                    val active = selectedNoInterestDays == days
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedNoInterestDays = days },
                        shape = RoundedCornerShape(50),
                        color = if (active) DebtMidnightNavy else DebtSoftBg,
                        border = BorderStroke(1.dp, if (active) DebtMidnightNavy else DebtBorder)
                    ) {
                        Text(
                            text = lbl,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color.White else DebtInkTitle,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Desembolso opcional en cuenta real
        if (accounts.isNotEmpty()) {
            Text(
                text = if (direction == "RECEIVABLE") {
                    "¿Descontar el capital de una cuenta hoy? (opcional)"
                } else {
                    "¿Sumar el dinero prestado a una cuenta hoy? (opcional)"
                },
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = DebtInkTitle
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    val active = disbursementAccountId == null
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { disbursementAccountId = null },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) DebtMidnightNavy else DebtSoftBg,
                        border = BorderStroke(1.dp, if (active) DebtMidnightNavy else DebtBorder)
                    ) {
                        Text(
                            text = "Solo control",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color.White else DebtInkTitle,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                items(accounts, key = { it.id }) { acc ->
                    val active = disbursementAccountId == acc.id
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { disbursementAccountId = acc.id },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) DebtMidnightNavy else DebtSoftBg,
                        border = BorderStroke(1.dp, if (active) DebtMidnightNavy else DebtBorder)
                    ) {
                        Text(
                            text = "${acc.name} (${acc.currency})",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color.White else DebtInkTitle,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Celular WhatsApp (opcional)") },
            placeholder = { Text("Ej. 987654321") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DebtCobalt, unfocusedBorderColor = DebtBorder)
        )

        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = !isSubmitting) {
                    onSave(
                        direction,
                        counterparty,
                        phone.ifBlank { null },
                        concept,
                        currency,
                        amount,
                        ratePct,
                        interestPeriod,
                        termCount,
                        if (interestPeriod == "FIXED") termDays else null,
                        dueDatePreview?.toString(),
                        disbursementAccountId,
                        null
                    )
                },
            shape = RoundedCornerShape(16.dp),
            color = DebtMidnightNavy
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (isSubmitting) "Guardando..." else "Guardar préstamo",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun RecordDebtPaymentSheet(
    debt: PersonalDebtItem,
    accounts: List<Account>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (amount: String, accountId: Long?, renewAfterPayment: Boolean, nextRatePct: String?, notes: String?) -> Unit
) {
    val hasInterest = debt.interestRatePct > BigDecimal.ZERO || debt.pendingInterestAmount > BigDecimal.ZERO
    val suggestedInterestOnly = if (debt.pendingInterestAmount > BigDecimal.ZERO) {
        debt.pendingInterestAmount
    } else {
        debt.nextPeriodInterestPreview
    }

    var amount by remember { mutableStateOf(debt.remainingAmount.setScale(2, RoundingMode.HALF_UP).toPlainString()) }
    var selectedAccountId by remember { mutableStateOf<Long?>(accounts.firstOrNull()?.id) }
    var renewAfterPayment by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    val parsedAmount = amount.replace(",", ".").toBigDecimalOrNull() ?: BigDecimal.ZERO
    val applied = parsedAmount.min(debt.remainingAmount).max(BigDecimal.ZERO)
    val paidInterest = applied.min(debt.pendingInterestAmount)
    val paidPrincipal = applied.subtract(paidInterest).max(BigDecimal.ZERO)
    val nextRemainingPrincipal = debt.remainingPrincipal.subtract(paidPrincipal).max(BigDecimal.ZERO)
    val nextGeneratedInterest = if (renewAfterPayment && nextRemainingPrincipal > BigDecimal.ZERO && debt.interestRatePct > BigDecimal.ZERO) {
        nextRemainingPrincipal.multiply(debt.interestRatePct).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
    } else {
        BigDecimal.ZERO
    }
    val nextRemainingTotal = debt.remainingAmount.subtract(applied).max(BigDecimal.ZERO).add(nextGeneratedInterest)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (debt.direction == "RECEIVABLE") "Registrar cobro" else "Registrar pago",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = DebtInkTitle
                )
                Text(
                    text = "${debt.counterpartyName} · Pendiente ${CurrencyFormatter.format(debt.remainingAmount, debt.currency)}",
                    fontSize = 12.sp,
                    color = DebtInkMuted
                )
            }
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Cerrar",
                tint = DebtInkMuted,
                modifier = Modifier
                    .size(22.dp)
                    .clickable(enabled = !isSubmitting, onClick = onDismiss)
            )
        }

        // Modos 1-toque: Liquidar total vs Solo intereses + renovar
        if (hasInterest && suggestedInterestOnly > BigDecimal.ZERO && suggestedInterestOnly < debt.remainingAmount) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isFullSelected = !renewAfterPayment && parsedAmount.compareTo(debt.remainingAmount) == 0
                val isInterestOnlySelected = renewAfterPayment && parsedAmount.compareTo(suggestedInterestOnly) == 0

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            amount = debt.remainingAmount.setScale(2, RoundingMode.HALF_UP).toPlainString()
                            renewAfterPayment = false
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isFullSelected) DebtMidnightNavy else DebtSoftBg,
                    border = BorderStroke(1.dp, if (isFullSelected) DebtMidnightNavy else DebtBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Liquidar todo",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isFullSelected) Color.White else DebtInkTitle
                        )
                        Text(
                            text = CurrencyFormatter.format(debt.remainingAmount, debt.currency),
                            fontSize = 11.sp,
                            color = if (isFullSelected) Color(0xFFBAE6FD) else DebtInkMuted
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            amount = suggestedInterestOnly.setScale(2, RoundingMode.HALF_UP).toPlainString()
                            renewAfterPayment = true
                            if (notes.isBlank()) notes = "Solo intereses del periodo"
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isInterestOnlySelected) DebtViolet else Color(0xFFF5F3FF),
                    border = BorderStroke(1.dp, if (isInterestOnlySelected) DebtViolet else Color(0xFFDDD6FE))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Solo intereses",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isInterestOnlySelected) Color.White else DebtViolet
                        )
                        Text(
                            text = "${CurrencyFormatter.format(suggestedInterestOnly, debt.currency)} + renovar",
                            fontSize = 10.5.sp,
                            color = if (isInterestOnlySelected) Color(0xFFEDE9FE) else DebtViolet.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = amount,
            onValueChange = { raw ->
                val cleaned = raw.replace(",", ".")
                if (cleaned.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))) amount = cleaned
            },
            label = { Text("Monto a registrar (${debt.currency})") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DebtCobalt, unfocusedBorderColor = DebtBorder)
        )

        // Toggle renovar automáticamente tras el pago si queda capital pendiente
        if (hasInterest && nextRemainingPrincipal > BigDecimal.ZERO) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (renewAfterPayment) Color(0xFFF5F3FF) else DebtSoftBg,
                border = BorderStroke(1.dp, if (renewAfterPayment) Color(0xFFDDD6FE) else DebtBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Generar intereses del siguiente periodo",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DebtInkTitle
                        )
                        Text(
                            text = "El capital vigente (${CurrencyFormatter.format(nextRemainingPrincipal, debt.currency)}) seguirá activo al ${debt.interestRatePct.stripTrailingZeros().toPlainString()}% (+${CurrencyFormatter.format(nextGeneratedInterest, debt.currency)}).",
                            fontSize = 11.sp,
                            color = DebtInkMuted,
                            lineHeight = 14.5.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = renewAfterPayment,
                        onCheckedChange = { renewAfterPayment = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = DebtViolet)
                    )
                }
            }
        }

        // Vista previa del estado resultante
        if (parsedAmount > BigDecimal.ZERO) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFECFDF5),
                border = BorderStroke(1.dp, Color(0xFFA7F3D0))
            ) {
                val summaryMsg = when {
                    nextRemainingTotal <= BigDecimal.ZERO ->
                        "Este movimiento saldará la deuda por completo."
                    renewAfterPayment ->
                        "Capital sigue en ${CurrencyFormatter.format(nextRemainingPrincipal, debt.currency)} + nuevo interés ${CurrencyFormatter.format(nextGeneratedInterest, debt.currency)} = Próximo pendiente: ${CurrencyFormatter.format(nextRemainingTotal, debt.currency)}."
                    else ->
                        "Saldo pendiente tras el abono: ${CurrencyFormatter.format(nextRemainingTotal, debt.currency)} (capital vivo: ${CurrencyFormatter.format(nextRemainingPrincipal, debt.currency)})."
                }
                Text(
                    text = summaryMsg,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF065F46),
                    lineHeight = 15.5.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }

        Text(
            text = "Afectar cuenta real (opcional)",
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = DebtInkTitle
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                val active = selectedAccountId == null
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedAccountId = null },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) DebtMidnightNavy else DebtSoftBg,
                    border = BorderStroke(1.dp, if (active) DebtMidnightNavy else DebtBorder)
                ) {
                    Text(
                        text = "Solo control",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else DebtInkTitle,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
            items(accounts, key = { it.id }) { acc ->
                val active = selectedAccountId == acc.id
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedAccountId = acc.id },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) DebtMidnightNavy else DebtSoftBg,
                    border = BorderStroke(1.dp, if (active) DebtMidnightNavy else DebtBorder)
                ) {
                    Text(
                        text = "${acc.name} (${acc.currency})",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else DebtInkTitle,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Nota (opcional)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DebtCobalt, unfocusedBorderColor = DebtBorder)
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = !isSubmitting) {
                    onConfirm(amount, selectedAccountId, renewAfterPayment, null, notes.ifBlank { null })
                },
            shape = RoundedCornerShape(16.dp),
            color = if (renewAfterPayment) DebtViolet else DebtMidnightNavy
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = when {
                        isSubmitting -> "Registrando..."
                        renewAfterPayment -> "Registrar interés y renovar periodo"
                        else -> "Confirmar abono"
                    },
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun ExtendPersonalDebtSheet(
    debt: PersonalDebtItem,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (extraPeriods: String, extraDays: String?, ratePct: String?, applyOnRemaining: Boolean, notes: String?) -> Unit
) {
    var extraPeriods by remember { mutableStateOf("1") }
    var extraDays by remember { mutableStateOf((debt.termDays ?: 15).toString()) }
    var ratePct by remember { mutableStateOf(debt.interestRatePct.stripTrailingZeros().toPlainString()) }
    var applyOnRemaining by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    val base = if (applyOnRemaining) debt.remainingAmount else debt.remainingPrincipal
    val rate = ratePct.replace(",", ".").toBigDecimalOrNull() ?: BigDecimal.ZERO
    val periods = (extraPeriods.toIntOrNull() ?: 1).coerceAtLeast(1)
    val multiplier = if (debt.interestPeriod == "FIXED" || debt.interestPeriod == "NONE") BigDecimal.ONE else BigDecimal.valueOf(periods.toLong())
    val extraInterest = base.multiply(rate).multiply(multiplier).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
    val newRemaining = debt.remainingAmount.add(extraInterest)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Renovar plazo e interés",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = DebtInkTitle
                )
                Text(
                    text = "${debt.counterpartyName} · Capital vivo ${CurrencyFormatter.format(debt.remainingPrincipal, debt.currency)}",
                    fontSize = 12.sp,
                    color = DebtInkMuted
                )
            }
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Cerrar",
                tint = DebtInkMuted,
                modifier = Modifier
                    .size(22.dp)
                    .clickable(enabled = !isSubmitting, onClick = onDismiss)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = ratePct,
                onValueChange = { raw ->
                    val cleaned = raw.replace(",", ".")
                    if (cleaned.matches(Regex("^\\d{0,3}(\\.\\d{0,2})?$"))) ratePct = cleaned
                },
                label = { Text("Tasa %") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DebtViolet, unfocusedBorderColor = DebtBorder)
            )
            if (debt.interestPeriod == "FIXED" || debt.interestPeriod == "NONE") {
                OutlinedTextField(
                    value = extraDays,
                    onValueChange = { if (it.matches(Regex("^\\d{0,4}$"))) extraDays = it },
                    label = { Text("Días extra") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DebtViolet, unfocusedBorderColor = DebtBorder)
                )
            } else {
                val unitLabel = when (debt.interestPeriod) {
                    "WEEKLY" -> "Semanas +"
                    "BIWEEKLY" -> "Quincenas +"
                    "MONTHLY" -> "Meses +"
                    else -> "Días +"
                }
                OutlinedTextField(
                    value = extraPeriods,
                    onValueChange = { if (it.matches(Regex("^\\d{0,3}$"))) extraPeriods = it },
                    label = { Text(unitLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DebtViolet, unfocusedBorderColor = DebtBorder)
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = DebtSoftBg,
            border = BorderStroke(1.dp, DebtBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Aplicar tasa sobre saldo pendiente total",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = DebtInkTitle
                    )
                    Text(
                        text = if (applyOnRemaining) {
                            "Compuesto sobre ${CurrencyFormatter.format(debt.remainingAmount, debt.currency)}"
                        } else {
                            "Simple sobre capital vivo (${CurrencyFormatter.format(debt.remainingPrincipal, debt.currency)})"
                        },
                        fontSize = 11.sp,
                        color = DebtInkMuted
                    )
                }
                Switch(
                    checked = applyOnRemaining,
                    onCheckedChange = { applyOnRemaining = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = DebtViolet)
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFF5F3FF),
            border = BorderStroke(1.dp, Color(0xFFDDD6FE))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Interés adicional: +${CurrencyFormatter.format(extraInterest, debt.currency)}",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = DebtViolet
                )
                Text(
                    text = "Nuevo saldo pendiente: ${CurrencyFormatter.format(newRemaining, debt.currency)}",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = DebtInkTitle
                )
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Nota de renovación (opcional)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DebtViolet, unfocusedBorderColor = DebtBorder)
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = !isSubmitting) {
                    onConfirm(
                        extraPeriods,
                        if (debt.interestPeriod == "FIXED" || debt.interestPeriod == "NONE") extraDays else null,
                        ratePct,
                        applyOnRemaining,
                        notes.ifBlank { null }
                    )
                },
            shape = RoundedCornerShape(16.dp),
            color = DebtViolet
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (isSubmitting) "Renovando..." else "Confirmar renovación",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

private fun shareWhatsAppReminder(context: Context, debt: PersonalDebtItem) {
    val amountTxt = CurrencyFormatter.format(debt.remainingAmount, debt.currency)
    val duePart = debt.dueDate?.let { " con fecha de pago ${DateTimeUtils.formatLocalDate(it)}" }.orEmpty()
    val interestPart = if (debt.pendingInterestAmount > BigDecimal.ZERO && debt.pendingInterestAmount < debt.remainingAmount) {
        " (o solo intereses: ${CurrencyFormatter.format(debt.pendingInterestAmount, debt.currency)})"
    } else {
        ""
    }
    val msg = "Hola ${debt.counterpartyName}, te recuerdo el pago de $amountTxt$interestPart por \"${debt.concept}\"$duePart. ¡Gracias!"
    val encoded = URLEncoder.encode(msg, "UTF-8")
    val digits = debt.counterpartyPhone?.filter { it.isDigit() }.orEmpty()
    val url = if (digits.length >= 9) {
        val normalized = if (digits.length == 9 && digits.startsWith("9")) "51$digits" else digits
        "https://wa.me/$normalized?text=$encoded"
    } else {
        "https://wa.me/?text=$encoded"
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, msg)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Enviar recordatorio"))
    }
}
