package com.finanza.presentation.transactions

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.common.DateTimeUtils
import com.finanza.core.common.UiState
import com.finanza.core.designsystem.components.FinanzaEmptyState
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaFilterChipsRow
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.components.FinanzaTextField
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.TransactionItem
import com.finanza.presentation.dashboard.parseSafeColor
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

// ============================================================================
// 1. REGISTRO RÁPIDO (INGRESO / GASTO) — ESTILO NEO-BANCO MIDNIGHT GLASS
// ============================================================================

@Composable
fun QuickRegisterScreen(
    onBack: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    initialReceiptUri: Uri? = null,
    onInitialReceiptConsumed: () -> Unit = {},
    viewModel: TransactionsViewModel = hiltViewModel()
) {
    val state by viewModel.quickState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var hasClosed by remember { mutableStateOf(false) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> viewModel.setReceiptUri(uri) }

    val ocrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.scanReceiptImage(context, uri)
        }
    }

    LaunchedEffect(initialReceiptUri, state.isLoadingCatalogs) {
        if (initialReceiptUri != null && !state.isLoadingCatalogs) {
            viewModel.scanReceiptImage(context, initialReceiptUri)
            onInitialReceiptConsumed()
        }
    }

    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = false
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            when (eff) {
                is TransactionEffect.ShowMessage -> onShowMessage(eff.message)
                TransactionEffect.SavedAndClose -> {
                    if (!hasClosed) {
                        hasClosed = true
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        onBack()
                    }
                }
            }
        }
    }

    val selectedAccount = state.accounts.firstOrNull { it.id == state.selectedAccountId }
    val currencySymbol = CurrencyFormatter.symbolFor(selectedAccount?.currency ?: "PEN")
    val isExpense = state.kind == "EXPENSE"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF02113B))
                .statusBarsPadding()
        )

        // Hero compacto Midnight Glass con selector Gasto/Ingreso y monto grande
        QuickRegisterMidnightHero(
            isExpense = isExpense,
            amount = state.amount,
            currencySymbol = currencySymbol,
            onBack = onBack,
            onKindChange = viewModel::setKind,
            onAmountChange = viewModel::setAmount
        )

        if (state.isLoadingCatalogs && state.accounts.isEmpty()) {
            FinanzaLoadingState("Preparando cuentas y categorías...")
            return
        }

        if (state.accounts.isEmpty()) {
            FinanzaEmptyState(
                title = "Necesitas una cuenta",
                subtitle = "Crea primero una cuenta financiera (Efectivo, BCP, Yape, etc.) para registrar tus movimientos.",
                actionText = "Crear cuenta",
                onAction = onCreateAccountClick
            )
            return
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Tarjeta inteligente OCR: leer captura de Yape / Plin / BCP / boleta en 1 toque
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(enabled = !state.isScanningReceipt) { ocrPicker.launch("image/*") },
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFEEF5FF),
                border = BorderStroke(1.dp, Color(0xFFBFD7FF))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6)))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isScanningReceipt) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.isScanningReceipt) "Leyendo captura..." else "Escanear captura Yape / Plin / Boleta",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF061B4E)
                        )
                        Text(
                            text = state.ocrBannerMessage ?: "Detecta monto, comercio y categoría automáticamente",
                            fontSize = 11.5.sp,
                            color = if (state.ocrBannerMessage != null) Color(0xFF059669) else Color(0xFF52668A),
                            fontWeight = if (state.ocrBannerMessage != null) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 2
                        )
                    }
                    if (state.ocrBannerMessage != null) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            val cardShape = RoundedCornerShape(26.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 8.dp,
                        shape = cardShape,
                        ambientColor = Color(0xFF03236B).copy(alpha = 0.08f),
                        spotColor = Color(0xFF03236B).copy(alpha = 0.11f)
                    ),
                shape = cardShape,
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE3ECFA))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FinanzaTextField(
                        value = state.description,
                        onValueChange = viewModel::setDescription,
                        label = "Descripción",
                        placeholder = if (isExpense) "Ej. Almuerzo, Uber, Supermercado" else "Ej. Sueldo quincena, Proyecto"
                    )

                    QuickFormLabel("Cuenta")
                    FinanzaFilterChipsRow(
                        options = state.accounts.map { it.id to "${it.name} (${it.currency})" },
                        selected = state.selectedAccountId ?: -1L,
                        onSelect = viewModel::selectAccount
                    )

                    QuickFormLabel("Categoría")
                    FinanzaFilterChipsRow(
                        options = state.visibleCategories.map { it.id to it.name },
                        selected = state.selectedCategoryId ?: -1L,
                        onSelect = viewModel::selectCategory
                    )

                    if (state.paymentMethods.isNotEmpty()) {
                        QuickFormLabel("Método de pago")
                        FinanzaFilterChipsRow(
                            options = state.paymentMethods.map { it.id to it.name },
                            selected = state.selectedPaymentMethodId ?: (-1).toShort(),
                            onSelect = viewModel::selectPaymentMethod
                        )
                    }

                    FinanzaTextField(
                        value = state.sourceOrMerchant,
                        onValueChange = viewModel::setSourceOrMerchant,
                        label = if (isExpense) "Comercio / lugar (opcional)" else "Fuente de ingreso (opcional)"
                    )

                    FinanzaTextField(
                        value = state.notes,
                        onValueChange = viewModel::setNotes,
                        label = "Observaciones (opcional)",
                        singleLine = false
                    )

                    // Botón moderno para adjuntar comprobante
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { receiptPicker.launch("*/*") },
                        shape = RoundedCornerShape(16.dp),
                        color = if (state.receiptUri != null) Color(0xFFE6F9F0) else Color(0xFFF4F8FF),
                        border = BorderStroke(
                            1.dp,
                            if (state.receiptUri != null) Color(0xFFA7F3D0) else Color(0xFFDCE7FA)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (state.receiptUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.AttachFile,
                                contentDescription = null,
                                tint = if (state.receiptUri != null) Color(0xFF059669) else Color(0xFF0047BA),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.receiptUri != null) "Comprobante adjunto listo" else "Adjuntar comprobante (opcional)",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.receiptUri != null) Color(0xFF059669) else Color(0xFF03236B)
                            )
                        }
                    }

                    if (!state.errorMessage.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFFF0F3),
                            border = BorderStroke(1.dp, Color(0xFFFECDD3))
                        ) {
                            Text(
                                text = state.errorMessage!!,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFE11D48),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    MovementsMidnightButton(
                        text = if (isExpense) "Registrar gasto" else "Registrar ingreso",
                        loading = state.isSubmitting || hasClosed,
                        enabled = !state.isSubmitting && !hasClosed,
                        onClick = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            viewModel.submitQuickTransaction()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickRegisterMidnightHero(
    isExpense: Boolean,
    amount: String,
    currencySymbol: String,
    onBack: () -> Unit,
    onKindChange: (String) -> Unit,
    onAmountChange: (String) -> Unit
) {
    val heroShape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = heroShape,
                ambientColor = Color(0xFF02113B).copy(alpha = 0.25f),
                spotColor = Color(0xFF02113B).copy(alpha = 0.30f)
            )
            .clip(heroShape)
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF02113B),
                        0.48f to Color(0xFF03236B),
                        0.85f to Color(0xFF0047BA),
                        1.00f to Color(0xFF1F74E6)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF4CA2FF).copy(alpha = 0.32f), Color.Transparent),
                    center = Offset(size.width * 0.50f, size.height * 0.94f),
                    radius = size.width * 0.70f
                ),
                radius = size.width * 0.70f,
                center = Offset(size.width * 0.50f, size.height * 0.94f)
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
                    color = Color.White.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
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
                    text = "Registro rápido",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.size(40.dp))
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interruptor translúcido Gasto / Ingreso
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        Triple("Gasto", isExpense, Color(0xFFF43F5E)) to "EXPENSE",
                        Triple("Ingreso", !isExpense, Color(0xFF10B981)) to "INCOME"
                    ).forEach { (cfg, code) ->
                        val (label, active, activeBg) = cfg
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(if (active) activeBg else Color.Transparent)
                                .clickable { onKindChange(code) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (isExpense) "Monto del gasto" else "Monto del ingreso",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.72f),
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = currencySymbol,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(contentAlignment = Alignment.Center) {
                    if (amount.isEmpty()) {
                        Text(
                            text = "0.00",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White.copy(alpha = 0.34f),
                            letterSpacing = (-1.0).sp
                        )
                    }
                    BasicTextField(
                        value = amount,
                        onValueChange = onAmountChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        cursorBrush = SolidColor(Color.White),
                        textStyle = TextStyle(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            letterSpacing = (-1.0).sp,
                            fontFeatureSettings = "tnum",
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.width(190.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickFormLabel(text: String) {
    Text(
        text = text,
        fontFamily = FinanzaDisplayFontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF061B4E)
    )
}

// ============================================================================
// 2. MOVIMIENTOS (HISTORIAL FINANCIERO) — LEDGER NEO-BANCO MODERNO
// ============================================================================

private data class DayMovementGroup(
    val date: LocalDate?,
    val headerLabel: String,
    val items: List<TransactionItem>,
    val netAmount: BigDecimal,
    val currency: String
)

@Composable
fun MovementsScreen(
    onQuickRegister: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    viewModel: TransactionsViewModel = hiltViewModel()
) {
    val state by viewModel.movementsState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors

    var balanceVisible by rememberSaveable { mutableStateOf(true) }
    var voidTarget by remember { mutableStateOf<TransactionItem?>(null) }

    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = false
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            if (eff is TransactionEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    state.selectedDetail?.let { tx ->
        MovementDetailBottomSheet(
            tx = tx,
            balanceVisible = balanceVisible,
            onDismiss = { viewModel.openDetail(null) },
            onRequestVoid = {
                voidTarget = tx
                viewModel.openDetail(null)
            }
        )
    }

    voidTarget?.let { target ->
        VoidMovementBottomSheet(
            tx = target,
            onDismiss = { voidTarget = null },
            onConfirmVoid = { reason ->
                voidTarget = null
                viewModel.voidTransaction(target.id, reason)
            }
        )
    }

    val loadedItems = (state.contentState as? UiState.Success)?.data.orEmpty()
    val baseCurrency = loadedItems.firstOrNull()?.currency ?: "PEN"
    val confirmedItems = remember(loadedItems) { loadedItems.filter { it.status == "CONFIRMED" } }
    val totalInflow = remember(confirmedItems) {
        confirmedItems
            .filter { it.balanceSign > 0 && !it.typeCode.startsWith("TRANSFER") }
            .fold(BigDecimal.ZERO) { acc, tx -> acc.add(tx.baseAmount) }
    }
    val totalOutflow = remember(confirmedItems) {
        confirmedItems
            .filter { it.balanceSign < 0 && !it.typeCode.startsWith("TRANSFER") }
            .fold(BigDecimal.ZERO) { acc, tx -> acc.add(tx.baseAmount) }
    }

    val groupedByDay = remember(loadedItems, baseCurrency) {
        loadedItems
            .groupBy { DateTimeUtils.extractLocalDate(it.transactionDate) }
            .entries
            .map { (localDate, txs) ->
                val dayNet = txs
                    .filter { it.status == "CONFIRMED" && !it.typeCode.startsWith("TRANSFER") }
                    .fold(BigDecimal.ZERO) { acc, tx ->
                        if (tx.balanceSign > 0) acc.add(tx.baseAmount) else acc.subtract(tx.baseAmount)
                    }
                val label = localDate?.let { DateTimeUtils.formatDayGroupHeader(it) } ?: "Otros movimientos"
                DayMovementGroup(
                    date = localDate,
                    headerLabel = label,
                    items = txs,
                    netAmount = dayNet,
                    currency = txs.firstOrNull()?.currency ?: baseCurrency
                )
            }
    }

    val hasActiveFilter = state.searchQuery.isNotBlank() ||
        state.selectedTypeFilter != null ||
        state.selectedStatusFilter != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Barra de estado continua en Azul Medianoche
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF02113B))
                .statusBarsPadding()
        )

        // Hero Midnight Glass con buscador translúcido integrado y resumen Entradas / Salidas
        MovementsMidnightHeroHeader(
            searchQuery = state.searchQuery,
            totalInflow = totalInflow,
            totalOutflow = totalOutflow,
            currency = baseCurrency,
            balanceVisible = balanceVisible,
            onSearchChange = viewModel::onSearchQueryChanged,
            onToggleVisibility = { balanceVisible = !balanceVisible },
            onQuickRegister = onQuickRegister
        )

        // Cinta compacta de filtros por tipo (una sola fila limpia)
        Spacer(modifier = Modifier.height(12.dp))
        MovementTypeFilterRow(
            selected = state.selectedTypeFilter,
            onSelect = viewModel::selectTypeFilter
        )

        // Franja de conteo + selector compacto de estado (Todos / Confirmados / Anulados)
        MovementStatusToolbar(
            count = loadedItems.size,
            selectedStatus = state.selectedStatusFilter,
            hasActiveFilter = hasActiveFilter,
            onSelectStatus = viewModel::selectStatusFilter,
            onClearAll = {
                if (state.searchQuery.isNotBlank()) viewModel.onSearchQueryChanged("")
                if (state.selectedTypeFilter != null) viewModel.selectTypeFilter(null)
                if (state.selectedStatusFilter != null) viewModel.selectStatusFilter(null)
            },
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
        )

        when (val content = state.contentState) {
            is UiState.Loading -> FinanzaLoadingState("Cargando historial de movimientos...")
            is UiState.Error -> FinanzaErrorState(
                message = content.message,
                onRetry = { viewModel.loadMovements(true) }
            )
            is UiState.Empty -> {
                MovementsEmptyCard(
                    hasActiveFilter = hasActiveFilter,
                    onQuickRegister = onQuickRegister,
                    onClearFilters = {
                        if (state.searchQuery.isNotBlank()) viewModel.onSearchQueryChanged("")
                        if (state.selectedTypeFilter != null) viewModel.selectTypeFilter(null)
                        if (state.selectedStatusFilter != null) viewModel.selectStatusFilter(null)
                    },
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
            is UiState.Success -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(
                        items = groupedByDay,
                        key = { it.date?.toString() ?: it.headerLabel }
                    ) { group ->
                        DayLedgerSection(
                            group = group,
                            balanceVisible = balanceVisible,
                            onSelectTx = { viewModel.openDetail(it) }
                        )
                    }

                    if (state.hasNext) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = !state.isLoadingMore) {
                                        viewModel.loadMovements(reset = false)
                                    },
                                shape = RoundedCornerShape(50),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 13.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (state.isLoadingMore) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = Color(0xFF0047BA),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text(
                                            text = "Cargar más movimientos",
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF03236B)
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
}

@Composable
private fun MovementsMidnightHeroHeader(
    searchQuery: String,
    totalInflow: BigDecimal,
    totalOutflow: BigDecimal,
    currency: String,
    balanceVisible: Boolean,
    onSearchChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onQuickRegister: () -> Unit
) {
    val heroShape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)
    val totalFlow = totalInflow.add(totalOutflow)
    val inflowShare = if (totalFlow > BigDecimal.ZERO) {
        totalInflow.divide(totalFlow, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    } else {
        0.5f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = heroShape,
                ambientColor = Color(0xFF02113B).copy(alpha = 0.26f),
                spotColor = Color(0xFF02113B).copy(alpha = 0.32f)
            )
            .clip(heroShape)
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF02113B),
                        0.46f to Color(0xFF03236B),
                        0.84f to Color(0xFF0047BA),
                        1.00f to Color(0xFF1F74E6)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF4CA2FF).copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(size.width * 0.50f, size.height * 0.96f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.50f, size.height * 0.96f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Encabezado: Título editorial + Ojo privacidad + Botón (+)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LIBRO DE OPERACIONES",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = Color(0xFF93C5FD)
                    )
                    Text(
                        text = "Movimientos",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp,
                        color = Color.White
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleVisibility),
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.13f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (balanceVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (balanceVisible) "Ocultar montos" else "Mostrar montos",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onQuickRegister),
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Registrar movimiento",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }

            // Barra de búsqueda Glass integrada directamente en el Hero
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Buscar descripción, comercio o categoría...",
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.62f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            cursorBrush = SolidColor(Color.White),
                            textStyle = TextStyle(
                                fontSize = 13.5.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.20f))
                                .clickable { onSearchChange("") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Limpiar búsqueda",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            // Tarjetas duales translúcidas Entradas / Salidas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MovementHeroStatTile(
                    label = "Entradas",
                    amountFormatted = if (balanceVisible) {
                        CurrencyFormatter.format(totalInflow, currency)
                    } else {
                        "${CurrencyFormatter.symbolFor(currency)} ••••"
                    },
                    dotColor = Color(0xFF34D399),
                    valueColor = Color(0xFF6EE7B7),
                    balanceVisible = balanceVisible,
                    modifier = Modifier.weight(1f)
                )
                MovementHeroStatTile(
                    label = "Salidas",
                    amountFormatted = if (balanceVisible) {
                        CurrencyFormatter.format(totalOutflow, currency)
                    } else {
                        "${CurrencyFormatter.symbolFor(currency)} ••••"
                    },
                    dotColor = Color(0xFFFB7185),
                    valueColor = Color(0xFFFDA4AF),
                    balanceVisible = balanceVisible,
                    modifier = Modifier.weight(1f)
                )
            }

            if (totalFlow > BigDecimal.ZERO) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (totalInflow > BigDecimal.ZERO) {
                        Box(
                            modifier = Modifier
                                .weight(inflowShare.coerceAtLeast(0.05f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF6EE7B7), Color(0xFF34D399))))
                        )
                    }
                    if (totalOutflow > BigDecimal.ZERO) {
                        Box(
                            modifier = Modifier
                                .weight((1f - inflowShare).coerceAtLeast(0.05f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(Color(0xFFFB7185), Color(0xFFF43F5E))))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MovementHeroStatTile(
    label: String,
    amountFormatted: String,
    dotColor: Color,
    valueColor: Color,
    balanceVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val annotated = remember(amountFormatted, valueColor, balanceVisible) {
        buildTwoToneTxAmount(amountFormatted, valueColor, 0.56f, balanceVisible)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.17f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.78f),
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = annotated,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MovementTypeFilterRow(
    selected: String?,
    onSelect: (String?) -> Unit
) {
    val options = listOf(
        null to "Todos",
        "EXPENSE" to "Gastos",
        "INCOME" to "Ingresos",
        "TRANSFER" to "Transferencias",
        "SAVINGS" to "Ahorros",
        "REVERSAL" to "Reversiones"
    )

    LazyRow(
        contentPadding = PaddingValues(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(options) { (key, label) ->
            val active = selected == key
            Surface(
                modifier = Modifier
                    .then(
                        if (active) {
                            Modifier.shadow(
                                elevation = 5.dp,
                                shape = RoundedCornerShape(50),
                                ambientColor = Color(0xFF0047BA).copy(alpha = 0.24f),
                                spotColor = Color(0xFF0047BA).copy(alpha = 0.26f)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelect(key) },
                shape = RoundedCornerShape(50),
                color = if (active) Color.Transparent else Color.White,
                border = if (active) null else BorderStroke(1.dp, Color(0xFFE3ECFA))
            ) {
                Box(
                    modifier = Modifier
                        .then(
                            if (active) {
                                Modifier.background(
                                    Brush.horizontalGradient(listOf(Color(0xFF02113B), Color(0xFF0047BA)))
                                )
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (active) Color.White else Color(0xFF475569)
                    )
                }
            }
        }
    }
}

@Composable
private fun MovementStatusToolbar(
    count: Int,
    selectedStatus: String?,
    hasActiveFilter: Boolean,
    onSelectStatus: (String?) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val statusLabel = when (selectedStatus) {
        "CONFIRMED" -> "Confirmados"
        "VOIDED" -> "Anulados"
        else -> "Todos los estados"
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (count == 1) "1 operación" else "$count operaciones",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF061B4E)
            )
            if (hasActiveFilter) {
                Text(
                    text = "Limpiar",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1F74E6),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onClearAll)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Box {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { expanded = true },
                shape = RoundedCornerShape(50),
                color = if (selectedStatus != null) Color(0xFFEEF4FF) else Color.White,
                border = BorderStroke(
                    1.dp,
                    if (selectedStatus != null) Color(0xFF1F74E6).copy(alpha = 0.40f) else Color(0xFFDCE7FA)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusLabel,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedStatus != null) Color(0xFF0047BA) else colors.textSecondary
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Filtrar por estado",
                        tint = if (selectedStatus != null) Color(0xFF0047BA) else colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = Color.White
            ) {
                listOf(
                    null to "Todos los estados",
                    "CONFIRMED" to "Confirmados",
                    "VOIDED" to "Anulados"
                ).forEach { (code, lbl) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = lbl,
                                fontWeight = if (selectedStatus == code) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedStatus == code) Color(0xFF0047BA) else Color(0xFF061B4E)
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelectStatus(code)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DayLedgerSection(
    group: DayMovementGroup,
    balanceVisible: Boolean,
    onSelectTx: (TransactionItem) -> Unit
) {
    val cardShape = RoundedCornerShape(24.dp)
    val netSign = group.netAmount.signum()
    val dayNetText = if (!balanceVisible) {
        if (netSign != 0) "••••" else null
    } else if (netSign != 0) {
        CurrencyFormatter.format(group.netAmount, group.currency, showSign = true)
    } else {
        null
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Cabecera cronológica del día + balance neto del día
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = group.headerLabel.uppercase(),
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = Color(0xFF64748B)
            )
            if (dayNetText != null) {
                Text(
                    text = dayNetText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (netSign > 0) Color(0xFF059669) else Color(0xFFE11D48)
                )
            }
        }

        // Tarjeta Bento blanca agrupando todos los movimientos de ese día
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 7.dp,
                    shape = cardShape,
                    ambientColor = Color(0xFF03236B).copy(alpha = 0.07f),
                    spotColor = Color(0xFF03236B).copy(alpha = 0.10f)
                ),
            shape = cardShape,
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE3ECFA))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                group.items.forEachIndexed { idx, tx ->
                    ModernMovementLedgerRow(
                        tx = tx,
                        balanceVisible = balanceVisible,
                        onClick = { onSelectTx(tx) }
                    )
                    if (idx < group.items.lastIndex) {
                        HorizontalDivider(
                            color = Color(0xFFEEF3FB),
                            modifier = Modifier.padding(start = 70.dp, end = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class TxVisualStyle(
    val icon: ImageVector,
    val iconBg: Color,
    val iconTint: Color,
    val amountColor: Color
)

private fun resolveTxVisualStyle(tx: TransactionItem): TxVisualStyle {
    val isVoided = tx.status == "VOIDED"
    return when {
        isVoided -> TxVisualStyle(
            icon = Icons.Rounded.Block,
            iconBg = Color(0xFFF1F5F9),
            iconTint = Color(0xFF64748B),
            amountColor = Color(0xFF94A3B8)
        )
        tx.typeCode.startsWith("TRANSFER") -> TxVisualStyle(
            icon = Icons.Rounded.SwapHoriz,
            iconBg = Color(0xFFE8F1FF),
            iconTint = Color(0xFF0047BA),
            amountColor = Color(0xFF0047BA)
        )
        tx.typeCode.startsWith("SAVINGS") -> TxVisualStyle(
            icon = Icons.Rounded.Savings,
            iconBg = Color(0xFFF3E8FF),
            iconTint = Color(0xFF7C3AED),
            amountColor = Color(0xFF7C3AED)
        )
        tx.typeCode.startsWith("REVERSAL") -> TxVisualStyle(
            icon = Icons.Rounded.Replay,
            iconBg = Color(0xFFFEF3C7),
            iconTint = Color(0xFFD97706),
            amountColor = Color(0xFFD97706)
        )
        tx.balanceSign > 0 -> TxVisualStyle(
            icon = Icons.Rounded.ArrowDownward,
            iconBg = Color(0xFFE6F9F0),
            iconTint = Color(0xFF059669),
            amountColor = Color(0xFF059669)
        )
        else -> TxVisualStyle(
            icon = Icons.Rounded.ArrowUpward,
            iconBg = Color(0xFFFFF0F3),
            iconTint = Color(0xFFE11D48),
            amountColor = Color(0xFF061B4E)
        )
    }
}

@Composable
private fun ModernMovementLedgerRow(
    tx: TransactionItem,
    balanceVisible: Boolean,
    onClick: () -> Unit
) {
    val colors = FinanzaTheme.colors
    val isVoided = tx.status == "VOIDED"
    val style = remember(tx.status, tx.typeCode, tx.balanceSign) { resolveTxVisualStyle(tx) }
    val timeText = remember(tx.transactionDate) { DateTimeUtils.formatTimeOnly(tx.transactionDate) }
    val amountText = if (balanceVisible) {
        CurrencyFormatter.formatSigned(tx.amount, tx.balanceSign, tx.currency)
    } else {
        "${CurrencyFormatter.symbolFor(tx.currency)} ••••"
    }
    val amountAnnotated = remember(amountText, style.amountColor, balanceVisible) {
        buildTwoToneTxAmount(amountText, style.amountColor, 0.48f, balanceVisible)
    }
    val categoryAccent = remember(tx.categoryColorHex) {
        parseSafeColor(tx.categoryColorHex, Color(0xFF1F74E6))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .alpha(if (isVoided) 0.72f else 1f)
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Medallón direccional / por tipo
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(style.iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = style.iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = tx.description,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isVoided) Color(0xFF64748B) else Color(0xFF061B4E),
                    textDecoration = if (isVoided) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (tx.hasReceipt) {
                    Icon(
                        imageVector = Icons.Rounded.AttachFile,
                        contentDescription = "Tiene comprobante",
                        tint = Color(0xFF1F74E6),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val tagLabel = tx.categoryName ?: tx.typeName
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isVoided) Color(0xFFF1F5F9) else categoryAccent.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = if (isVoided) "Anulado" else tagLabel,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isVoided) Color(0xFF64748B) else categoryAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                    )
                }

                val metaText = buildString {
                    append(tx.accountName)
                    if (timeText.isNotBlank()) {
                        append(" · ")
                        append(timeText)
                    }
                }
                Text(
                    text = metaText,
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amountAnnotated,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    fontFeatureSettings = "tnum",
                    textDecoration = if (isVoided) TextDecoration.LineThrough else TextDecoration.None
                ),
                maxLines = 1
            )
            val subCaption = tx.paymentMethodName ?: tx.typeName
            Text(
                text = subCaption,
                fontSize = 10.sp,
                color = colors.textSecondary,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MovementsEmptyCard(
    hasActiveFilter: Boolean,
    onQuickRegister: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = Color(0xFF03236B).copy(alpha = 0.08f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.11f)
            ),
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE3ECFA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(27.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (hasActiveFilter) "Sin resultados" else "Sin movimientos registrados",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF061B4E),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (hasActiveFilter) {
                    "No encontramos operaciones con la búsqueda o filtros activos."
                } else {
                    "Registra tu primer ingreso o gasto para construir tu historial financiero en tiempo real."
                },
                fontSize = 12.5.sp,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(18.dp))
            if (hasActiveFilter) {
                MovementsMidnightButton(
                    text = "Limpiar filtros",
                    onClick = onClearFilters,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                MovementsMidnightButton(
                    text = "Registrar movimiento",
                    icon = Icons.Rounded.Add,
                    onClick = onQuickRegister,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ============================================================================
// 3. BOTTOM SHEETS MODERNOS: COMPROBANTE DIGITAL Y ANULACIÓN
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MovementDetailBottomSheet(
    tx: TransactionItem,
    balanceVisible: Boolean,
    onDismiss: () -> Unit,
    onRequestVoid: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isVoided = tx.status == "VOIDED"
    val canVoid = tx.status == "CONFIRMED" && (tx.typeCode == "INCOME" || tx.typeCode == "EXPENSE")
    val amountText = if (balanceVisible) {
        CurrencyFormatter.formatSigned(tx.amount, tx.balanceSign, tx.currency)
    } else {
        "${CurrencyFormatter.symbolFor(tx.currency)} ••••••"
    }
    val amountColor = when {
        isVoided -> Color.White.copy(alpha = 0.65f)
        tx.balanceSign > 0 -> Color(0xFF6EE7B7)
        else -> Color.White
    }
    val amountAnnotated = remember(amountText, amountColor, balanceVisible) {
        buildTwoToneTxAmount(amountText, amountColor, 0.54f, balanceVisible)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.White,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = Color(0xFFD2DDF2))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cabecera tipo comprobante digital Midnight Glass
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        if (isVoided) {
                            Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF475569)))
                        } else {
                            Brush.linearGradient(listOf(Color(0xFF02113B), Color(0xFF03236B), Color(0xFF0047BA)))
                        }
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isVoided) Color.White.copy(alpha = 0.16f) else Color(0xFF34D399).copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                        ) {
                            Text(
                                text = if (isVoided) "ANULADO" else "${tx.typeName.uppercase()} · CONFIRMADO",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss),
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cerrar",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = amountAnnotated,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 31.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp,
                            fontFeatureSettings = "tnum",
                            textDecoration = if (isVoided) TextDecoration.LineThrough else TextDecoration.None
                        )
                    )

                    Text(
                        text = tx.description,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = DateTimeUtils.formatInstant(tx.transactionDate),
                        fontSize = 11.5.sp,
                        color = Color.White.copy(alpha = 0.76f)
                    )
                }
            }

            // Tarjeta de detalles estructurados
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFF6F9FF),
                border = BorderStroke(1.dp, Color(0xFFE7EFFC))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val rows = buildList {
                        add("Cuenta" to tx.accountName)
                        add("Categoría" to (tx.categoryName ?: "Sin categoría"))
                        add("Método de pago" to (tx.paymentMethodName ?: "No especificado"))
                        add("Referencia" to "#${tx.referenceCode.take(12)}")
                        if (!tx.sourceOrMerchant.isNullOrBlank()) add("Comercio / Fuente" to tx.sourceOrMerchant)
                        if (!tx.notes.isNullOrBlank()) add("Observaciones" to tx.notes)
                        if (!tx.voidReason.isNullOrBlank()) add("Motivo de anulación" to tx.voidReason)
                    }
                    rows.forEachIndexed { idx, (label, value) ->
                        ReceiptDetailRow(label = label, value = value)
                        if (idx < rows.lastIndex) {
                            HorizontalDivider(
                                color = Color(0xFFE7EFFC),
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }

            if (tx.hasReceipt) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFEAF2FF),
                    border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AttachFile,
                            contentDescription = null,
                            tint = Color(0xFF0047BA),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Comprobante adjunto registrado en esta operación",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF03236B)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (canVoid) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onRequestVoid),
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFF0F3),
                        border = BorderStroke(1.dp, Color(0xFFFECDD3))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = null,
                                tint = Color(0xFFE11D48),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Anular",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE11D48)
                            )
                        }
                    }
                }
                MovementsMidnightButton(
                    text = "Listo",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoidMovementBottomSheet(
    tx: TransactionItem,
    onDismiss: () -> Unit,
    onConfirmVoid: (String) -> Unit
) {
    val colors = FinanzaTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var voidReason by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.White,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = Color(0xFFD2DDF2))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "ANULAR MOVIMIENTO",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = Color(0xFFE11D48)
            )
            Text(
                text = "¿Revertir '${tx.description}'?",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF061B4E)
            )
            Text(
                text = "Se registrará un asiento de reversión contable y se actualizará automáticamente el saldo de ${tx.accountName}.",
                fontSize = 12.5.sp,
                color = colors.textSecondary,
                lineHeight = 18.sp
            )

            FinanzaTextField(
                value = voidReason,
                onValueChange = { voidReason = it },
                label = "Motivo de anulación",
                placeholder = "Ej. Cargo duplicado o monto incorrecto"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onDismiss),
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFF2F6FE),
                    border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cancelar",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF03236B)
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1.2f)
                        .clip(RoundedCornerShape(50))
                        .clickable { onConfirmVoid(voidReason) },
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFE11D48)
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Confirmar anulación",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ReceiptDetailRow(label: String, value: String) {
    val colors = FinanzaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = colors.textSecondary,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = value,
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 12.5.sp,
            color = Color(0xFF061B4E),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun MovementsMidnightButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = modifier
            .shadow(
                elevation = if (enabled) 7.dp else 0.dp,
                shape = shape,
                ambientColor = Color(0xFF0047BA).copy(alpha = 0.24f),
                spotColor = Color(0xFF0047BA).copy(alpha = 0.28f)
            )
            .clip(shape)
            .clickable(enabled = enabled && !loading, onClick = onClick),
        shape = shape,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        if (enabled) {
                            listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6))
                        } else {
                            listOf(Color(0xFF94A3B8), Color(0xFF94A3B8))
                        }
                    )
                )
                .padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(17.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = text,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

private fun buildTwoToneTxAmount(
    formatted: String,
    primaryColor: Color,
    decimalAlpha: Float,
    balanceVisible: Boolean
) = buildAnnotatedString {
    val dotIndex = if (balanceVisible) formatted.lastIndexOf('.') else -1
    if (dotIndex > 0) {
        withStyle(SpanStyle(color = primaryColor)) {
            append(formatted.substring(0, dotIndex))
        }
        withStyle(SpanStyle(color = primaryColor.copy(alpha = decimalAlpha))) {
            append(formatted.substring(dotIndex))
        }
    } else {
        withStyle(SpanStyle(color = primaryColor)) {
            append(formatted)
        }
    }
}
