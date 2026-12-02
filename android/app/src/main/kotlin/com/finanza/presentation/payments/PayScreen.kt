package com.finanza.presentation.payments

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.common.ValidationUtils
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.components.resolveWalletBankStyle
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.Account
import com.finanza.domain.model.CreditCardItem
import com.finanza.domain.model.LoanItem
import com.finanza.domain.model.PaymentMethod
import com.finanza.domain.model.RecurringItem
import com.finanza.domain.model.TransactionItem
import com.finanza.presentation.dashboard.parseSafeColor
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val PayMidnightDeep = Color(0xFF02113B)
private val PayMidnightNavy = Color(0xFF03236B)
private val PayCobalt = Color(0xFF0047BA)
private val PayAzure = Color(0xFF1F74E6)
private val PaySkyGlow = Color(0xFF4CA2FF)
private val PayInkTitle = Color(0xFF061B4E)
private val PayInkMuted = Color(0xFF5E7196)
private val PayInkSubtle = Color(0xFF8FA0BE)
private val PayCardBorder = Color(0xFFE2ECFA)
private val PaySoftSurface = Color(0xFFF5F9FF)
private val PaySoftBorder = Color(0xFFE5EEFB)
private val PayIceBg = Color(0xFFEEF4FF)
private val PayIceBorder = Color(0xFFCFE0FF)
private val PayEmerald = Color(0xFF059669)
private val PayEmeraldBg = Color(0xFFE6F9F0)
private val PayEmeraldBorder = Color(0xFFBBEFD7)
private val PayAmber = Color(0xFFD97706)
private val PayAmberBg = Color(0xFFFFF7ED)
private val PayAmberBorder = Color(0xFFFED7AA)
private val PayRose = Color(0xFFE11D48)
private val PayRoseBg = Color(0xFFFFF0F3)
private val PayRoseBorder = Color(0xFFFECDD3)

private enum class AccountPickerTarget {
    DIRECT_PAY,
    BILL_CONFIRM
}

/**
 * Apartado dedicado exclusivamente a PAGAR:
 * - Pago rápido de servicios y gastos en 3 toques (con validación de saldo, comprobante y recordatorio mensual opcional)
 * - Recibos pendientes por pagar (solo EXPENSE, con ajuste de monto real y elección de cuenta)
 * - Pagar de nuevo (últimos pagos en 1 toque)
 * - Voucher / constancia moderna tras completar el pago
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayScreen(
    onBack: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenCredits: () -> Unit = {},
    onShowMessage: suspend (String) -> Unit,
    viewModel: PayViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    var accountPickerTarget by remember { mutableStateOf<AccountPickerTarget?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> viewModel.setReceiptUri(uri) }

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            if (eff is PayEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    // Bottom Sheet: Pago inmediato (se abre desde el botón principal, accesos de servicio o Repetir)
    if (state.showDirectPaySheet) {
        val directSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissDirectPaySheet,
            sheetState = directSheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            DirectPaymentSheetContent(
                state = state,
                onSelectPreset = { preset ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.selectPreset(preset)
                },
                onAmountChange = viewModel::setAmount,
                onAddQuickAmount = { delta ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.addQuickAmount(delta)
                },
                onClearAmount = viewModel::clearAmount,
                onOpenAccountPicker = { accountPickerTarget = AccountPickerTarget.DIRECT_PAY },
                onConceptChange = viewModel::setConcept,
                onMerchantChange = viewModel::setMerchant,
                onSelectCategory = { catId ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.selectCategory(catId)
                },
                onSelectPaymentMethod = { pmId ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.selectPaymentMethod(pmId)
                },
                onAttachReceipt = { receiptPicker.launch("image/*") },
                onRemoveReceipt = { viewModel.setReceiptUri(null) },
                onToggleRemindMonthly = { enabled ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.setRemindMonthly(enabled)
                },
                onSubmit = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.submitDirectPayment()
                },
                onDismiss = viewModel::dismissDirectPaySheet
            )
        }
    }

    // Bottom Sheet: Confirmar y ajustar pago de recibo pendiente
    state.payingBill?.let { bill ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissBillPaymentSheet,
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            ConfirmBillPaymentSheetContent(
                bill = bill,
                amount = state.billAmount,
                selectedAccount = state.accounts.firstOrNull { it.id == state.billAccountId },
                paymentMethods = state.paymentMethods,
                selectedPaymentMethodId = state.billPaymentMethodId,
                notes = state.billNotes,
                errorMessage = state.billError,
                isSubmitting = state.isPayingBill,
                onAmountChange = viewModel::setBillAmount,
                onRestoreDefaultAmount = viewModel::restoreBillDefaultAmount,
                onOpenAccountPicker = { accountPickerTarget = AccountPickerTarget.BILL_CONFIRM },
                onSelectPaymentMethod = viewModel::selectBillPaymentMethod,
                onNotesChange = viewModel::setBillNotes,
                onConfirm = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.confirmBillPayment()
                },
                onDismiss = viewModel::dismissBillPaymentSheet
            )
        }
    }

    // Bottom Sheet: Selector visual de cuenta bancaria / billetera (encima de los modales de pago)
    accountPickerTarget?.let { target ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val selectedId = when (target) {
            AccountPickerTarget.DIRECT_PAY -> state.selectedAccountId
            AccountPickerTarget.BILL_CONFIRM -> state.billAccountId
        }
        ModalBottomSheet(
            onDismissRequest = { accountPickerTarget = null },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            PayAccountPickerSheetContent(
                accounts = state.accounts,
                selectedAccountId = selectedId,
                onSelect = { account ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    when (target) {
                        AccountPickerTarget.DIRECT_PAY -> viewModel.selectAccount(account.id)
                        AccountPickerTarget.BILL_CONFIRM -> viewModel.selectBillAccount(account.id)
                    }
                    accountPickerTarget = null
                },
                onDismiss = { accountPickerTarget = null }
            )
        }
    }

    // Bottom Sheet: Constancia / Voucher de pago realizado
    state.completedVoucher?.let { voucher ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissVoucher,
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            PaymentVoucherSheetContent(
                voucher = voucher,
                onDone = {
                    viewModel.dismissVoucher()
                    onBack()
                },
                onAnotherPayment = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.startAnotherPayment()
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        PayMidnightHero(
            paidThisMonth = state.paidThisMonthTotal,
            baseCurrency = state.baseCurrency,
            pendingBillsCount = state.pendingBills.size,
            pendingBillsTotal = state.pendingBillsTotal,
            hasUrgentBill = remember(state.pendingBills) {
                val today = LocalDate.now()
                state.pendingBills.any { bill ->
                    val due = runCatching { LocalDate.parse(bill.nextExecutionDate) }.getOrNull()
                    due != null && ChronoUnit.DAYS.between(today, due) <= 3
                }
            },
            onBack = onBack,
            onOpenRecurring = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenRecurring()
            }
        )

        when {
            state.isLoading -> FinanzaLoadingState("Preparando centro de pagos...")
            state.loadError != null -> FinanzaErrorState(state.loadError.orEmpty(), onRetry = { viewModel.loadAll() })
            state.accounts.isEmpty() -> NoAccountsPayState(onCreateAccount = onOpenAccounts)
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Botón principal + accesos rápidos para abrir el modal de Pago inmediato
                    item(key = "direct_pay_launcher") {
                        DirectPayLauncherBentoCard(
                            onOpenDirectPay = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.openDirectPaySheet()
                            },
                            onOpenPreset = { preset ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.openDirectPaySheet(preset)
                            }
                        )
                    }

                    // 2. Cuotas de préstamos y tarjetas de crédito por pagar
                    if (state.activeLoans.isNotEmpty() || state.activeCardsWithDebt.isNotEmpty()) {
                        item(key = "credits_due") {
                            CreditCommitmentsPayBentoCard(
                                loans = state.activeLoans,
                                cards = state.activeCardsWithDebt,
                                onOpenCredits = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenCredits()
                                }
                            )
                        }
                    }

                    // 3. Recibos por pagar (solo EXPENSE pendientes)
                    item(key = "pending_bills") {
                        if (state.pendingBills.isNotEmpty()) {
                            PendingBillsBentoCard(
                                bills = state.pendingBills,
                                onPayBill = { bill ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.openBillPaymentSheet(bill)
                                },
                                onManageRecurring = onOpenRecurring
                            )
                        } else {
                            NoPendingBillsBentoCard(onOpenRecurring = onOpenRecurring)
                        }
                    }

                    // 3. Pagar de nuevo (últimos pagos en 1 toque -> abre modal precargado)
                    if (state.recentPayments.isNotEmpty()) {
                        item(key = "recent_payments") {
                            RecentPaymentsBentoCard(
                                payments = state.recentPayments,
                                onRepeat = { tx ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.repeatPayment(tx)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PayMidnightHero(
    paidThisMonth: BigDecimal,
    baseCurrency: String,
    pendingBillsCount: Int,
    pendingBillsTotal: BigDecimal,
    hasUrgentBill: Boolean,
    onBack: () -> Unit,
    onOpenRecurring: () -> Unit
) {
    val heroShape = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp)
    val formattedPaid = CurrencyFormatter.format(paidThisMonth, baseCurrency)
    val paidAnnotated = remember(formattedPaid) {
        buildTwoToneAmount(formattedPaid, Color.White, 0.56f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = heroShape,
                ambientColor = PayMidnightDeep.copy(alpha = 0.25f),
                spotColor = PayCobalt.copy(alpha = 0.28f)
            )
            .clip(heroShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(PayMidnightDeep, PayMidnightNavy, PayCobalt, PayAzure),
                    start = Offset(0f, 0f),
                    end = Offset(1100f, 650f)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PaySkyGlow.copy(alpha = 0.34f), Color.Transparent),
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
                        text = "CENTRO DE PAGOS",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp,
                        color = Color(0xFFBAE6FD)
                    )
                    Text(
                        text = "Pagar",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        color = Color.White
                    )
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenRecurring),
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Autorenew,
                            contentDescription = null,
                            tint = Color(0xFFBAE6FD),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Programados",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Resumen glass: Pagado este mes + estado de recibos pendientes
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
                            text = "Pagado este mes",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = paidAnnotated,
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

                    if (pendingBillsCount > 0) {
                        val badgeDot = if (hasUrgentBill) Color(0xFFFDA4AF) else Color(0xFFFDE68A)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (hasUrgentBill) {
                                Color(0xFFF43F5E).copy(alpha = 0.24f)
                            } else {
                                Color.White.copy(alpha = 0.14f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (hasUrgentBill) Color(0xFFFDA4AF).copy(alpha = 0.42f) else Color.White.copy(alpha = 0.22f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(badgeDot)
                                    )
                                    Text(
                                        text = if (pendingBillsCount == 1) "1 por pagar" else "$pendingBillsCount por pagar",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = CurrencyFormatter.format(pendingBillsTotal, baseCurrency),
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = badgeDot,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF10B981).copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color(0xFF6EE7B7).copy(alpha = 0.36f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF6EE7B7))
                                )
                                Text(
                                    text = "Sin recibos",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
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
private fun CreditCommitmentsPayBentoCard(
    loans: List<LoanItem>,
    cards: List<CreditCardItem>,
    onOpenCredits: () -> Unit
) {
    PayBentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PaySectionMedallion(
                icon = Icons.Rounded.CreditCard,
                gradient = listOf(Color(0xFF065F46), PayEmerald, Color(0xFF10B981))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PRÉSTAMOS Y TARJETAS",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = PayEmerald
                )
                Text(
                    text = "Cuotas y tarjetas",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PayInkTitle
                )
            }
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenCredits),
                shape = RoundedCornerShape(50),
                color = PayIceBg,
                border = BorderStroke(1.dp, PayIceBorder)
            ) {
                Text(
                    text = "Gestionar",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = PayCobalt,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            loans.take(3).forEach { loan ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenCredits),
                    shape = RoundedCornerShape(18.dp),
                    color = PaySoftSurface,
                    border = BorderStroke(1.dp, PaySoftBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(PayIceBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AccountBalance, null, tint = PayCobalt, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = loan.name,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = PayInkTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${loan.lenderName} · Cuota #${(loan.paidInstallments + 1).coerceAtMost(loan.totalInstallments)}/${loan.totalInstallments}",
                                fontSize = 11.sp,
                                color = PayInkMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyFormatter.format(loan.monthlyInstallment.min(loan.remainingBalance), loan.currency),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PayInkTitle,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Text("Ir a pagar >", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = PayCobalt)
                        }
                    }
                }
            }

            cards.take(3).forEach { card ->
                val dueAmt = if (card.estimatedMonthlyDue > BigDecimal.ZERO) card.estimatedMonthlyDue else card.usedAmount
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenCredits),
                    shape = RoundedCornerShape(18.dp),
                    color = PaySoftSurface,
                    border = BorderStroke(1.dp, PaySoftBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(PayEmeraldBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CreditCard, null, tint = PayEmerald, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = card.name,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = PayInkTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${card.issuerName} · Pago día ${card.paymentDueDay}",
                                fontSize = 11.sp,
                                color = PayInkMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyFormatter.format(dueAmt, card.currency),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PayInkTitle,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Text("Ir a pagar >", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = PayEmerald)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingBillsBentoCard(
    bills: List<RecurringItem>,
    onPayBill: (RecurringItem) -> Unit,
    onManageRecurring: () -> Unit
) {
    PayBentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PaySectionMedallion(
                icon = Icons.Rounded.EventAvailable,
                gradient = listOf(Color(0xFF9F1239), PayRose, Color(0xFFFB7185))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PENDIENTES DE PAGO",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = PayRose
                )
                Text(
                    text = "Recibos por pagar",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = PayInkTitle
                )
            }
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onManageRecurring),
                shape = RoundedCornerShape(50),
                color = PayIceBg,
                border = BorderStroke(1.dp, PayIceBorder)
            ) {
                Text(
                    text = "Ver todos",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = PayCobalt,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            bills.forEach { bill ->
                PendingBillTile(
                    bill = bill,
                    onPay = { onPayBill(bill) }
                )
            }
        }
    }
}

@Composable
private fun PendingBillTile(
    bill: RecurringItem,
    onPay: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val dueDate = remember(bill.nextExecutionDate) {
        runCatching { LocalDate.parse(bill.nextExecutionDate) }.getOrNull()
    }
    val daysUntil = remember(dueDate, today) {
        dueDate?.let { ChronoUnit.DAYS.between(today, it) }
    }

    val (urgencyLabel, badgeBg, badgeBorder, badgeFg, tileBg, tileBorder) = when {
        daysUntil == null -> Tuple6(bill.nextExecutionDate, PayIceBg, PayIceBorder, PayCobalt, PaySoftSurface, PaySoftBorder)
        daysUntil < 0 -> Tuple6(
            if (daysUntil == -1L) "Venció ayer" else "Vencido hace ${-daysUntil}d",
            PayRoseBg,
            PayRoseBorder,
            PayRose,
            Color(0xFFFFF8F9),
            PayRoseBorder
        )
        daysUntil == 0L -> Tuple6("Vence hoy", PayRoseBg, PayRoseBorder, PayRose, Color(0xFFFFF8F9), PayRoseBorder)
        daysUntil <= 3L -> Tuple6(
            if (daysUntil == 1L) "Vence mañana" else "En $daysUntil días",
            PayAmberBg,
            PayAmberBorder,
            PayAmber,
            Color(0xFFFFFBF5),
            PayAmberBorder
        )
        else -> Tuple6(
            "Vence ${dueDate?.format(DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-PE"))) ?: bill.nextExecutionDate}",
            PayIceBg,
            PayIceBorder,
            PayCobalt,
            PaySoftSurface,
            PaySoftBorder
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = tileBg,
        border = BorderStroke(1.dp, tileBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bill.title,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = PayInkTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeBg,
                        border = BorderStroke(1.dp, badgeBorder)
                    ) {
                        Text(
                            text = urgencyLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = bill.accountName,
                        fontSize = 11.sp,
                        color = PayInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyFormatter.format(bill.nextExecutionAmount, bill.currency),
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PayInkTitle,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Spacer(modifier = Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(PayMidnightDeep, PayCobalt, PayAzure)))
                        .clickable(onClick = onPay)
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Pagar",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectPayLauncherBentoCard(
    onOpenDirectPay: () -> Unit,
    onOpenPreset: (PayServicePreset) -> Unit
) {
    PayBentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PaySectionMedallion(
                icon = Icons.Rounded.Payments,
                gradient = listOf(PayMidnightDeep, PayCobalt, PayAzure)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PAGO INMEDIATO",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = PayCobalt
                )
                Text(
                    text = "Paga en segundos",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = PayInkTitle
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Registra un pago de servicio, tarjeta o compra desde cualquiera de tus cuentas.",
            fontSize = 12.5.sp,
            color = PayInkMuted
        )

        Spacer(modifier = Modifier.height(14.dp))

        PayPrimaryCtaButton(
            text = "Nuevo pago inmediato",
            loading = false,
            enabled = true,
            onClick = onOpenDirectPay
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "O elige un servicio rápido",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = PayInkMuted,
            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(payServicePresets, key = { it.key }) { preset ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenPreset(preset) },
                    shape = RoundedCornerShape(16.dp),
                    color = PaySoftSurface,
                    border = BorderStroke(1.dp, PayCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = presetIcon(preset.key),
                            contentDescription = null,
                            tint = PayCobalt,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = preset.label,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PayInkTitle
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoPendingBillsBentoCard(onOpenRecurring: () -> Unit) {
    PayBentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PaySectionMedallion(
                icon = Icons.Rounded.CheckCircle,
                gradient = listOf(Color(0xFF047857), PayEmerald, Color(0xFF10B981))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "RECIBOS POR PAGAR",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = PayEmerald
                )
                Text(
                    text = "Estás al día",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PayInkTitle
                )
                Text(
                    text = "No tienes recibos programados pendientes por pagar.",
                    fontSize = 12.sp,
                    color = PayInkMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenRecurring),
                shape = RoundedCornerShape(50),
                color = PayIceBg,
                border = BorderStroke(1.dp, PayIceBorder)
            ) {
                Text(
                    text = "Agendar",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = PayCobalt,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun DirectPaymentSheetContent(
    state: PayUiState,
    onSelectPreset: (PayServicePreset) -> Unit,
    onAmountChange: (String) -> Unit,
    onAddQuickAmount: (BigDecimal) -> Unit,
    onClearAmount: () -> Unit,
    onOpenAccountPicker: () -> Unit,
    onConceptChange: (String) -> Unit,
    onMerchantChange: (String) -> Unit,
    onSelectCategory: (Long) -> Unit,
    onSelectPaymentMethod: (Short?) -> Unit,
    onAttachReceipt: () -> Unit,
    onRemoveReceipt: () -> Unit,
    onToggleRemindMonthly: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val selectedAccount = state.selectedAccount
    val currencyCode = selectedAccount?.currency ?: state.baseCurrency
    val currencySymbol = CurrencyFormatter.symbolFor(currencyCode)
    val parsedAmount = state.parsedAmount
    val insufficient = state.hasInsufficientBalanceForDirectPay

    val ctaLabel = if (parsedAmount != null) {
        "Pagar ${CurrencyFormatter.format(parsedAmount, currencyCode)}"
    } else {
        "Pagar ahora"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        SheetDragHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PaySectionMedallion(
                icon = Icons.Rounded.Payments,
                gradient = listOf(PayMidnightDeep, PayCobalt, PayAzure)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PAGO INMEDIATO",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = PayCobalt
                )
                Text(
                    text = "¿Qué vas a pagar hoy?",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 18.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = PayInkTitle
                )
            }
            SheetCloseButton(enabled = !state.isSubmitting, onClick = onDismiss)
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Accesos rápidos por servicio
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(payServicePresets, key = { it.key }) { preset ->
                val selected = state.selectedPresetKey == preset.key
                val bg by animateColorAsState(
                    targetValue = if (selected) PayCobalt else PaySoftSurface,
                    animationSpec = tween(180),
                    label = "presetBg"
                )
                val border by animateColorAsState(
                    targetValue = if (selected) PayCobalt else PayCardBorder,
                    animationSpec = tween(180),
                    label = "presetBorder"
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) Color.White else PayInkTitle,
                    animationSpec = tween(180),
                    label = "presetFg"
                )

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectPreset(preset) },
                    shape = RoundedCornerShape(16.dp),
                    color = bg,
                    border = BorderStroke(1.dp, border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = presetIcon(preset.key),
                            contentDescription = null,
                            tint = if (selected) Color(0xFFBAE6FD) else PayCobalt,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = preset.label,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = fg
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Editor de monto grande estilo neo-banco
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = if (insufficient) PayRoseBg.copy(alpha = 0.45f) else PaySoftSurface,
            border = BorderStroke(
                width = 1.2.dp,
                color = if (insufficient) PayRoseBorder else PayCardBorder
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "MONTO A PAGAR",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp,
                    color = if (insufficient) PayRose else PayInkMuted
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = currencySymbol,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (insufficient) PayRose else PayCobalt
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(contentAlignment = Alignment.Center) {
                        if (state.amount.isEmpty()) {
                            Text(
                                text = "0.00",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PayInkSubtle.copy(alpha = 0.55f),
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        BasicTextField(
                            value = state.amount,
                            onValueChange = onAmountChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (insufficient) PayRose else PayInkTitle,
                                textAlign = TextAlign.Center,
                                fontFeatureSettings = "tnum"
                            ),
                            cursorBrush = SolidColor(PayCobalt),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.width(170.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        BigDecimal("10") to "+10",
                        BigDecimal("50") to "+50",
                        BigDecimal("100") to "+100"
                    ).forEach { (delta, label) ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onAddQuickAmount(delta) },
                            shape = RoundedCornerShape(50),
                            color = Color.White,
                            border = BorderStroke(1.dp, PayIceBorder)
                        ) {
                            Text(
                                text = label,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = PayCobalt,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    if (state.amount.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onClearAmount),
                            shape = RoundedCornerShape(50),
                            color = PayRoseBg,
                            border = BorderStroke(1.dp, PayRoseBorder)
                        ) {
                            Text(
                                text = "Limpiar",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = PayRose,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Selector visual de cuenta de pago
        Text(
            text = "Pagar desde",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = PayInkTitle,
            modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
        )

        PayAccountSelectorCard(
            account = selectedAccount,
            onClick = onOpenAccountPicker
        )

        AnimatedVisibility(visible = insufficient && selectedAccount != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = PayRoseBg,
                border = BorderStroke(1.dp, PayRoseBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = PayRose,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Saldo insuficiente en ${selectedAccount?.name.orEmpty()}. Elige otra cuenta o ajusta el monto.",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PayRose
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Concepto
        PayInputField(
            value = state.concept,
            onValueChange = onConceptChange,
            label = "¿Qué estás pagando?",
            placeholder = "Ej. Recibo de luz, Netflix, Alquiler",
            leadingIcon = Icons.Rounded.EditNote,
            imeAction = ImeAction.Next
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Empresa / comercio / suministro (opcional)
        PayInputField(
            value = state.merchant,
            onValueChange = onMerchantChange,
            label = "Empresa, comercio o N.º suministro (opcional)",
            placeholder = "Ej. Luz del Sur, Movistar, Enel",
            leadingIcon = Icons.Rounded.Storefront,
            imeAction = ImeAction.Done,
            onDone = { focusManager.clearFocus() }
        )

        // Categoría de gasto (solo EXPENSE)
        if (state.expenseCategories.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Categoría del pago",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = PayInkTitle,
                modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.expenseCategories, key = { it.id }) { cat ->
                    val selected = cat.id == state.selectedCategoryId
                    val dotColor = parseSafeColor(cat.colorHex, PayCobalt)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectCategory(cat.id) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) PayCobalt else PaySoftSurface,
                        border = BorderStroke(1.dp, if (selected) PayCobalt else PayCardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) Color(0xFFBAE6FD) else dotColor)
                            )
                            Text(
                                text = cat.name,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else PayInkTitle
                            )
                        }
                    }
                }
            }
        }

        // Medio de pago
        if (state.paymentMethods.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Medio de pago",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = PayInkTitle,
                modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.paymentMethods.forEach { pm ->
                    val selected = pm.id == state.selectedPaymentMethodId
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectPaymentMethod(pm.id) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) PayIceBg else PaySoftSurface,
                        border = BorderStroke(1.dp, if (selected) PayCobalt else PayCardBorder)
                    ) {
                        Text(
                            text = pm.name,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) PayCobalt else PayInkMuted,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Comprobante adjunto
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onAttachReceipt),
            shape = RoundedCornerShape(16.dp),
            color = if (state.receiptUri != null) PayEmeraldBg else PaySoftSurface,
            border = BorderStroke(1.dp, if (state.receiptUri != null) PayEmeraldBorder else PayCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (state.receiptUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.AttachFile,
                    contentDescription = null,
                    tint = if (state.receiptUri != null) PayEmerald else PayCobalt,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(9.dp))
                Text(
                    text = if (state.receiptUri != null) "Comprobante adjunto listo" else "Adjuntar captura o boleta (opcional)",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.receiptUri != null) PayEmerald else PayInkTitle,
                    modifier = Modifier.weight(1f)
                )
                if (state.receiptUri != null) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.8f))
                            .clickable(onClick = onRemoveReceipt),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Quitar comprobante",
                            tint = PayEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Switch opcional: recordar cada mes
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = if (state.remindMonthly) PayIceBg else PaySoftSurface,
            border = BorderStroke(1.dp, if (state.remindMonthly) PayIceBorder else PayCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Recordar este pago cada mes",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = PayInkTitle
                    )
                    Text(
                        text = "Se agendará a partir del próximo mes (día ${LocalDate.now().dayOfMonth})",
                        fontSize = 11.sp,
                        color = PayInkMuted
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = state.remindMonthly,
                    onCheckedChange = onToggleRemindMonthly,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = PayCobalt,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFCBD5E1),
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
        }

        AnimatedVisibility(visible = !state.formError.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                shape = RoundedCornerShape(14.dp),
                color = PayRoseBg,
                border = BorderStroke(1.dp, PayRoseBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = PayRose,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = state.formError.orEmpty(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PayRose
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        PayPrimaryCtaButton(
            text = ctaLabel,
            loading = state.isSubmitting,
            enabled = !state.isSubmitting && !insufficient && parsedAmount != null,
            onClick = {
                focusManager.clearFocus()
                onSubmit()
            }
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun RecentPaymentsBentoCard(
    payments: List<TransactionItem>,
    onRepeat: (TransactionItem) -> Unit
) {
    PayBentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PaySectionMedallion(
                icon = Icons.Rounded.History,
                gradient = listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF38BDF8))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ATAJO EN 1 TOQUE",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = Color(0xFF0284C7)
                )
                Text(
                    text = "Pagar de nuevo",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = PayInkTitle
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            payments.take(5).forEach { tx ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = PaySoftSurface,
                    border = BorderStroke(1.dp, PaySoftBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dotColor = parseSafeColor(tx.categoryColorHex, PayCobalt)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(dotColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = dotColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.description,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = PayInkTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(tx.accountName)
                                    if (!tx.sourceOrMerchant.isNullOrBlank()) {
                                        append(" · ")
                                        append(tx.sourceOrMerchant)
                                    } else if (!tx.categoryName.isNullOrBlank()) {
                                        append(" · ")
                                        append(tx.categoryName)
                                    }
                                },
                                fontSize = 11.sp,
                                color = PayInkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyFormatter.format(tx.amount, tx.currency),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PayInkTitle,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onRepeat(tx) },
                                shape = RoundedCornerShape(50),
                                color = PayIceBg,
                                border = BorderStroke(1.dp, PayIceBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Replay,
                                        contentDescription = null,
                                        tint = PayCobalt,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Repetir",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PayCobalt
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PayAccountSelectorCard(
    account: Account?,
    onClick: () -> Unit
) {
    if (account == null) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(18.dp),
            color = PaySoftSurface,
            border = BorderStroke(1.dp, PayCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Seleccionar cuenta de pago",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PayInkMuted,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = PayCobalt
                )
            }
        }
        return
    }

    val style = remember(account.id, account.name, account.institutionName, account.colorHex) {
        resolveWalletBankStyle(account)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = PaySoftSurface,
        border = BorderStroke(1.dp, PayCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(style.gradientColors)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = accountTypeIcon(account.accountType),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.name,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = PayInkTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Disponible: ${CurrencyFormatter.format(account.currentBalance, account.currency)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PayCobalt,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(PayIceBg)
                    .border(1.dp, PayIceBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Cambiar cuenta",
                    tint = PayCobalt,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun PayAccountPickerSheetContent(
    accounts: List<Account>,
    selectedAccountId: Long?,
    onSelect: (Account) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        SheetDragHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ORIGEN DEL PAGO",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = PayCobalt
                )
                Text(
                    text = "Elige una cuenta",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PayInkTitle
                )
            }
            SheetCloseButton(onClick = onDismiss)
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            accounts.forEach { acc ->
                val selected = acc.id == selectedAccountId
                val style = remember(acc.id, acc.name, acc.institutionName, acc.colorHex) {
                    resolveWalletBankStyle(acc)
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onSelect(acc) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) PayIceBg else PaySoftSurface,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) PayCobalt else PayCardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(style.gradientColors)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = accountTypeIcon(acc.accountType),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = acc.name,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = PayInkTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = acc.institutionName?.takeIf { it.isNotBlank() } ?: acc.currency,
                                fontSize = 11.5.sp,
                                color = PayInkMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyFormatter.format(acc.currentBalance, acc.currency),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PayInkTitle,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            if (selected) {
                                Text(
                                    text = "Seleccionada",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PayCobalt
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun ConfirmBillPaymentSheetContent(
    bill: RecurringItem,
    amount: String,
    selectedAccount: Account?,
    paymentMethods: List<PaymentMethod>,
    selectedPaymentMethodId: Short?,
    notes: String,
    errorMessage: String?,
    isSubmitting: Boolean,
    onAmountChange: (String) -> Unit,
    onRestoreDefaultAmount: () -> Unit,
    onOpenAccountPicker: () -> Unit,
    onSelectPaymentMethod: (Short?) -> Unit,
    onNotesChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val currency = selectedAccount?.currency ?: bill.currency
    val symbol = CurrencyFormatter.symbolFor(currency)
    val parsedAmount = ValidationUtils.parsePositiveAmount(amount)
    val isModifiedAmount = parsedAmount != null && parsedAmount.compareTo(bill.nextExecutionAmount) != 0
    val insufficient = selectedAccount != null &&
        parsedAmount != null &&
        !selectedAccount.allowNegative &&
        parsedAmount > selectedAccount.currentBalance

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        SheetDragHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PaySectionMedallion(
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                gradient = listOf(PayMidnightDeep, PayCobalt, PayAzure)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CONFIRMAR PAGO DE RECIBO",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = PayCobalt
                )
                Text(
                    text = bill.title,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PayInkTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            SheetCloseButton(enabled = !isSubmitting, onClick = onDismiss)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Chips resumen del recibo
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = RoundedCornerShape(50),
                color = PayIceBg,
                border = BorderStroke(1.dp, PayIceBorder)
            ) {
                Text(
                    text = bill.categoryName,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = PayCobalt,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = PaySoftSurface,
                border = BorderStroke(1.dp, PayCardBorder)
            ) {
                Text(
                    text = "Vencimiento: ${bill.nextExecutionDate}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PayInkMuted,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Monto real editable
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = if (insufficient) PayRoseBg.copy(alpha = 0.45f) else PaySoftSurface,
            border = BorderStroke(1.dp, if (insufficient) PayRoseBorder else PayCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "MONTO REAL A PAGAR HOY",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = PayInkMuted
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = symbol,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (insufficient) PayRose else PayCobalt
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    BasicTextField(
                        value = amount,
                        onValueChange = onAmountChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (insufficient) PayRose else PayInkTitle,
                            textAlign = TextAlign.Center,
                            fontFeatureSettings = "tnum"
                        ),
                        cursorBrush = SolidColor(PayCobalt),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        modifier = Modifier.width(160.dp)
                    )
                }

                if (isModifiedAmount) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onRestoreDefaultAmount),
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        border = BorderStroke(1.dp, PayIceBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = null,
                                tint = PayCobalt,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Monto programado: ${CurrencyFormatter.format(bill.nextExecutionAmount, bill.currency)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PayCobalt
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Cuenta de pago",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = PayInkTitle,
            modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
        )
        PayAccountSelectorCard(account = selectedAccount, onClick = onOpenAccountPicker)

        if (paymentMethods.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Medio de pago",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = PayInkTitle,
                modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                paymentMethods.forEach { pm ->
                    val selected = pm.id == selectedPaymentMethodId
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectPaymentMethod(pm.id) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) PayIceBg else PaySoftSurface,
                        border = BorderStroke(1.dp, if (selected) PayCobalt else PayCardBorder)
                    ) {
                        Text(
                            text = pm.name,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) PayCobalt else PayInkMuted,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        PayInputField(
            value = notes,
            onValueChange = onNotesChange,
            label = "Nota u operación (opcional)",
            placeholder = "Ej. N.º operación Yape o código de recibo",
            leadingIcon = Icons.Rounded.EditNote,
            imeAction = ImeAction.Done,
            onDone = { focusManager.clearFocus() }
        )

        val visibleError = when {
            insufficient -> "Saldo insuficiente en ${selectedAccount?.name.orEmpty()}. Selecciona otra cuenta."
            !errorMessage.isNullOrBlank() -> errorMessage
            else -> null
        }

        AnimatedVisibility(visible = visibleError != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                shape = RoundedCornerShape(14.dp),
                color = PayRoseBg,
                border = BorderStroke(1.dp, PayRoseBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = PayRose,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = visibleError.orEmpty(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PayRose
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        PayPrimaryCtaButton(
            text = if (parsedAmount != null) {
                "Confirmar pago · ${CurrencyFormatter.format(parsedAmount, currency)}"
            } else {
                "Confirmar pago"
            },
            loading = isSubmitting,
            enabled = !isSubmitting && !insufficient && parsedAmount != null && selectedAccount != null,
            onClick = {
                focusManager.clearFocus()
                onConfirm()
            }
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun PaymentVoucherSheetContent(
    voucher: PaymentVoucher,
    onDone: () -> Unit,
    onAnotherPayment: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SheetDragHandle()
        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF047857), PayEmerald, Color(0xFF10B981)))
                )
                .border(3.dp, PayEmeraldBg, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "¡Pago realizado!",
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            color = PayInkTitle
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = CurrencyFormatter.format(voucher.amount, voucher.currency),
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 31.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.8).sp,
            color = PayCobalt,
            style = TextStyle(fontFeatureSettings = "tnum")
        )

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = PaySoftSurface,
            border = BorderStroke(1.dp, PayCardBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                VoucherLine("Concepto", voucher.title)
                if (!voucher.merchant.isNullOrBlank()) {
                    HorizontalDivider(color = PaySoftBorder)
                    VoucherLine("Empresa / comercio", voucher.merchant)
                }
                HorizontalDivider(color = PaySoftBorder)
                VoucherLine("Pagado desde", voucher.accountName)
                if (voucher.remainingAccountBalance != null) {
                    HorizontalDivider(color = PaySoftBorder)
                    VoucherLine(
                        "Saldo disponible",
                        CurrencyFormatter.format(voucher.remainingAccountBalance, voucher.currency),
                        highlight = true
                    )
                }
                HorizontalDivider(color = PaySoftBorder)
                VoucherLine("Categoría", voucher.categoryName)
                if (!voucher.paymentMethodName.isNullOrBlank()) {
                    HorizontalDivider(color = PaySoftBorder)
                    VoucherLine("Medio de pago", voucher.paymentMethodName)
                }
                HorizontalDivider(color = PaySoftBorder)
                VoucherLine("Fecha", voucher.paidAtLabel)
                if (!voucher.referenceCode.isNullOrBlank()) {
                    HorizontalDivider(color = PaySoftBorder)
                    VoucherLine("Referencia", voucher.referenceCode)
                }
                if (!voucher.nextDueDateLabel.isNullOrBlank()) {
                    HorizontalDivider(color = PaySoftBorder)
                    VoucherLine(
                        if (voucher.reminderCreated) "Recordatorio creado" else "Próximo vencimiento",
                        voucher.nextDueDateLabel,
                        highlight = true
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        PayPrimaryCtaButton(
            text = "Listo",
            loading = false,
            enabled = true,
            onClick = onDone
        )

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onAnotherPayment),
            shape = RoundedCornerShape(50),
            color = PayIceBg,
            border = BorderStroke(1.dp, PayIceBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "Hacer otro pago",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = PayCobalt
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun VoucherLine(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = PayInkMuted,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlight) PayEmerald else PayInkTitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun NoAccountsPayState(onCreateAccount: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PayBentoCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PaySectionMedallion(
                    icon = Icons.Rounded.AccountBalance,
                    gradient = listOf(PayMidnightDeep, PayCobalt, PayAzure)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Crea tu primera cuenta para pagar",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PayInkTitle,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Agrega tu cuenta bancaria, efectivo o billetera Yape/Plin para poder registrar y controlar tus pagos.",
                    fontSize = 13.sp,
                    color = PayInkMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                PayPrimaryCtaButton(
                    text = "Ir a Mis cuentas",
                    loading = false,
                    enabled = true,
                    onClick = onCreateAccount
                )
            }
        }
    }
}

@Composable
private fun PayBentoCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = PayMidnightDeep.copy(alpha = 0.06f),
                spotColor = PayCobalt.copy(alpha = 0.08f)
            ),
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PayCardBorder)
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
private fun PaySectionMedallion(icon: ImageVector, gradient: List<Color>) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(gradient)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun PayInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    imeAction: ImeAction = ImeAction.Next,
    onDone: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = PayInkTitle,
            modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PayInkSubtle
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = PayCobalt,
                    modifier = Modifier.size(19.dp)
                )
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = PayInkTitle,
                fontWeight = FontWeight.Medium
            ),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onDone = { onDone?.invoke() },
                onNext = { onDone?.invoke() }
            ),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = PaySoftSurface,
                focusedBorderColor = PayCobalt,
                unfocusedBorderColor = PayCardBorder,
                cursorColor = PayCobalt,
                focusedTextColor = PayInkTitle,
                unfocusedTextColor = PayInkTitle
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PayPrimaryCtaButton(
    text: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val active = enabled && !loading
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(
                elevation = if (active) 12.dp else 2.dp,
                shape = RoundedCornerShape(50),
                ambientColor = PayCobalt.copy(alpha = 0.28f),
                spotColor = PayCobalt.copy(alpha = 0.34f)
            )
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    colors = if (active) {
                        listOf(PayMidnightDeep, PayCobalt, PayAzure)
                    } else {
                        listOf(
                            PayMidnightDeep.copy(alpha = 0.42f),
                            PayCobalt.copy(alpha = 0.42f),
                            PayAzure.copy(alpha = 0.42f)
                        )
                    }
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
            .clickable(enabled = active, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.4.dp
            )
        } else {
            Text(
                text = text,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun SheetDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(42.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(50))
            .background(PayCardBorder)
    )
}

@Composable
private fun SheetCloseButton(
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(PaySoftSurface)
            .border(1.dp, PayCardBorder, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Cerrar",
            tint = PayInkMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun presetIcon(key: String): ImageVector = when (key) {
    "luz" -> Icons.Rounded.Bolt
    "agua" -> Icons.Rounded.WaterDrop
    "internet" -> Icons.Rounded.Wifi
    "celular" -> Icons.Rounded.Smartphone
    "alquiler" -> Icons.Rounded.Home
    "tarjeta" -> Icons.Rounded.CreditCard
    "streaming" -> Icons.Rounded.LiveTv
    else -> Icons.AutoMirrored.Rounded.ReceiptLong
}

private fun accountTypeIcon(accountType: String): ImageVector = when (accountType.uppercase()) {
    "CASH" -> Icons.Rounded.Payments
    "DIGITAL_WALLET" -> Icons.Rounded.Smartphone
    "SAVINGS" -> Icons.Rounded.Savings
    "CREDIT_CARD" -> Icons.Rounded.CreditCard
    "BANK" -> Icons.Rounded.AccountBalance
    else -> Icons.Rounded.AccountBalanceWallet
}

private fun buildTwoToneAmount(
    formatted: String,
    mainColor: Color,
    decimalAlpha: Float
) = buildAnnotatedString {
    val dotIndex = formatted.lastIndexOf('.')
    if (dotIndex > 0 && dotIndex < formatted.lastIndex) {
        withStyle(SpanStyle(color = mainColor)) {
            append(formatted.substring(0, dotIndex))
        }
        withStyle(SpanStyle(color = mainColor.copy(alpha = decimalAlpha))) {
            append(formatted.substring(dotIndex))
        }
    } else {
        withStyle(SpanStyle(color = mainColor)) {
            append(formatted)
        }
    }
}

private data class Tuple6<A, B, C, D, E, F>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E,
    val f: F
)
