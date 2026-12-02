package com.finanza.presentation.credits

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.common.UiState
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.CreditCardItem
import com.finanza.domain.model.CreditsOverview
import com.finanza.domain.model.LoanItem
import com.finanza.presentation.dashboard.parseSafeColor
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

internal val CrMidnightDeep = Color(0xFF02113B)
internal val CrMidnightNavy = Color(0xFF03236B)
internal val CrCobalt = Color(0xFF0047BA)
internal val CrAzure = Color(0xFF1F74E6)
internal val CrSkyGlow = Color(0xFF4CA2FF)
internal val CrInkTitle = Color(0xFF061B4E)
internal val CrInkMuted = Color(0xFF5E7196)
internal val CrInkSubtle = Color(0xFF8FA0BE)
internal val CrCardBorder = Color(0xFFE2ECFA)
internal val CrSoftSurface = Color(0xFFF5F9FF)
internal val CrSoftBorder = Color(0xFFE5EEFB)
internal val CrIceBg = Color(0xFFEEF4FF)
internal val CrIceBorder = Color(0xFFCFE0FF)
internal val CrEmerald = Color(0xFF059669)
internal val CrEmeraldBg = Color(0xFFE6F9F0)
internal val CrEmeraldBorder = Color(0xFFBBEFD7)
internal val CrAmber = Color(0xFFD97706)
internal val CrAmberBg = Color(0xFFFFF7ED)
internal val CrAmberBorder = Color(0xFFFED7AA)
internal val CrRose = Color(0xFFE11D48)
internal val CrRoseBg = Color(0xFFFFF0F3)
internal val CrRoseBorder = Color(0xFFFECDD3)

/**
 * Módulo de Préstamos y Tarjetas de Crédito para Akafyn:
 * - Pestaña Préstamos (Interbank, Mibanco, Caja Piura, BCP, BBVA, etc.)
 * - Pestaña Tarjetas de crédito (CMR Falabella, Ripley, Oh!, BCP, Interbank, etc.)
 * - Compras en cuotas sin afectar presupuesto hasta pagar + Simulador de compra con impacto presupuestario.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditsScreen(
    onBack: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    initialTab: Int = 0,
    viewModel: CreditsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var showCreateLoan by remember { mutableStateOf(false) }
    var editingLoan by remember { mutableStateOf<LoanItem?>(null) }
    var showCreateCard by remember { mutableStateOf(false) }
    var payingLoan by remember { mutableStateOf<LoanItem?>(null) }
    var detailLoan by remember { mutableStateOf<LoanItem?>(null) }
    var scheduleLoan by remember { mutableStateOf<LoanItem?>(null) }
    var purchasePrefill by remember { mutableStateOf<CardPurchasePrefill?>(null) }
    var payingCard by remember { mutableStateOf<CreditCardItem?>(null) }
    var historyCard by remember { mutableStateOf<CreditCardItem?>(null) }

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            if (eff is CreditsEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    // ---- Modales ----

    if (showCreateLoan || editingLoan != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                if (!state.isSubmitting) {
                    showCreateLoan = false
                    editingLoan = null
                }
            },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            CreateLoanSheetContent(
                initialLoan = editingLoan,
                isSubmitting = state.isSubmitting,
                onDismiss = {
                    if (!state.isSubmitting) {
                        showCreateLoan = false
                        editingLoan = null
                    }
                },
                onSave = { form ->
                    viewModel.saveLoan(form) {
                        showCreateLoan = false
                        editingLoan = null
                    }
                }
            )
        }
    }

    if (showCreateCard) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!state.isSubmitting) showCreateCard = false },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            CreateCreditCardSheetContent(
                isSubmitting = state.isSubmitting,
                onDismiss = { if (!state.isSubmitting) showCreateCard = false },
                onCreate = { issuer, name, last4, currency, limit, initialUsed, closeDay, dueDay, tea, hex ->
                    viewModel.createCreditCard(
                        issuerName = issuer,
                        name = name,
                        lastFourDigits = last4,
                        currency = currency,
                        rawCreditLimit = limit,
                        rawInitialUsed = initialUsed,
                        rawClosingDay = closeDay,
                        rawPaymentDueDay = dueDay,
                        rawTea = tea,
                        colorHex = hex
                    ) { showCreateCard = false }
                }
            )
        }
    }

    payingLoan?.let { loan ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!state.isSubmitting) payingLoan = null },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            PayLoanSheetContent(
                loan = loan,
                accounts = state.accounts,
                paymentMethods = state.paymentMethods,
                isSubmitting = state.isSubmitting,
                onDismiss = { if (!state.isSubmitting) payingLoan = null },
                onConfirm = { accId, amount, payType, pmId, notes ->
                    viewModel.payLoan(loan, accId, amount, payType, pmId, notes) { payingLoan = null }
                }
            )
        }
    }

    detailLoan?.let { loan ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { detailLoan = null },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            LoanDetailSheetContent(
                loan = loan,
                onDismiss = { detailLoan = null },
                onEditClick = {
                    detailLoan = null
                    editingLoan = loan
                },
                onScheduleClick = {
                    detailLoan = null
                    scheduleLoan = loan
                },
                onPayClick = {
                    detailLoan = null
                    payingLoan = loan
                },
                onDelete = {
                    viewModel.deleteLoan(loan.id) { detailLoan = null }
                }
            )
        }
    }

    scheduleLoan?.let { loan ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { scheduleLoan = null },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            LoanScheduleSheetContent(
                loan = loan,
                onDismiss = { scheduleLoan = null },
                onPayNextClick = {
                    scheduleLoan = null
                    payingLoan = loan
                }
            )
        }
    }

    // Modal Simulador de compra con tarjeta
    state.simulatingCard?.let { card ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::closeSimulator,
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            SimulateCardPurchaseSheetContent(
                card = card,
                categories = state.expenseCategories,
                isSimulating = state.isSimulating,
                simulation = state.simulationResult,
                errorMessage = state.simulationError,
                onSimulate = { rawAmount, installments, rawTea, categoryId ->
                    viewModel.runPurchaseSimulation(card.id, rawAmount, installments, rawTea, categoryId)
                },
                onProceedToRegister = { prefill ->
                    viewModel.closeSimulator()
                    purchasePrefill = prefill
                },
                onDismiss = viewModel::closeSimulator
            )
        }
    }

    // Modal Registrar compra con tarjeta
    purchasePrefill?.let { prefill ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!state.isSubmitting) purchasePrefill = null },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            RegisterCardPurchaseSheetContent(
                prefill = prefill,
                categories = state.expenseCategories,
                isSubmitting = state.isSubmitting,
                onDismiss = { if (!state.isSubmitting) purchasePrefill = null },
                onSubmit = { categoryId, merchant, desc, amount, installments, tea, notes ->
                    viewModel.registerCardPurchase(
                        cardId = prefill.card.id,
                        categoryId = categoryId,
                        merchant = merchant,
                        description = desc,
                        rawAmount = amount,
                        installments = installments,
                        rawTea = tea,
                        notes = notes
                    ) { purchasePrefill = null }
                }
            )
        }
    }

    // Modal Pagar tarjeta de crédito
    payingCard?.let { card ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!state.isSubmitting) payingCard = null },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            PayCreditCardSheetContent(
                card = card,
                accounts = state.accounts,
                paymentMethods = state.paymentMethods,
                isSubmitting = state.isSubmitting,
                onDismiss = { if (!state.isSubmitting) payingCard = null },
                onConfirm = { accId, amount, pmId, notes ->
                    viewModel.payCreditCard(card, accId, amount, pmId, notes) { payingCard = null }
                }
            )
        }
    }

    // Modal Historial / detalle tarjeta
    historyCard?.let { card ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { historyCard = null },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            CardHistorySheetContent(
                card = card,
                onDismiss = { historyCard = null },
                onDelete = {
                    viewModel.deleteCreditCard(card.id) { historyCard = null }
                }
            )
        }
    }

    val overview = (state.contentState as? UiState.Success)?.data

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        CreditsMidnightHero(
            overview = overview,
            selectedTab = selectedTab,
            onSelectTab = { idx ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedTab = idx
            },
            onBack = onBack,
            onAddClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (selectedTab == 0) showCreateLoan = true else showCreateCard = true
            }
        )

        when (val content = state.contentState) {
            is UiState.Loading -> FinanzaLoadingState("Cargando tus préstamos y tarjetas...")
            is UiState.Error -> FinanzaErrorState(content.message, onRetry = { viewModel.loadAll() })
            is UiState.Empty -> Unit
            is UiState.Success -> {
                val data = content.data
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (selectedTab == 0) {
                        if (data.loans.isEmpty()) {
                            item(key = "loans_empty") {
                                CreditsEmptyBentoCard(
                                    eyebrow = "PRÉSTAMOS BANCARIOS Y PERSONALES",
                                    title = "Controla tus préstamos",
                                    subtitle = "Registra tus préstamos de Interbank, Mibanco, Caja Piura, BCP o BBVA para ver cuotas pagadas, saldo pendiente y fechas de pago.",
                                    ctaLabel = "Registrar mi primer préstamo",
                                    onCtaClick = { showCreateLoan = true }
                                )
                            }
                        } else {
                            items(data.loans, key = { "loan_${it.id}" }) { loan ->
                                LoanExecutiveBentoCard(
                                    loan = loan,
                                    onPayClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        payingLoan = loan
                                    },
                                    onDetailClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        detailLoan = loan
                                    }
                                )
                            }
                        }
                    } else {
                        if (data.creditCards.isEmpty()) {
                            item(key = "cards_empty") {
                                CreditsEmptyBentoCard(
                                    eyebrow = "TARJETAS DE CRÉDITO Y SIMULADOR",
                                    title = "Agrega tus tarjetas de crédito",
                                    subtitle = "Controla tu CMR Falabella, Ripley, Oh!, BCP o Interbank: registra compras en cuotas y simula antes de comprar sin afectar tu presupuesto.",
                                    ctaLabel = "Agregar mi primera tarjeta",
                                    onCtaClick = { showCreateCard = true }
                                )
                            }
                        } else {
                            items(data.creditCards, key = { "card_${it.id}" }) { card ->
                                CreditCardExecutiveBentoCard(
                                    card = card,
                                    onSimulateClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.openSimulator(card)
                                    },
                                    onAddPurchaseClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        purchasePrefill = CardPurchasePrefill(card = card)
                                    },
                                    onPayCardClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        payingCard = card
                                    },
                                    onHistoryClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        historyCard = card
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditsMidnightHero(
    overview: CreditsOverview?,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onBack: () -> Unit,
    onAddClick: () -> Unit
) {
    val heroShape = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp)
    val baseCurrency = overview?.baseCurrency ?: "PEN"
    val totalDebt = overview?.totalDebtInBaseCurrency ?: BigDecimal.ZERO
    val monthlyCommitment = overview?.monthlyCommitment ?: BigDecimal.ZERO
    val formattedDebt = CurrencyFormatter.format(totalDebt, baseCurrency)
    val debtAnnotated = remember(formattedDebt) { buildTwoToneCreditAmount(formattedDebt, Color.White, 0.56f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = heroShape,
                ambientColor = CrMidnightDeep.copy(alpha = 0.25f),
                spotColor = CrCobalt.copy(alpha = 0.28f)
            )
            .clip(heroShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(CrMidnightDeep, CrMidnightNavy, CrCobalt, CrAzure),
                    start = Offset(0f, 0f),
                    end = Offset(1100f, 700f)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CrSkyGlow.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(size.width * 0.90f, size.height * 0.14f),
                    radius = size.width * 0.62f
                ),
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.90f, size.height * 0.14f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.width * 0.30f,
                center = Offset(size.width * 0.92f, size.height * 0.12f),
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.width * 0.46f,
                center = Offset(size.width * 0.92f, size.height * 0.12f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DEUDAS Y LÍNEAS",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp,
                        color = Color(0xFFBAE6FD)
                    )
                    Text(
                        text = "Créditos y préstamos",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        color = Color.White
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                        .clickable(onClick = onAddClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = if (selectedTab == 0) "Nuevo préstamo" else "Nueva tarjeta",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Resumen consolidado glass
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = 0.11f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Deuda total pendiente",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = debtAnnotated,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "Cuota mensual",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFBAE6FD)
                            )
                            Text(
                                text = CurrencyFormatter.format(monthlyCommitment, baseCurrency),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Selector segmentado translúcido: Préstamos | Tarjetas
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val loansCount = overview?.loans?.size ?: 0
                    val cardsCount = overview?.creditCards?.size ?: 0
                    val tabs = listOf(
                        0 to "Préstamos ($loansCount)",
                        1 to "Tarjetas ($cardsCount)"
                    )
                    tabs.forEach { (idx, label) ->
                        val active = selectedTab == idx
                        val bg by animateColorAsState(
                            targetValue = if (active) Color.White else Color.Transparent,
                            animationSpec = tween(180),
                            label = "creditsTabBg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (active) CrMidnightDeep else Color.White.copy(alpha = 0.88f),
                            animationSpec = tween(180),
                            label = "creditsTabFg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bg)
                                .clickable { onSelectTab(idx) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = fg
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoanExecutiveBentoCard(
    loan: LoanItem,
    onPayClick: () -> Unit,
    onDetailClick: () -> Unit
) {
    val isPaidOff = loan.status == "PAID_OFF" || loan.remainingBalance <= BigDecimal.ZERO
    val accent = parseSafeColor(loan.colorHex, CrCobalt)
    val progress = (loan.progressPercentage.toFloat() / 100f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(600),
        label = "loanProgress"
    )

    val (dueLabel, dueBg, dueBorder, dueFg) = remember(loan.nextPaymentDate, isPaidOff) {
        if (isPaidOff) {
            Quadruple("Liquidado", CrEmeraldBg, CrEmeraldBorder, CrEmerald)
        } else {
            resolveDueBadge(loan.nextPaymentDate)
        }
    }

    CrBentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        Brush.linearGradient(listOf(accent.copy(alpha = 0.92f), CrMidnightNavy))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalance,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildString {
                        append(loan.lenderName.uppercase(Locale.forLanguageTag("es-PE")))
                        if (!loan.productType.isNullOrBlank()) {
                            append(" · ")
                            append(loan.productType.uppercase(Locale.forLanguageTag("es-PE")))
                        }
                    },
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = loan.name,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CrInkTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!loan.contractNumber.isNullOrBlank()) {
                    Text(
                        text = "N.º ${loan.contractNumber}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = CrInkMuted
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = dueBg,
                border = BorderStroke(1.dp, dueBorder)
            ) {
                Text(
                    text = dueLabel,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = dueFg,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // KPIs del préstamo
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = CrSoftSurface,
            border = BorderStroke(1.dp, CrSoftBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Saldo pendiente", fontSize = 11.sp, color = CrInkMuted)
                    Text(
                        text = CurrencyFormatter.format(loan.remainingBalance, loan.currency),
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isPaidOff) CrEmerald else CrInkTitle,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Cuota mensual", fontSize = 11.sp, color = CrInkMuted)
                    Text(
                        text = CurrencyFormatter.format(loan.monthlyInstallment, loan.currency),
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrCobalt,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }

        // Chips rápidos de tasas (TEA · TEM · TCEA) si existen
        val hasRates = loan.tea != null || loan.tem != null || loan.tcea != null
        if (hasRates) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                loan.tea?.let { rate ->
                    RateTinyChip("TEA ${rate.setScale(2, RoundingMode.HALF_UP)}%")
                }
                loan.tem?.let { rate ->
                    RateTinyChip("TEM ${rate.setScale(2, RoundingMode.HALF_UP)}%")
                }
                loan.tcea?.let { rate ->
                    RateTinyChip("TCEA ${rate.setScale(2, RoundingMode.HALF_UP)}%")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Progreso de cuotas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${loan.paidInstallments} de ${loan.totalInstallments} cuotas pagadas",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = CrInkMuted
            )
            Text(
                text = "${loan.progressPercentage.setScale(0, RoundingMode.HALF_UP)}%",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isPaidOff) CrEmerald else CrCobalt
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(CrIceBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress.coerceAtLeast(if (loan.paidInstallments > 0) 0.04f else 0f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            if (isPaidOff) listOf(Color(0xFF047857), CrEmerald)
                            else listOf(CrMidnightDeep, accent)
                        )
                    )
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isPaidOff) {
                Box(
                    modifier = Modifier
                        .weight(1.25f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(CrMidnightDeep, CrCobalt, CrAzure)))
                        .clickable(onClick = onPayClick),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Pagar cuota",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onDetailClick),
                shape = RoundedCornerShape(50),
                color = CrIceBg,
                border = BorderStroke(1.dp, CrIceBorder)
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = CrCobalt,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Detalle",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrCobalt
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditCardExecutiveBentoCard(
    card: CreditCardItem,
    onSimulateClick: () -> Unit,
    onAddPurchaseClick: () -> Unit,
    onPayCardClick: () -> Unit,
    onHistoryClick: () -> Unit
) {
    val accent = parseSafeColor(card.colorHex, CrEmerald)
    val utilPct = card.utilizationPercentage.toFloat().coerceIn(0f, 100f)
    val animatedUtil by animateFloatAsState(
        targetValue = utilPct / 100f,
        animationSpec = tween(600),
        label = "cardUtil"
    )
    val utilColor = when {
        utilPct >= 75f -> CrRose
        utilPct >= 50f -> CrAmber
        else -> CrEmerald
    }
    val activePurchases = remember(card.purchases) {
        card.purchases.filter { it.status == "ACTIVE" }
    }
    val hasDebt = card.usedAmount > BigDecimal.ZERO

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = CrMidnightDeep.copy(alpha = 0.08f),
                spotColor = CrCobalt.copy(alpha = 0.10f)
            ),
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CrCardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cabecera visual tipo tarjeta bancaria
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(CrMidnightDeep, accent.copy(alpha = 0.90f)),
                            start = Offset(0f, 0f),
                            end = Offset(950f, 450f)
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreditCard,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(11.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = card.issuerName.uppercase(Locale.forLanguageTag("es-PE")),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.0.sp,
                                color = Color.White.copy(alpha = 0.80f)
                            )
                            Text(
                                text = card.name + (card.lastFourDigits?.let { " · •••• $it" } ?: ""),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable(onClick = onHistoryClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Historial de tarjeta",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Deuda usada", fontSize = 11.sp, color = Color.White.copy(alpha = 0.78f))
                            Text(
                                text = CurrencyFormatter.format(card.usedAmount, card.currency),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Línea disponible", fontSize = 11.sp, color = Color.White.copy(alpha = 0.78f))
                            Text(
                                text = CurrencyFormatter.format(card.availableCredit, card.currency),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFBAE6FD),
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "Cierre: día ${card.closingDay}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "Pago: día ${card.paymentDueDay}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        if (card.estimatedMonthlyDue > BigDecimal.ZERO) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "Mes: ${CurrencyFormatter.format(card.estimatedMonthlyDue, card.currency)}",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Cuerpo Bento blanco de la tarjeta
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Uso de línea (${CurrencyFormatter.format(card.creditLimit, card.currency)})",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CrInkMuted
                    )
                    Text(
                        text = "${card.utilizationPercentage.setScale(0, RoundingMode.HALF_UP)}%",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = utilColor
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(CrIceBg)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedUtil.coerceAtLeast(if (hasDebt) 0.03f else 0f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(utilColor)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3 acciones directas: Simular | + Compra | Pagar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onSimulateClick),
                        shape = RoundedCornerShape(50),
                        color = CrAmberBg,
                        border = BorderStroke(1.dp, CrAmberBorder)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = CrAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Simular",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = CrAmber
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onAddPurchaseClick),
                        shape = RoundedCornerShape(50),
                        color = CrIceBg,
                        border = BorderStroke(1.dp, CrIceBorder)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                tint = CrCobalt,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Compra",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = CrCobalt
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (hasDebt) {
                                    Brush.horizontalGradient(listOf(CrMidnightDeep, CrCobalt, CrAzure))
                                } else {
                                    Brush.horizontalGradient(listOf(CrCardBorder, CrCardBorder))
                                }
                            )
                            .clickable(enabled = hasDebt, onClick = onPayCardClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Pagar",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasDebt) Color.White else CrInkSubtle
                        )
                    }
                }

                // Compras en cuotas activas
                if (activePurchases.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = CrSoftBorder)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "COMPRAS ACTIVAS (${activePurchases.size})",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp,
                        color = CrInkMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activePurchases.take(3).forEach { purchase ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = CrSoftSurface,
                                border = BorderStroke(1.dp, CrSoftBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 11.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${purchase.merchant} · ${purchase.description}",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CrInkTitle,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (purchase.totalInstallments == 1) {
                                                "1 cuota (directo)"
                                            } else {
                                                "Cuota ${purchase.paidInstallments}/${purchase.totalInstallments} · ${CurrencyFormatter.format(purchase.monthlyInstallment, card.currency)}/mes"
                                            },
                                            fontSize = 11.sp,
                                            color = CrInkMuted
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = CurrencyFormatter.format(purchase.remainingBalance, card.currency),
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CrInkTitle,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                        }
                        if (activePurchases.size > 3) {
                            Text(
                                text = "Ver todas las compras (${activePurchases.size}) >",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = CrCobalt,
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .clickable(onClick = onHistoryClick)
                                    .padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditsEmptyBentoCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit
) {
    CrBentoCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = eyebrow,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.0.sp,
                color = CrCobalt
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = CrInkTitle,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = CrInkMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            CrPrimaryPillButton(
                text = ctaLabel,
                loading = false,
                enabled = true,
                onClick = onCtaClick
            )
        }
    }
}

@Composable
private fun RateTinyChip(label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = CrSoftSurface,
        border = BorderStroke(1.dp, CrCardBorder)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = CrInkMuted,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
internal fun CrBentoCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = CrMidnightDeep.copy(alpha = 0.06f),
                spotColor = CrCobalt.copy(alpha = 0.08f)
            ),
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CrCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            content()
        }
    }
}

@Composable
internal fun CrPrimaryPillButton(
    text: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val active = enabled && !loading
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .shadow(
                elevation = if (active) 10.dp else 2.dp,
                shape = RoundedCornerShape(50),
                ambientColor = CrCobalt.copy(alpha = 0.28f),
                spotColor = CrCobalt.copy(alpha = 0.34f)
            )
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    colors = if (active) {
                        listOf(CrMidnightDeep, CrCobalt, CrAzure)
                    } else {
                        listOf(
                            CrMidnightDeep.copy(alpha = 0.42f),
                            CrCobalt.copy(alpha = 0.42f),
                            CrAzure.copy(alpha = 0.42f)
                        )
                    }
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
            .clickable(enabled = active, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.4.dp
            )
        } else {
            Text(
                text = text,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

private fun resolveDueBadge(isoDate: String): Quadruple<String, Color, Color, Color> {
    val today = LocalDate.now()
    val due = runCatching { LocalDate.parse(isoDate) }.getOrNull()
        ?: return Quadruple(isoDate, CrIceBg, CrIceBorder, CrCobalt)
    val days = ChronoUnit.DAYS.between(today, due)
    return when {
        days < 0 -> Quadruple("Vencido ${-days}d", CrRoseBg, CrRoseBorder, CrRose)
        days == 0L -> Quadruple("Vence hoy", CrRoseBg, CrRoseBorder, CrRose)
        days <= 3L -> Quadruple("En $days días", CrAmberBg, CrAmberBorder, CrAmber)
        else -> Quadruple(
            due.format(DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-PE"))),
            CrIceBg,
            CrIceBorder,
            CrCobalt
        )
    }
}

private fun buildTwoToneCreditAmount(
    formatted: String,
    mainColor: Color,
    decimalAlpha: Float
) = buildAnnotatedString {
    val dotIndex = formatted.lastIndexOf('.')
    if (dotIndex > 0 && dotIndex < formatted.lastIndex) {
        withStyle(SpanStyle(color = mainColor)) { append(formatted.substring(0, dotIndex)) }
        withStyle(SpanStyle(color = mainColor.copy(alpha = decimalAlpha))) { append(formatted.substring(dotIndex)) }
    } else {
        withStyle(SpanStyle(color = mainColor)) { append(formatted) }
    }
}

internal data class Quadruple<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
