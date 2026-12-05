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
        dueDate: String?,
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
            _effects.tryEmit(PersonalDebtEffect.ShowMessage("Ingresa un monto válido mayor a cero"))
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (
                val res = debtRepository.createDebt(
                    direction, counterpartyName, counterpartyPhone, concept, currency, parsed, dueDate, notes
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(PersonalDebtEffect.ShowMessage("Registro guardado"))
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
        notes: String?,
        onDone: () -> Unit
    ) {
        val parsed = ValidationUtils.parsePositiveAmount(rawAmount)
        if (parsed == null) {
            _effects.tryEmit(PersonalDebtEffect.ShowMessage("Ingresa un abono válido"))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val res = debtRepository.recordPayment(debtId, parsed, accountId, notes)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(PersonalDebtEffect.ShowMessage("Abono registrado"))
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
                isSubmitting = state.isSubmitting,
                onDismiss = { if (!state.isSubmitting) showCreateSheet = false },
                onSave = { dir, name, phone, concept, curr, amt, due, notes ->
                    viewModel.createDebt(dir, name, phone, concept, curr, amt, due, notes) {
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
                onConfirm = { amt, accId, notes ->
                    viewModel.recordPayment(target.id, amt, accId, notes) {
                        paymentTarget = null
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
                FinanzaLoadingState("Cargando deudas personales...")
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
                                            "PAYABLE" -> "No tienes deudas pendientes por pagar"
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
                                        text = "Registra préstamos informales o gastos divididos y controla abonos parciales.",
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
                                            text = "+ Nuevo registro",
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
                    text = "Deudas personales",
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
    onWhatsAppRemind: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isReceivable = debt.direction == "RECEIVABLE"
    val isSettled = debt.status == "SETTLED"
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
                    Text(
                        text = debt.counterpartyName,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = DebtInkTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = debt.concept + (debt.dueDate?.let { " · Vence ${DateTimeUtils.formatLocalDate(it)}" } ?: ""),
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
                            if (isSettled) debt.originalAmount else debt.remainingAmount,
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
                    text = "Abonado: ${CurrencyFormatter.format(debt.paidAmount, debt.currency)} de ${CurrencyFormatter.format(debt.originalAmount, debt.currency)} (${debt.progressPercentage.setScale(0, RoundingMode.HALF_UP)}%)",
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isSettled) {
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
                                    text = if (isReceivable) "Cobrar / Abono" else "Pagar / Abono",
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        if (isReceivable) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onWhatsAppRemind),
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFE6F9F0),
                                border = BorderStroke(1.dp, Color(0xFFB7F0D4))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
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
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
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
private fun CreatePersonalDebtSheet(
    initialDirection: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String?, String, String, String, String?, String?) -> Unit
) {
    var direction by remember { mutableStateOf(initialDirection) }
    var counterparty by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var concept by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("PEN") }
    var selectedDaysOffset by remember { mutableStateOf<Long?>(null) }

    val today = remember { LocalDate.now() }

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
            Text(
                text = "Nueva deuda personal",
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
            listOf("RECEIVABLE" to "Me deben", "PAYABLE" to "Yo debo").forEach { (dir, label) ->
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
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else DebtInkTitle,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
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
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DebtCobalt,
                unfocusedBorderColor = DebtBorder
            )
        )

        OutlinedTextField(
            value = concept,
            onValueChange = { concept = it },
            label = { Text("Concepto") },
            placeholder = { Text("Ej. Almuerzo grupal, Préstamo") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DebtCobalt,
                unfocusedBorderColor = DebtBorder
            )
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = amount,
                onValueChange = { raw ->
                    val cleaned = raw.replace(",", ".")
                    if (cleaned.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))) amount = cleaned
                },
                label = { Text("Monto ($currency)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DebtCobalt,
                    unfocusedBorderColor = DebtBorder
                )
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

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Celular WhatsApp (opcional)") },
            placeholder = { Text("Ej. 987654321") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DebtCobalt,
                unfocusedBorderColor = DebtBorder
            )
        )

        Text(
            text = "Fecha límite estimada",
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = DebtInkTitle
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Sin fecha" to null, "En 7 días" to 7L, "En 15 días" to 15L, "En 30 días" to 30L)) { (lbl, days) ->
                val active = selectedDaysOffset == days
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { selectedDaysOffset = days },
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

        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = !isSubmitting) {
                    val due = selectedDaysOffset?.let { today.plusDays(it).toString() }
                    onSave(direction, counterparty, phone.ifBlank { null }, concept, currency, amount, due, null)
                },
            shape = RoundedCornerShape(16.dp),
            color = DebtMidnightNavy
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (isSubmitting) "Guardando..." else "Guardar deuda personal",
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
    onConfirm: (String, Long?, String?) -> Unit
) {
    var amount by remember { mutableStateOf(debt.remainingAmount.setScale(2, RoundingMode.HALF_UP).toPlainString()) }
    var selectedAccountId by remember { mutableStateOf<Long?>(accounts.firstOrNull()?.id) }
    var notes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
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

        OutlinedTextField(
            value = amount,
            onValueChange = { raw ->
                val cleaned = raw.replace(",", ".")
                if (cleaned.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))) amount = cleaned
            },
            label = { Text("Monto del abono (${debt.currency})") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DebtCobalt,
                unfocusedBorderColor = DebtBorder
            )
        )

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
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DebtCobalt,
                unfocusedBorderColor = DebtBorder
            )
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = !isSubmitting) {
                    onConfirm(amount, selectedAccountId, notes.ifBlank { null })
                },
            shape = RoundedCornerShape(16.dp),
            color = DebtMidnightNavy
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (isSubmitting) "Registrando..." else "Confirmar abono",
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
    val msg = "Hola ${debt.counterpartyName}, te recuerdo con cariño el pendiente de $amountTxt por \"${debt.concept}\". ¡Gracias!"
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
