package com.finanza.presentation.transfers

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.common.DateTimeUtils
import com.finanza.core.common.UiState
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.components.resolveWalletBankStyle
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.Account
import com.finanza.domain.model.TransferItem
import java.math.BigDecimal
import java.math.RoundingMode

private val TrMidnightDeep = Color(0xFF02113B)
private val TrMidnightNavy = Color(0xFF03236B)
private val TrCobalt = Color(0xFF0047BA)
private val TrAzure = Color(0xFF1F74E6)
private val TrSkyGlow = Color(0xFF4CA2FF)
private val TrInkTitle = Color(0xFF061B4E)
private val TrInkMuted = Color(0xFF5E7196)
private val TrCardBorder = Color(0xFFE2ECFA)
private val TrSoftSurface = Color(0xFFF5F9FF)
private val TrSoftBorder = Color(0xFFE2ECFA)
private val TrIceBg = Color(0xFFEEF4FF)
private val TrIceBorder = Color(0xFFCFE0FF)
private val TrEmerald = Color(0xFF059669)
private val TrEmeraldBg = Color(0xFFE6F9F0)
private val TrRose = Color(0xFFE11D48)
private val TrRoseBg = Color(0xFFFFF0F3)

private enum class TransferPickerMode { SOURCE, DESTINATION }

private enum class TransferHistoryFilter(val label: String) {
    ALL("Todas"),
    CONFIRMED("Confirmadas"),
    VOIDED("Anuladas")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransfersScreen(
    onBack: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    viewModel: TransfersViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

    var amountsVisible by rememberSaveable { mutableStateOf(true) }
    var pickerMode by remember { mutableStateOf<TransferPickerMode?>(null) }
    var selectedTransfer by remember { mutableStateOf<TransferItem?>(null) }
    var historyFilter by rememberSaveable { mutableStateOf(TransferHistoryFilter.ALL) }
    var swapTurns by remember { mutableIntStateOf(0) }
    val swapRotation by animateFloatAsState(
        targetValue = swapTurns * 180f,
        animationSpec = tween(durationMillis = 320),
        label = "swapRotation"
    )

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            if (eff is TransferEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    val sourceAccount = state.sourceAccount
    val destAccount = state.destAccount
    val sameAccountSelected = sourceAccount != null && destAccount != null && sourceAccount.id == destAccount.id
    val parsedAmount = remember(state.amount) {
        state.amount.trim().replace(",", ".").toBigDecimalOrNull()
    }
    val exceedsBalance = sourceAccount != null &&
        parsedAmount != null &&
        parsedAmount > sourceAccount.currentBalance

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Midnight Glass de Transferencias
        item(key = "transfers_hero") {
            TransfersMidnightHero(
                sourceAccount = sourceAccount,
                destAccount = destAccount,
                accountsCount = state.accounts.size,
                requiresExchangeRate = state.requiresExchangeRate,
                amountsVisible = amountsVisible,
                onBack = onBack,
                onToggleVisibility = { amountsVisible = !amountsVisible }
            )
        }

        // 2. Compositor Bento de nueva transferencia
        item(key = "transfers_composer") {
            val cardShape = RoundedCornerShape(28.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = cardShape,
                        ambientColor = TrMidnightNavy.copy(alpha = 0.09f),
                        spotColor = TrMidnightNavy.copy(alpha = 0.12f)
                    ),
                shape = cardShape,
                color = Color.White,
                border = BorderStroke(1.dp, TrCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "NUEVA OPERACIÓN",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                color = TrAzure
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "Mover entre tus cuentas",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp,
                                color = TrInkTitle
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (state.requiresExchangeRate) TrIceBg else TrEmeraldBg
                        ) {
                            Text(
                                text = if (state.requiresExchangeRate) "Multimoneda" else "Inmediata",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.requiresExchangeRate) TrCobalt else TrEmerald,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Selector visual Origen <-> Destino con botón de intercambio animado
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AccountSelectorTile(
                                roleLabel = "DESDE · CUENTA ORIGEN",
                                account = sourceAccount,
                                amountsVisible = amountsVisible,
                                placeholder = "Seleccionar origen",
                                onClick = { pickerMode = TransferPickerMode.SOURCE }
                            )
                            AccountSelectorTile(
                                roleLabel = "HACIA · CUENTA DESTINO",
                                account = destAccount,
                                amountsVisible = amountsVisible,
                                placeholder = "Seleccionar destino",
                                onClick = { pickerMode = TransferPickerMode.DESTINATION }
                            )
                        }

                        // Botón circular flotante de intercambio rápido (⇅)
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 18.dp)
                                .size(40.dp)
                                .shadow(
                                    elevation = 7.dp,
                                    shape = CircleShape,
                                    ambientColor = TrCobalt.copy(alpha = 0.30f),
                                    spotColor = TrCobalt.copy(alpha = 0.36f)
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(TrMidnightDeep, TrCobalt, TrAzure))
                                )
                                .border(2.dp, Color.White, CircleShape)
                                .clickable(enabled = state.accounts.size >= 2) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    swapTurns += 1
                                    viewModel.swapAccounts()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Intercambiar cuentas",
                                tint = Color.White,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(swapRotation)
                            )
                        }
                    }

                    AnimatedVisibility(visible = sameAccountSelected) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = TrRoseBg,
                            border = BorderStroke(1.dp, Color(0xFFFECDD3))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = TrRose,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "La cuenta de origen y destino deben ser diferentes.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TrRose,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Bloque de monto editorial grande + chips rápidos
                    val srcCurrency = sourceAccount?.currency ?: "PEN"
                    val srcSymbol = CurrencyFormatter.symbolFor(srcCurrency)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = TrSoftSurface,
                        border = BorderStroke(
                            1.2.dp,
                            if (exceedsBalance) TrRose.copy(alpha = 0.55f) else TrSoftBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "MONTO A TRANSFERIR",
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp,
                                    color = TrInkMuted
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, TrSoftBorder)
                                ) {
                                    Text(
                                        text = srcCurrency,
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TrCobalt,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = srcSymbol,
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (exceedsBalance) TrRose else TrCobalt
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (state.amount.isBlank()) {
                                        Text(
                                            text = "0.00",
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFB5C4DD)
                                        )
                                    }
                                    BasicTextField(
                                        value = state.amount,
                                        onValueChange = viewModel::setAmount,
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (exceedsBalance) TrRose else TrInkTitle,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        cursorBrush = SolidColor(TrCobalt),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Decimal,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = { focusManager.clearFocus() }
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (sourceAccount != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                val balanceHint = when {
                                    exceedsBalance -> {
                                        val avail = if (amountsVisible) {
                                            CurrencyFormatter.format(sourceAccount.currentBalance, srcCurrency)
                                        } else "$srcSymbol ••••"
                                        "Supera tu saldo disponible ($avail)"
                                    }
                                    parsedAmount != null && parsedAmount > BigDecimal.ZERO -> {
                                        val remaining = sourceAccount.currentBalance.subtract(parsedAmount)
                                        val remText = if (amountsVisible) {
                                            CurrencyFormatter.format(remaining, srcCurrency)
                                        } else "$srcSymbol ••••"
                                        "Saldo restante en origen: $remText"
                                    }
                                    else -> {
                                        val avail = if (amountsVisible) {
                                            CurrencyFormatter.format(sourceAccount.currentBalance, srcCurrency)
                                        } else "$srcSymbol ••••"
                                        "Disponible: $avail"
                                    }
                                }
                                Text(
                                    text = balanceHint,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (exceedsBalance) FontWeight.Bold else FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (exceedsBalance) TrRose else TrInkMuted
                                )
                            }

                            Spacer(modifier = Modifier.height(11.dp))

                            // Chips rápidos de monto (+50, +100, +200, +500, Todo)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                listOf("50", "100", "200", "500").forEach { preset ->
                                    QuickAmountChip(
                                        label = "$srcSymbol $preset",
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.setAmount(preset)
                                        }
                                    )
                                }
                                if (sourceAccount != null && sourceAccount.currentBalance > BigDecimal.ZERO) {
                                    QuickAmountChip(
                                        label = "Todo",
                                        highlighted = true,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.setAmount(
                                                sourceAccount.currentBalance
                                                    .setScale(2, RoundingMode.HALF_UP)
                                                    .stripTrailingZeros()
                                                    .toPlainString()
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Panel de conversión multimoneda (cuando origen y destino difieren en divisa)
                    AnimatedVisibility(visible = state.requiresExchangeRate) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = TrIceBg,
                            border = BorderStroke(1.dp, TrIceBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(TrCobalt),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CurrencyExchange,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Conversión ${sourceAccount?.currency} → ${destAccount?.currency}",
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = TrInkTitle
                                        )
                                        Text(
                                            text = "Tipo de cambio explícito aplicado a esta operación",
                                            fontSize = 10.5.sp,
                                            color = TrInkMuted
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = state.exchangeRate,
                                    onValueChange = viewModel::setExchangeRate,
                                    singleLine = true,
                                    placeholder = { Text("Ej. 3.7500", color = Color(0xFF8FA0BE)) },
                                    prefix = {
                                        Text(
                                            text = "1 ${sourceAccount?.currency ?: ""} = ",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TrInkMuted
                                        )
                                    },
                                    suffix = {
                                        Text(
                                            text = destAccount?.currency.orEmpty(),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = TrCobalt
                                        )
                                    },
                                    textStyle = TextStyle(
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TrInkTitle,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White,
                                        focusedBorderColor = TrCobalt,
                                        unfocusedBorderColor = TrIceBorder,
                                        cursorColor = TrCobalt
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                state.convertedPreview?.let { preview ->
                                    if (destAccount != null) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, TrEmerald.copy(alpha = 0.25f))
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Se acreditará en destino",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TrInkMuted
                                                )
                                                Text(
                                                    text = CurrencyFormatter.format(preview, destAccount.currency),
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = FinanzaDisplayFontFamily,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = TrEmerald
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Campo de concepto opcional limpio
                    Text(
                        text = "Concepto (opcional)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1E325C),
                        modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = state.description,
                        onValueChange = viewModel::setDescription,
                        placeholder = {
                            Text(
                                text = "Ej. Ahorro mensual, recarga Yape, pago...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF8FA0BE)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = TrCobalt,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = TrInkTitle,
                            fontWeight = FontWeight.Medium
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = TrSoftSurface,
                            focusedBorderColor = TrCobalt,
                            unfocusedBorderColor = TrSoftBorder,
                            cursorColor = TrCobalt
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // CTA principal Midnight-to-Cobalt Glass
                    val canSubmit = !state.isSubmitting &&
                        sourceAccount != null &&
                        destAccount != null &&
                        !sameAccountSelected &&
                        (parsedAmount ?: BigDecimal.ZERO) > BigDecimal.ZERO

                    val ctaText = if (parsedAmount != null && parsedAmount > BigDecimal.ZERO) {
                        "Transferir ${CurrencyFormatter.format(parsedAmount, srcCurrency)}"
                    } else {
                        "Ejecutar transferencia"
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .shadow(
                                elevation = if (canSubmit) 12.dp else 2.dp,
                                shape = RoundedCornerShape(50),
                                ambientColor = TrCobalt.copy(alpha = 0.28f),
                                spotColor = TrCobalt.copy(alpha = 0.34f)
                            )
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = if (canSubmit) {
                                        listOf(TrMidnightDeep, TrCobalt, TrAzure)
                                    } else {
                                        listOf(
                                            TrMidnightDeep.copy(alpha = 0.45f),
                                            TrCobalt.copy(alpha = 0.45f),
                                            TrAzure.copy(alpha = 0.45f)
                                        )
                                    }
                                )
                            )
                            .clickable(enabled = !state.isSubmitting) {
                                focusManager.clearFocus()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.executeTransfer()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.4.dp
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = ctaText,
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = Color(0xFFBAE6FD),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Tarjeta Bento de Historial de Transferencias
        item(key = "transfers_history") {
            TransferHistoryBentoCard(
                historyState = state.historyState,
                activeFilter = historyFilter,
                amountsVisible = amountsVisible,
                onSelectFilter = { historyFilter = it },
                onSelectTransfer = { selectedTransfer = it },
                onRetry = viewModel::loadAll,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
        }
    }

    // BottomSheet selector visual de cuentas (Origen / Destino)
    pickerMode?.let { mode ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { pickerMode = null },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
        ) {
            AccountPickerSheetContent(
                title = if (mode == TransferPickerMode.SOURCE) "Elige cuenta origen" else "Elige cuenta destino",
                subtitle = if (mode == TransferPickerMode.SOURCE) {
                    "Cuenta desde donde saldrá el dinero"
                } else {
                    "Cuenta que recibirá la transferencia"
                },
                accounts = state.accounts,
                selectedId = if (mode == TransferPickerMode.SOURCE) state.sourceAccountId else state.destAccountId,
                oppositeId = if (mode == TransferPickerMode.SOURCE) state.destAccountId else state.sourceAccountId,
                amountsVisible = amountsVisible,
                onSelect = { accountId ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (mode == TransferPickerMode.SOURCE) {
                        viewModel.selectSource(accountId)
                    } else {
                        viewModel.selectDestination(accountId)
                    }
                    pickerMode = null
                }
            )
        }
    }

    // BottomSheet recibo digital + confirmación segura de anulación
    selectedTransfer?.let { item ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedTransfer = null },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
        ) {
            TransferReceiptSheetContent(
                transfer = item,
                amountsVisible = amountsVisible,
                onVoid = { reason ->
                    viewModel.voidTransfer(item.id, reason.ifBlank { "Anulación manual desde app" })
                    selectedTransfer = null
                },
                onClose = { selectedTransfer = null }
            )
        }
    }
}

@Composable
private fun TransfersMidnightHero(
    sourceAccount: Account?,
    destAccount: Account?,
    accountsCount: Int,
    requiresExchangeRate: Boolean,
    amountsVisible: Boolean,
    onBack: () -> Unit,
    onToggleVisibility: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(TrMidnightDeep, TrMidnightNavy, TrCobalt, TrAzure)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        TrSkyGlow.copy(alpha = 0.34f),
                        TrAzure.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.88f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.88f),
                radius = size.width * 0.72f
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.94f, size.height * 0.14f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp)
        ) {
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
                        text = "MOVIMIENTO ENTRE CUENTAS",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp,
                        color = Color(0xFFBAE6FD)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "Transferencias",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        color = Color.White
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .clickable(onClick = onToggleVisibility),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (amountsVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (amountsVisible) "Ocultar saldos" else "Mostrar saldos",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Banner de ruta activa Origen -> Destino
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.11f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
            ) {
                if (accountsCount < 2) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color(0xFFBAE6FD),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Necesitas al menos 2 cuentas activas para transferir fondos entre ellas.",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.88f),
                            fontWeight = FontWeight.Medium,
                            lineHeight = 16.sp
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ORIGEN",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = Color(0xFFBAE6FD)
                            )
                            Text(
                                text = sourceAccount?.name ?: "—",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (sourceAccount != null) {
                                Text(
                                    text = if (amountsVisible) {
                                        CurrencyFormatter.format(sourceAccount.currentBalance, sourceAccount.currency)
                                    } else {
                                        "${CurrencyFormatter.symbolFor(sourceAccount.currency)} ••••"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (requiresExchangeRate) Icons.Rounded.CurrencyExchange else Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "DESTINO",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = Color(0xFFBAE6FD)
                            )
                            Text(
                                text = destAccount?.name ?: "—",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (destAccount != null) {
                                Text(
                                    text = if (amountsVisible) {
                                        CurrencyFormatter.format(destAccount.currentBalance, destAccount.currency)
                                    } else {
                                        "${CurrencyFormatter.symbolFor(destAccount.currency)} ••••"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1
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
private fun AccountSelectorTile(
    roleLabel: String,
    account: Account?,
    amountsVisible: Boolean,
    placeholder: String,
    onClick: () -> Unit
) {
    val style = account?.let { resolveWalletBankStyle(it) }
    val shape = RoundedCornerShape(20.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = TrSoftSurface,
        border = BorderStroke(1.dp, TrSoftBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 13.dp, end = 58.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(
                            style?.gradientColors ?: listOf(TrMidnightDeep, TrCobalt)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = transferAccountIcon(account?.accountType),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = roleLabel,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = TrAzure
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = account?.name ?: placeholder,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TrInkTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TrCobalt,
                        modifier = Modifier.size(17.dp)
                    )
                }
                if (account != null) {
                    val balanceText = if (amountsVisible) {
                        CurrencyFormatter.format(account.currentBalance, account.currency)
                    } else {
                        "${CurrencyFormatter.symbolFor(account.currency)} ••••"
                    }
                    Text(
                        text = "${style?.brandTitle ?: account.currency} · $balanceText",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TrInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAmountChip(
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (highlighted) TrIceBg else Color.White,
        border = BorderStroke(1.dp, if (highlighted) TrIceBorder else TrSoftBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = if (highlighted) TrCobalt else TrMidnightNavy,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.5.dp)
        )
    }
}

@Composable
private fun TransferHistoryBentoCard(
    historyState: UiState<List<TransferItem>>,
    activeFilter: TransferHistoryFilter,
    amountsVisible: Boolean,
    onSelectFilter: (TransferHistoryFilter) -> Unit,
    onSelectTransfer: (TransferItem) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(28.dp)
    val allItems = (historyState as? UiState.Success)?.data.orEmpty()
    val filteredItems = remember(allItems, activeFilter) {
        when (activeFilter) {
            TransferHistoryFilter.ALL -> allItems
            TransferHistoryFilter.CONFIRMED -> allItems.filter { it.status == "CONFIRMED" }
            TransferHistoryFilter.VOIDED -> allItems.filter { it.status == "VOIDED" }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = cardShape,
                ambientColor = TrMidnightNavy.copy(alpha = 0.09f),
                spotColor = TrMidnightNavy.copy(alpha = 0.12f)
            ),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, TrCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .shadow(
                            elevation = 5.dp,
                            shape = CircleShape,
                            ambientColor = TrCobalt.copy(alpha = 0.28f),
                            spotColor = TrCobalt.copy(alpha = 0.30f)
                        )
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(TrMidnightDeep, TrCobalt, TrAzure))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(11.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "REGISTRO ATÓMICO",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = TrAzure
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Historial de transferencias",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp,
                            color = TrInkTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (allItems.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(7.dp))
                            Surface(shape = RoundedCornerShape(50), color = TrIceBg) {
                                Text(
                                    text = filteredItems.size.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = TrCobalt,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (allItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF3F7FF),
                    border = BorderStroke(1.dp, Color(0xFFE3ECFA))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TransferHistoryFilter.entries.forEach { filter ->
                            val selected = activeFilter == filter
                            val bg by animateColorAsState(
                                targetValue = if (selected) {
                                    when (filter) {
                                        TransferHistoryFilter.ALL -> TrMidnightNavy
                                        TransferHistoryFilter.CONFIRMED -> TrCobalt
                                        TransferHistoryFilter.VOIDED -> TrRose
                                    }
                                } else Color.Transparent,
                                animationSpec = tween(200),
                                label = "trFilterBg"
                            )
                            val fg by animateColorAsState(
                                targetValue = if (selected) Color.White else TrInkMuted,
                                animationSpec = tween(200),
                                label = "trFilterFg"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg)
                                    .clickable { onSelectFilter(filter) }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filter.label,
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = fg,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (historyState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FinanzaLoadingState("Cargando transferencias...")
                    }
                }
                is UiState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = TrRoseBg,
                        border = BorderStroke(1.dp, Color(0xFFFECDD3))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = historyState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = TrRose,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onRetry),
                                shape = RoundedCornerShape(50),
                                color = TrCobalt
                            ) {
                                Text(
                                    text = "Reintentar",
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
                is UiState.Empty -> {
                    TransferEmptyHistoryBox("Aún no realizas transferencias entre tus cuentas.")
                }
                is UiState.Success -> {
                    if (filteredItems.isEmpty()) {
                        TransferEmptyHistoryBox(
                            if (activeFilter == TransferHistoryFilter.VOIDED) {
                                "No tienes transferencias anuladas."
                            } else {
                                "No hay transferencias confirmadas en este filtro."
                            }
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            filteredItems.forEach { item ->
                                TransferHistoryRow(
                                    item = item,
                                    amountsVisible = amountsVisible,
                                    onClick = { onSelectTransfer(item) }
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
private fun TransferEmptyHistoryBox(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = TrSoftSurface,
        border = BorderStroke(1.dp, TrSoftBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TrIceBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    tint = TrCobalt,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = TrInkMuted,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TransferHistoryRow(
    item: TransferItem,
    amountsVisible: Boolean,
    onClick: () -> Unit
) {
    val isVoided = item.status == "VOIDED"
    val isFx = item.sourceCurrency != item.destinationCurrency
    val srcAmountText = if (amountsVisible) {
        CurrencyFormatter.format(item.sourceAmount, item.sourceCurrency)
    } else {
        "${CurrencyFormatter.symbolFor(item.sourceCurrency)} ••••"
    }
    val dstAmountText = if (amountsVisible) {
        CurrencyFormatter.format(item.destinationAmount, item.destinationCurrency)
    } else {
        "${CurrencyFormatter.symbolFor(item.destinationCurrency)} ••••"
    }

    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = TrSoftSurface,
        border = BorderStroke(1.dp, if (isVoided) Color(0xFFE2E8F0) else TrSoftBorder)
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
                    .background(if (isVoided) Color(0xFFF1F5F9) else TrIceBg)
                    .border(
                        1.dp,
                        if (isVoided) Color(0xFFE2E8F0) else TrIceBorder,
                        RoundedCornerShape(13.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFx) Icons.Rounded.CurrencyExchange else Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    tint = if (isVoided) Color(0xFF94A3B8) else TrCobalt,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.sourceAccountName} → ${item.destinationAccountName}",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isVoided) Color(0xFF94A3B8) else TrInkTitle,
                    textDecoration = if (isVoided) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isVoided) {
                        Surface(shape = RoundedCornerShape(50), color = TrRoseBg) {
                            Text(
                                text = "Anulada",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TrRose,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                            )
                        }
                    } else if (isFx) {
                        Surface(shape = RoundedCornerShape(50), color = Color.White, border = BorderStroke(0.8.dp, TrIceBorder)) {
                            Text(
                                text = "TC ${item.exchangeRate.stripTrailingZeros().toPlainString()}",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TrCobalt,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                    Text(
                        text = item.description?.takeIf { it.isNotBlank() }
                            ?: DateTimeUtils.formatInstantCompact(item.transferDate),
                        fontSize = 11.sp,
                        color = TrInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = srcAmountText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                        textDecoration = if (isVoided) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (isVoided) Color(0xFF94A3B8) else TrCobalt,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isFx) "→ $dstAmountText" else DateTimeUtils.formatInstantCompact(item.transferDate),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (isFx) FontWeight.Bold else FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isFx && !isVoided) TrEmerald else Color(0xFF7B8CA8),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AccountPickerSheetContent(
    title: String,
    subtitle: String,
    accounts: List<Account>,
    selectedId: Long?,
    oppositeId: Long?,
    amountsVisible: Boolean,
    onSelect: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TrInkTitle
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TrInkMuted
        )
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height((accounts.size * 76).coerceIn(100, 380).dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(accounts, key = { it.id }) { acc ->
                val isSelected = acc.id == selectedId
                val isOpposite = acc.id == oppositeId
                val style = resolveWalletBankStyle(acc)
                val balanceText = if (amountsVisible) {
                    CurrencyFormatter.format(acc.currentBalance, acc.currency)
                } else {
                    "${CurrencyFormatter.symbolFor(acc.currency)} ••••"
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onSelect(acc.id) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) TrIceBg else TrSoftSurface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) TrCobalt else TrSoftBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Brush.linearGradient(style.gradientColors)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = transferAccountIcon(acc.accountType),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = acc.name,
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TrInkTitle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isOpposite) {
                                    Surface(shape = RoundedCornerShape(50), color = Color.White, border = BorderStroke(0.8.dp, TrSoftBorder)) {
                                        Text(
                                            text = "Otra punta",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TrInkMuted,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${style.brandTitle} · ${acc.currency}",
                                fontSize = 11.sp,
                                color = TrInkMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = balanceText,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = TrInkTitle
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Seleccionada",
                                    tint = TrCobalt,
                                    modifier = Modifier.size(16.dp)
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
private fun TransferReceiptSheetContent(
    transfer: TransferItem,
    amountsVisible: Boolean,
    onVoid: (String) -> Unit,
    onClose: () -> Unit
) {
    val isVoided = transfer.status == "VOIDED"
    val isFx = transfer.sourceCurrency != transfer.destinationCurrency
    var confirmingVoid by remember { mutableStateOf(false) }
    var voidReason by remember { mutableStateOf("") }

    val srcText = if (amountsVisible) {
        CurrencyFormatter.format(transfer.sourceAmount, transfer.sourceCurrency)
    } else "${CurrencyFormatter.symbolFor(transfer.sourceCurrency)} ••••"
    val dstText = if (amountsVisible) {
        CurrencyFormatter.format(transfer.destinationAmount, transfer.destinationCurrency)
    } else "${CurrencyFormatter.symbolFor(transfer.destinationCurrency)} ••••"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 22.dp, vertical = 10.dp)
    ) {
        // Cabecera de comprobante digital
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "COMPROBANTE DE TRANSFERENCIA",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = TrAzure
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = srcText,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isVoided) Color(0xFF94A3B8) else TrInkTitle
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isVoided) TrRoseBg else TrEmeraldBg
            ) {
                Text(
                    text = if (isVoided) "Anulada" else "Confirmada",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isVoided) TrRose else TrEmerald,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = TrSoftSurface,
            border = BorderStroke(1.dp, TrSoftBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReceiptMetaRow("Cuenta origen", transfer.sourceAccountName)
                ReceiptMetaRow("Cuenta destino", transfer.destinationAccountName)
                if (isFx) {
                    ReceiptMetaRow("Acreditado en destino", dstText, valueColor = TrEmerald)
                    ReceiptMetaRow(
                        "Tipo de cambio",
                        "1 ${transfer.sourceCurrency} = ${transfer.exchangeRate.stripTrailingZeros().toPlainString()} ${transfer.destinationCurrency}"
                    )
                }
                ReceiptMetaRow("Fecha y hora", DateTimeUtils.formatInstant(transfer.transferDate))
                if (!transfer.description.isNullOrBlank()) {
                    ReceiptMetaRow("Concepto", transfer.description)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!isVoided) {
            if (!confirmingVoid) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { confirmingVoid = true },
                        shape = RoundedCornerShape(50),
                        color = TrRoseBg,
                        border = BorderStroke(1.dp, Color(0xFFFECDD3))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = TrRose,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Anular envío",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TrRose
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(TrMidnightDeep, TrCobalt, TrAzure)))
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cerrar",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            } else {
                Text(
                    text = "Confirmar anulación (se revertirán ambos saldos)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TrRose
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = voidReason,
                    onValueChange = { voidReason = it },
                    placeholder = { Text("Motivo opcional (ej. monto incorrecto)", color = Color(0xFF8FA0BE)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = TrSoftSurface,
                        focusedBorderColor = TrRose,
                        unfocusedBorderColor = Color(0xFFFECDD3)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { confirmingVoid = false },
                        shape = RoundedCornerShape(50),
                        color = TrSoftSurface,
                        border = BorderStroke(1.dp, TrSoftBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Cancelar",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TrInkTitle
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(50))
                            .background(TrRose)
                            .clickable { onVoid(voidReason.trim()) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sí, anular",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(TrMidnightDeep, TrCobalt, TrAzure)))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Cerrar",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun ReceiptMetaRow(
    label: String,
    value: String,
    valueColor: Color = TrInkTitle
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = TrInkMuted,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

private fun transferAccountIcon(type: String?): ImageVector = when (type) {
    "BANK" -> Icons.Rounded.AccountBalance
    "SAVINGS" -> Icons.Rounded.Savings
    "CHECKING" -> Icons.Rounded.CreditCard
    "DIGITAL_WALLET" -> Icons.Rounded.Smartphone
    "CASH" -> Icons.Rounded.Payments
    else -> Icons.Rounded.AccountBalanceWallet
}
