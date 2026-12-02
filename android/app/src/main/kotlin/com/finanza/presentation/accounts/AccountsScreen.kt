package com.finanza.presentation.accounts

import android.app.Activity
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaFilterChipsRow
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.components.FinanzaTextField
import com.finanza.core.designsystem.components.SwipeableBankCardsCarousel
import com.finanza.core.designsystem.components.resolveWalletBankStyle
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.Account
import com.finanza.domain.model.AccountsSummary
import com.finanza.domain.model.TransactionItem
import com.finanza.presentation.dashboard.parseSafeColor
import java.math.BigDecimal
import kotlin.math.roundToInt

private val accountTypeOptions = listOf(
    "BANK" to "Banco",
    "SAVINGS" to "Ahorros",
    "CHECKING" to "Corriente",
    "DIGITAL_WALLET" to "Yape/Plin",
    "CASH" to "Efectivo",
    "OTHER" to "Otra"
)

private val accountColorPalette = listOf(
    "#0047BA", // Azul Cobalto Ejecutivo
    "#059669", // Verde Esmeralda Bancario
    "#7C3AED", // Violeta Billetera
    "#0284C7", // Azul Cielo Digital
    "#334155", // Titanio Grafito
    "#DC2626"  // Carmesí Tarjeta
)

private val quickInstitutionPresets = listOf(
    Triple("BCP", "BANK", "#0047BA"),
    Triple("Interbank", "BANK", "#059669"),
    Triple("BBVA", "BANK", "#0284C7"),
    Triple("Scotiabank", "BANK", "#DC2626"),
    Triple("Yape", "DIGITAL_WALLET", "#7C3AED"),
    Triple("Plin", "DIGITAL_WALLET", "#0284C7"),
    Triple("Efectivo", "CASH", "#059669")
)

private data class AccountTemplateDraft(
    val name: String = "",
    val accountType: String = "BANK",
    val institutionName: String = "",
    val currency: String = "PEN",
    val colorHex: String = "#0047BA"
)

private fun accountTypeLabel(type: String): String =
    accountTypeOptions.firstOrNull { it.first == type }?.second ?: type

private fun accountTypeIcon(type: String): ImageVector = when (type) {
    "BANK" -> Icons.Rounded.AccountBalance
    "SAVINGS" -> Icons.Rounded.Savings
    "CHECKING" -> Icons.Rounded.CreditCard
    "DIGITAL_WALLET" -> Icons.Rounded.Smartphone
    "CASH" -> Icons.Rounded.Payments
    else -> Icons.Rounded.AccountBalanceWallet
}

@Composable
fun AccountsScreen(
    onBack: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    viewModel: AccountsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors

    var formTemplate by remember { mutableStateOf<AccountTemplateDraft?>(null) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var balanceVisible by rememberSaveable { mutableStateOf(true) }
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }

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
            if (eff is AccountsEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    if (formTemplate != null || editingAccount != null) {
        AccountFormBottomSheet(
            existing = editingAccount,
            template = formTemplate,
            isSubmitting = state.isSubmitting,
            onDismiss = {
                formTemplate = null
                editingAccount = null
            },
            onSave = { name, type, inst, curr, initial, allowNeg, colorHex ->
                val current = editingAccount
                if (current == null) {
                    viewModel.createAccount(name, type, inst, curr, initial, allowNeg, colorHex) {
                        formTemplate = null
                    }
                } else {
                    viewModel.updateAccount(current.id, name, type, inst, allowNeg, colorHex) {
                        editingAccount = null
                    }
                }
            }
        )
    }

    state.selectedAccountForMovements?.let { selectedAcc ->
        AccountMovementsBottomSheet(
            account = selectedAcc,
            movements = state.accountMovements,
            balanceVisible = balanceVisible,
            onDismiss = { viewModel.openAccountMovements(null) }
        )
    }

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

        when (val content = state.contentState) {
            is UiState.Loading -> {
                AccountsMidnightHeroHeader(
                    summary = null,
                    balanceVisible = balanceVisible,
                    onToggleVisibility = { balanceVisible = !balanceVisible },
                    onBack = onBack,
                    onCreate = { formTemplate = AccountTemplateDraft() }
                )
                FinanzaLoadingState("Cargando tus cuentas...")
            }

            is UiState.Error -> {
                AccountsMidnightHeroHeader(
                    summary = null,
                    balanceVisible = balanceVisible,
                    onToggleVisibility = { balanceVisible = !balanceVisible },
                    onBack = onBack,
                    onCreate = { formTemplate = AccountTemplateDraft() }
                )
                FinanzaErrorState(content.message, onRetry = viewModel::loadAccounts)
            }

            is UiState.Empty -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        AccountsMidnightHeroHeader(
                            summary = null,
                            balanceVisible = balanceVisible,
                            onToggleVisibility = { balanceVisible = !balanceVisible },
                            onBack = onBack,
                            onCreate = { formTemplate = AccountTemplateDraft() }
                        )
                    }
                    item {
                        AccountsEmptyOnboardingCard(
                            onCreateCustom = { formTemplate = AccountTemplateDraft() },
                            onPickTemplate = { formTemplate = it },
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val summary = content.data
                val activeAccounts = remember(summary.accounts) {
                    summary.accounts.filter { it.status == "ACTIVE" }
                }
                val inactiveCount = summary.accounts.size - activeAccounts.size
                val filteredAccounts = remember(summary.accounts, statusFilter) {
                    val base = when (statusFilter) {
                        "ACTIVE" -> summary.accounts.filter { it.status == "ACTIVE" }
                        "INACTIVE" -> summary.accounts.filter { it.status != "ACTIVE" }
                        else -> summary.accounts
                    }
                    base.sortedWith(
                        compareByDescending<Account> { it.status == "ACTIVE" }
                            .thenByDescending { it.currentBalance }
                    )
                }

                // Peso porcentual por cuenta dentro de la moneda base (para distribución visual profesional)
                val sameBasePositive = remember(activeAccounts, summary.baseCurrency) {
                    activeAccounts.filter {
                        it.currency.equals(summary.baseCurrency, ignoreCase = true) &&
                            it.currentBalance > BigDecimal.ZERO
                    }
                }
                val positiveTotal = remember(sameBasePositive) {
                    sameBasePositive.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.currentBalance) }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Hero ejecutivo Midnight Glass con patrimonio consolidado y desglose por moneda/tipo
                    item {
                        AccountsMidnightHeroHeader(
                            summary = summary,
                            balanceVisible = balanceVisible,
                            onToggleVisibility = { balanceVisible = !balanceVisible },
                            onBack = onBack,
                            onCreate = { formTemplate = AccountTemplateDraft() }
                        )
                    }

                    // 2. Carrusel interactivo de tarjetas bancarias metálicas reales
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "TARJETAS Y BILLETERAS",
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.9.sp,
                                        color = Color(0xFF1F74E6)
                                    )
                                    Text(
                                        text = "Vista rápida por cuenta",
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF061B4E)
                                    )
                                }
                                Text(
                                    text = "Toca para ver movimientos",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary
                                )
                            }

                            SwipeableBankCardsCarousel(
                                accounts = summary.accounts,
                                totalConsolidatedFormatted = if (balanceVisible) {
                                    CurrencyFormatter.format(summary.totalBalanceInBaseCurrency, summary.baseCurrency)
                                } else {
                                    "${CurrencyFormatter.symbolFor(summary.baseCurrency)} ••••••"
                                },
                                baseCurrency = summary.baseCurrency,
                                balanceVisible = balanceVisible,
                                onToggleVisibility = { balanceVisible = !balanceVisible },
                                onSelectAccountMovements = { acc -> viewModel.openAccountMovements(acc) },
                                showConsolidatedBanner = false
                            )
                        }
                    }

                    // 3. Tarjeta Bento de distribución de liquidez (cuando hay 2+ cuentas activas con saldo positivo)
                    if (sameBasePositive.size >= 2 && positiveTotal > BigDecimal.ZERO) {
                        item {
                            AccountsLiquidityDistributionCard(
                                accounts = sameBasePositive.sortedByDescending { it.currentBalance },
                                positiveTotal = positiveTotal,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                    }

                    // 4. Encabezado editorial de listado + barra segmentada (Todas / Activas / Inactivas)
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Detalle de cuentas",
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 16.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF061B4E)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFFEAF2FF)
                                    ) {
                                        Text(
                                            text = filteredAccounts.size.toString(),
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0047BA),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { formTemplate = AccountTemplateDraft() },
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFF2F6FE),
                                    border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = Color(0xFF03236B),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Nueva",
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF03236B)
                                        )
                                    }
                                }
                            }

                            if (inactiveCount > 0) {
                                AccountsSegmentedFilterBar(
                                    selected = statusFilter,
                                    allCount = summary.accounts.size,
                                    activeCount = activeAccounts.size,
                                    inactiveCount = inactiveCount,
                                    onSelect = { statusFilter = it }
                                )
                            }
                        }
                    }

                    // 5. Tarjetas ejecutivas Bento por cuenta
                    if (filteredAccounts.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE3ECFA))
                            ) {
                                Text(
                                    text = "No hay cuentas registradas en este filtro.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredAccounts, key = { it.id }) { acc ->
                            val sharePct = if (
                                acc.status == "ACTIVE" &&
                                acc.currency.equals(summary.baseCurrency, ignoreCase = true) &&
                                acc.currentBalance > BigDecimal.ZERO &&
                                positiveTotal > BigDecimal.ZERO
                            ) {
                                ((acc.currentBalance.toDouble() / positiveTotal.toDouble()) * 100.0)
                                    .roundToInt()
                                    .coerceIn(1, 100)
                            } else {
                                null
                            }

                            ExecutiveAccountCard(
                                account = acc,
                                sharePercent = sharePct,
                                balanceVisible = balanceVisible,
                                onOpenMovements = { viewModel.openAccountMovements(acc) },
                                onEdit = { editingAccount = acc },
                                onToggleStatus = { viewModel.toggleStatus(acc) },
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                    }

                    // 6. Tarjeta inferior limpia para sumar otra cuenta
                    item {
                        AddAnotherAccountCard(
                            onClick = { formTemplate = AccountTemplateDraft() },
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountsMidnightHeroHeader(
    summary: AccountsSummary?,
    balanceVisible: Boolean,
    onToggleVisibility: () -> Unit,
    onBack: () -> Unit,
    onCreate: () -> Unit
) {
    val heroShape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
    val baseCurrency = summary?.baseCurrency ?: "PEN"
    val activeAccounts = remember(summary) {
        summary?.accounts?.filter { it.status == "ACTIVE" }.orEmpty()
    }
    val totalFormatted = if (balanceVisible) {
        CurrencyFormatter.format(summary?.totalBalanceInBaseCurrency ?: BigDecimal.ZERO, baseCurrency)
    } else {
        "${CurrencyFormatter.symbolFor(baseCurrency)} ••••••"
    }
    val totalAnnotated = remember(totalFormatted, balanceVisible) {
        buildTwoToneAccountAmount(totalFormatted, Color.White, 0.48f, balanceVisible)
    }

    // Subtotales por moneda o por categoría (Bancos vs Billeteras/Efectivo)
    val currencyBuckets = remember(activeAccounts) {
        activeAccounts.groupBy { it.currency }.map { (curr, list) ->
            curr to list.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.currentBalance) }
        }
    }
    val bankTypes = setOf("BANK", "SAVINGS", "CHECKING")
    val bankSubtotal = remember(activeAccounts, baseCurrency) {
        activeAccounts
            .filter { it.accountType in bankTypes && it.currency.equals(baseCurrency, ignoreCase = true) }
            .fold(BigDecimal.ZERO) { acc, item -> acc.add(item.currentBalance) }
    }
    val walletCashSubtotal = remember(activeAccounts, baseCurrency) {
        activeAccounts
            .filter { it.accountType !in bankTypes && it.currency.equals(baseCurrency, ignoreCase = true) }
            .fold(BigDecimal.ZERO) { acc, item -> acc.add(item.currentBalance) }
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
                        0.44f to Color(0xFF03236B),
                        0.82f to Color(0xFF0047BA),
                        1.00f to Color(0xFF1F74E6)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF4CA2FF).copy(alpha = 0.36f), Color.Transparent),
                    center = Offset(size.width * 0.50f, size.height * 0.94f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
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
                        .size(42.dp)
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
                    text = "Cuentas financieras",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Surface(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onCreate),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Nueva cuenta",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Patrimonio líquido consolidado",
                    fontSize = 12.5.sp,
                    color = Color.White.copy(alpha = 0.76f),
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f))
                        .clickable(onClick = onToggleVisibility),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (balanceVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (balanceVisible) "Ocultar saldos" else "Mostrar saldos",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = totalAnnotated,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 37.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.1).sp,
                    fontFeatureSettings = "tnum"
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
            ) {
                val currenciesTxt = if (currencyBuckets.size > 1) {
                    currencyBuckets.joinToString(" · ") { it.first }
                } else {
                    "Moneda base: $baseCurrency"
                }
                val activeLabel = if (activeAccounts.size == 1) "1 cuenta activa" else "${activeAccounts.size} cuentas activas"
                Text(
                    text = "$activeLabel • $currenciesTxt",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            if (activeAccounts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                if (currencyBuckets.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        currencyBuckets.take(2).forEach { (curr, amt) ->
                            HeroPortfolioGlassTile(
                                label = "Total en $curr",
                                valueFormatted = if (balanceVisible) {
                                    CurrencyFormatter.format(amt, curr)
                                } else {
                                    "${CurrencyFormatter.symbolFor(curr)} ••••"
                                },
                                dotColor = if (curr == "PEN") Color(0xFF38BDF8) else Color(0xFF34D399),
                                balanceVisible = balanceVisible,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroPortfolioGlassTile(
                            label = "Bancos y ahorros",
                            valueFormatted = if (balanceVisible) {
                                CurrencyFormatter.format(bankSubtotal, baseCurrency)
                            } else {
                                "${CurrencyFormatter.symbolFor(baseCurrency)} ••••"
                            },
                            dotColor = Color(0xFF38BDF8),
                            balanceVisible = balanceVisible,
                            modifier = Modifier.weight(1f)
                        )
                        HeroPortfolioGlassTile(
                            label = "Billeteras y efectivo",
                            valueFormatted = if (balanceVisible) {
                                CurrencyFormatter.format(walletCashSubtotal, baseCurrency)
                            } else {
                                "${CurrencyFormatter.symbolFor(baseCurrency)} ••••"
                            },
                            dotColor = Color(0xFF34D399),
                            balanceVisible = balanceVisible,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPortfolioGlassTile(
    label: String,
    valueFormatted: String,
    dotColor: Color,
    balanceVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val annotated = remember(valueFormatted, balanceVisible) {
        buildTwoToneAccountAmount(valueFormatted, Color.White, 0.56f, balanceVisible)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.17f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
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
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = annotated,
                style = MaterialTheme.typography.titleMedium.copy(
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

@Composable
private fun AccountsLiquidityDistributionCard(
    accounts: List<Account>,
    positiveTotal: BigDecimal,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    val cardShape = RoundedCornerShape(24.dp)
    val topAccounts = remember(accounts) { accounts.take(4) }

    Surface(
        modifier = modifier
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DISTRIBUCIÓN DE LIQUIDEZ",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = Color(0xFF1F74E6)
                )
                Text(
                    text = "${accounts.size} activas con saldo",
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    fontWeight = FontWeight.Medium
                )
            }

            // Barra segmentada proporcional con los colores reales de cada cuenta/banco
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFEAF2FF)),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                topAccounts.forEach { acc ->
                    val share = (acc.currentBalance.toDouble() / positiveTotal.toDouble())
                        .toFloat()
                        .coerceAtLeast(0.05f)
                    val style = resolveWalletBankStyle(acc)
                    Box(
                        modifier = Modifier
                            .weight(share)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(style.gradientColors.take(2)))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                topAccounts.take(3).forEach { acc ->
                    val pct = ((acc.currentBalance.toDouble() / positiveTotal.toDouble()) * 100.0)
                        .roundToInt()
                        .coerceIn(1, 100)
                    val style = resolveWalletBankStyle(acc)
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(style.gradientColors.first())
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${acc.name} · $pct%",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF061B4E),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountsSegmentedFilterBar(
    selected: String,
    allCount: Int,
    activeCount: Int,
    inactiveCount: Int,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        "ALL" to "Todas ($allCount)",
        "ACTIVE" to "Activas ($activeCount)",
        "INACTIVE" to "Pausadas ($inactiveCount)"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(50),
                ambientColor = Color(0xFF03236B).copy(alpha = 0.06f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.09f)
            ),
        shape = RoundedCornerShape(50),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE3ECFA))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { (key, label) ->
                val isActive = selected == key
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (isActive) {
                                Modifier.background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF02113B), Color(0xFF0047BA))
                                    )
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onSelect(key) }
                        .padding(vertical = 9.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isActive) Color.White else Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ExecutiveAccountCard(
    account: Account,
    sharePercent: Int?,
    balanceVisible: Boolean,
    onOpenMovements: () -> Unit,
    onEdit: () -> Unit,
    onToggleStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    val isActive = account.status == "ACTIVE"
    val bankStyle = remember(account) { resolveWalletBankStyle(account) }
    val cardShape = RoundedCornerShape(26.dp)
    val maskedAmount = "${CurrencyFormatter.symbolFor(account.currency)} ••••••"

    val currentFormatted = if (balanceVisible) {
        CurrencyFormatter.format(account.currentBalance, account.currency)
    } else {
        maskedAmount
    }
    val currentAnnotated = remember(currentFormatted, balanceVisible, isActive) {
        buildTwoToneAccountAmount(
            formatted = currentFormatted,
            primaryColor = if (isActive) Color(0xFF061B4E) else Color(0xFF64748B),
            decimalAlpha = 0.42f,
            balanceVisible = balanceVisible
        )
    }

    val delta = remember(account.currentBalance, account.initialBalance) {
        account.currentBalance.subtract(account.initialBalance)
    }
    val deltaSign = delta.signum()
    val deltaFormatted = remember(delta, account.currency, balanceVisible) {
        if (!balanceVisible) {
            if (deltaSign > 0) "↗ ••••" else if (deltaSign < 0) "↘ ••••" else null
        } else if (deltaSign != 0) {
            val prefix = if (deltaSign > 0) "↗ " else "↘ "
            "$prefix${CurrencyFormatter.format(delta, account.currency, showSign = true)}"
        } else {
            null
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isActive) 8.dp else 3.dp,
                shape = cardShape,
                ambientColor = Color(0xFF03236B).copy(alpha = 0.08f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.11f)
            )
            .alpha(if (isActive) 1f else 0.84f)
            .clip(cardShape)
            .clickable(onClick = onOpenMovements),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, if (isActive) Color(0xFFE3ECFA) else Color(0xFFE8EEF7))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // 1. Encabezado con medallón degradado real del banco/billetera + estado + peso %
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .shadow(
                            elevation = if (isActive) 5.dp else 0.dp,
                            shape = RoundedCornerShape(15.dp),
                            ambientColor = bankStyle.gradientColors.first().copy(alpha = 0.25f),
                            spotColor = bankStyle.gradientColors.first().copy(alpha = 0.30f)
                        )
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            if (isActive) {
                                Brush.linearGradient(bankStyle.gradientColors.take(2))
                            } else {
                                Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFFCBD5E1)))
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = accountTypeIcon(account.accountType),
                        contentDescription = null,
                        tint = if (isActive) Color.White else Color(0xFF64748B),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = account.name,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.2).sp,
                            color = if (isActive) Color(0xFF061B4E) else Color(0xFF64748B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isActive) Color(0xFFE6F9F0) else Color(0xFFF1F5F9)
                        ) {
                            Text(
                                text = if (isActive) "Activa" else "Pausada",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 9.5.sp,
                                color = if (isActive) Color(0xFF059669) else Color(0xFF64748B),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    val subtitle = buildString {
                        val inst = account.institutionName?.takeIf { it.isNotBlank() }
                        if (inst != null) {
                            append(inst)
                            append(" · ")
                        }
                        append(accountTypeLabel(account.accountType))
                        append(" · ")
                        append(account.currency)
                    }
                    Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFEEF4FF),
                    border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                ) {
                    Text(
                        text = if (sharePercent != null) "$sharePercent%" else account.currency,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0047BA),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Panel interno analítico de saldo disponible + variación vs saldo inicial
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFF4F8FF),
                border = BorderStroke(1.dp, Color(0xFFE5EEFB))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Saldo disponible",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentAnnotated,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        if (deltaFormatted != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (deltaSign > 0) Color(0xFFE6F9F0) else Color(0xFFFFF0F3)
                            ) {
                                Text(
                                    text = deltaFormatted,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (deltaSign > 0) Color(0xFF059669) else Color(0xFFE11D48),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = if (balanceVisible) {
                                "Inicial: ${CurrencyFormatter.format(account.initialBalance, account.currency)}"
                            } else {
                                "Inicial: ••••"
                            },
                            fontSize = 10.5.sp,
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Medium
                        )
                        if (account.allowNegative) {
                            Text(
                                text = "Sobregiro habilitado",
                                fontSize = 10.sp,
                                color = Color(0xFF1F74E6),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Barra de acciones modernas en píldoras limpias
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AccountsMidnightPillButton(
                    text = "Movimientos",
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    compact = true,
                    onClick = onOpenMovements
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccountsSoftActionPill(
                        text = "Editar",
                        icon = Icons.Rounded.Edit,
                        bgColor = Color(0xFFF2F6FE),
                        borderColor = Color(0xFFDCE7FA),
                        tint = Color(0xFF03236B),
                        onClick = onEdit
                    )
                    AccountsSoftActionPill(
                        text = if (isActive) "Pausar" else "Activar",
                        icon = Icons.Rounded.PowerSettingsNew,
                        bgColor = if (isActive) Color(0xFFF1F5F9) else Color(0xFFE6F9F0),
                        borderColor = if (isActive) Color(0xFFE2E8F0) else Color(0xFFA7F3D0),
                        tint = if (isActive) Color(0xFF475569) else Color(0xFF059669),
                        onClick = onToggleStatus
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountsSoftActionPill(
    text: String,
    icon: ImageVector,
    bgColor: Color,
    borderColor: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AccountsMidnightPillButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(50)
    Surface(
        modifier = modifier
            .shadow(
                elevation = if (enabled) 7.dp else 0.dp,
                shape = pillShape,
                ambientColor = Color(0xFF0047BA).copy(alpha = 0.24f),
                spotColor = Color(0xFF0047BA).copy(alpha = 0.28f)
            )
            .clip(pillShape)
            .clickable(enabled = enabled && !loading, onClick = onClick),
        shape = pillShape,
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
                .padding(
                    horizontal = if (compact) 13.dp else 18.dp,
                    vertical = if (compact) 8.dp else 13.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(if (compact) 14.dp else 18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = text,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = if (compact) 11.5.sp else 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AddAnotherAccountCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 5.dp,
                shape = shape,
                ambientColor = Color(0xFF03236B).copy(alpha = 0.06f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.09f)
            )
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFDCE7FA))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Agregar nueva cuenta",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.5.sp,
                    color = Color(0xFF061B4E),
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Banco, ahorros, Yape, Plin o efectivo",
                    fontSize = 11.5.sp,
                    color = colors.textSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFF1F74E6),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AccountsEmptyOnboardingCard(
    onCreateCustom: () -> Unit,
    onPickTemplate: (AccountTemplateDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    val cardShape = RoundedCornerShape(26.dp)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                    .padding(22.dp),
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
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "CENTRALIZA TU DINERO",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = Color(0xFF1F74E6)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Crea tu primera cuenta",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF061B4E),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Conecta tus cuentas bancarias, ahorros, billeteras Yape/Plin y efectivo para ver tu patrimonio real al instante.",
                    fontSize = 12.5.sp,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(18.dp))
                AccountsMidnightPillButton(
                    text = "Crear cuenta ahora",
                    icon = Icons.Rounded.Add,
                    onClick = onCreateCustom,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Text(
            text = "INICIO RÁPIDO",
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = Color(0xFF1F74E6),
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
        )

        val templates = listOf(
            Triple(
                "Cuenta BCP Soles",
                "Cuenta bancaria principal en PEN",
                AccountTemplateDraft("Cuenta Sueldo BCP", "BANK", "BCP", "PEN", "#0047BA")
            ),
            Triple(
                "Billetera Yape",
                "Pagos diarios y transferencias rápidas",
                AccountTemplateDraft("Yape", "DIGITAL_WALLET", "Yape", "PEN", "#7C3AED")
            ),
            Triple(
                "Efectivo Soles",
                "Control de billetes y gastos en mano",
                AccountTemplateDraft("Efectivo", "CASH", "", "PEN", "#059669")
            )
        )

        templates.forEach { (title, subtitle, draft) ->
            val tShape = RoundedCornerShape(20.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(tShape)
                    .clickable { onPickTemplate(draft) },
                shape = tShape,
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE3ECFA))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val accent = parseSafeColor(draft.colorHex, Color(0xFF0047BA))
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(accent.copy(alpha = 0.13f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = accountTypeIcon(draft.accountType),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF061B4E)
                        )
                        Text(
                            text = subtitle,
                            fontSize = 11.5.sp,
                            color = colors.textSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color(0xFF1F74E6),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountMovementsBottomSheet(
    account: Account,
    movements: List<TransactionItem>,
    balanceVisible: Boolean,
    onDismiss: () -> Unit
) {
    val colors = FinanzaTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bankStyle = remember(account) { resolveWalletBankStyle(account) }
    val balanceFormatted = if (balanceVisible) {
        CurrencyFormatter.format(account.currentBalance, account.currency)
    } else {
        "${CurrencyFormatter.symbolFor(account.currency)} ••••••"
    }
    val balanceAnnotated = remember(balanceFormatted, balanceVisible) {
        buildTwoToneAccountAmount(balanceFormatted, Color.White, 0.54f, balanceVisible)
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
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Tarjeta resumen del banco arriba del historial
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(bankStyle.gradientColors))
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bankStyle.brandTitle.uppercase(),
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = account.name,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = balanceAnnotated,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cerrar",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ÚLTIMOS MOVIMIENTOS",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = Color(0xFF1F74E6)
                )
                Text(
                    text = if (movements.isEmpty()) "Sin registros" else "${movements.size} encontrados",
                    fontSize = 11.5.sp,
                    color = colors.textSecondary,
                    fontWeight = FontWeight.Medium
                )
            }

            if (movements.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFF4F8FF),
                    border = BorderStroke(1.dp, Color(0xFFE5EEFB))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Aún no hay movimientos registrados en esta cuenta.",
                            fontSize = 13.sp,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    movements.take(15).forEach { tx ->
                        val isPositive = tx.balanceSign > 0
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFF6F9FF),
                            border = BorderStroke(1.dp, Color(0xFFE7EFFC))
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
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isPositive) Color(0xFFE6F9F0) else Color(0xFFFFF0F3)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPositive) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                        contentDescription = null,
                                        tint = if (isPositive) Color(0xFF059669) else Color(0xFFE11D48),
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
                                        color = Color(0xFF061B4E),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = DateTimeUtils.formatInstantCompact(tx.transactionDate),
                                        fontSize = 11.sp,
                                        color = colors.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (balanceVisible) {
                                        CurrencyFormatter.formatSigned(tx.amount, tx.balanceSign, tx.currency)
                                    } else {
                                        "••••"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isPositive) Color(0xFF059669) else Color(0xFFE11D48)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountFormBottomSheet(
    existing: Account?,
    template: AccountTemplateDraft?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String?, String, String, Boolean, String) -> Unit
) {
    val colors = FinanzaTheme.colors
    val isEditing = existing != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(existing?.name ?: template?.name ?: "") }
    var type by remember { mutableStateOf(existing?.accountType ?: template?.accountType ?: "BANK") }
    var institution by remember { mutableStateOf(existing?.institutionName ?: template?.institutionName ?: "") }
    var currency by remember { mutableStateOf(existing?.currency ?: template?.currency ?: "PEN") }
    var initialBalance by remember { mutableStateOf(existing?.initialBalance?.toPlainString() ?: "0.00") }
    var allowNegative by remember { mutableStateOf(existing?.allowNegative ?: false) }
    var selectedColorHex by remember {
        mutableStateOf(
            existing?.colorHex?.takeIf { it.startsWith("#") }
                ?: template?.colorHex
                ?: accountColorPalette.first()
        )
    }

    // Cuenta virtual de vista previa para renderizar la tarjeta metálica en tiempo real
    val previewAccount = remember(name, type, institution, currency, initialBalance, selectedColorHex, existing) {
        val parsedBal = existing?.currentBalance
            ?: initialBalance.trim().replace(",", ".").toBigDecimalOrNull()
            ?: BigDecimal.ZERO
        Account(
            id = existing?.id ?: 0L,
            name = name.ifBlank { "Mi cuenta financiera" },
            accountType = type,
            institutionName = institution.ifBlank { null },
            currency = currency,
            initialBalance = parsedBal,
            currentBalance = parsedBal,
            allowNegative = allowNegative,
            colorHex = selectedColorHex,
            iconName = "bank",
            status = "ACTIVE"
        )
    }
    val previewStyle = remember(previewAccount) { resolveWalletBankStyle(previewAccount) }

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
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEditing) "EDITAR CUENTA" else "NUEVA CUENTA",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = Color(0xFF1F74E6)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isEditing) "Personalizar cuenta" else "Agregar cuenta financiera",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        color = Color(0xFF061B4E)
                    )
                }

                Surface(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    shape = CircleShape,
                    color = Color(0xFFF2F6FE),
                    border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar",
                            tint = Color(0xFF03236B),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Vista previa metálica en vivo de la tarjeta mientras el usuario escribe
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = previewStyle.gradientColors.last().copy(alpha = 0.28f),
                        spotColor = previewStyle.gradientColors.last().copy(alpha = 0.34f)
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(previewStyle.gradientColors))
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cw = size.width
                    val ch = size.height
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(cw * 0.85f, ch * 0.20f),
                            radius = cw * 0.50f
                        ),
                        radius = cw * 0.50f,
                        center = Offset(cw * 0.85f, ch * 0.20f)
                    )
                    val accentArc = Path().apply {
                        moveTo(cw * 0.58f, ch)
                        cubicTo(cw * 0.72f, ch * 0.72f, cw * 0.86f, ch * 0.52f, cw, ch * 0.42f)
                    }
                    drawPath(
                        path = accentArc,
                        color = previewStyle.primaryEmblemColor.copy(alpha = 0.45f),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = previewStyle.brandTitle,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = previewAccount.name,
                                fontSize = 11.5.sp,
                                color = Color.White.copy(alpha = 0.80f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Canvas(modifier = Modifier.size(width = 28.dp, height = 20.dp)) {
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFFF59E0B))
                                ),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = CurrencyFormatter.format(previewAccount.currentBalance, currency),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                        ) {
                            Text(
                                text = "${accountTypeLabel(type)} · $currency",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Accesos rápidos de bancos y billeteras peruanas
            AccountSheetLabel("Banco o billetera rápido")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickInstitutionPresets) { (instName, presetType, presetColor) ->
                    val isSelected = institution.equals(instName, ignoreCase = true) ||
                        (instName == "Efectivo" && type == "CASH" && institution.isBlank())
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                if (instName == "Efectivo") {
                                    institution = ""
                                    if (name.isBlank()) name = "Efectivo"
                                } else {
                                    institution = instName
                                    if (name.isBlank()) name = instName
                                }
                                type = presetType
                                selectedColorHex = presetColor
                            },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) Color(0xFF061B4E) else Color(0xFFF2F6FE),
                        border = BorderStroke(1.dp, if (isSelected) Color(0xFF061B4E) else Color(0xFFDCE7FA))
                    ) {
                        Text(
                            text = instName,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else Color(0xFF03236B),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            FinanzaTextField(
                value = name,
                onValueChange = { name = it },
                label = "Nombre de la cuenta",
                placeholder = "Ej. Cuenta Sueldo BCP"
            )
            FinanzaTextField(
                value = institution,
                onValueChange = { institution = it },
                label = "Banco o entidad (opcional)",
                placeholder = "BCP, Interbank, BBVA, Yape, Plin"
            )

            AccountSheetLabel("Tipo de cuenta")
            FinanzaFilterChipsRow(options = accountTypeOptions, selected = type, onSelect = { type = it })

            if (!isEditing) {
                AccountSheetLabel("Moneda")
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFF2F6FE),
                    border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("PEN" to "PEN S/", "USD" to "USD \$", "EUR" to "EUR €").forEach { (code, lbl) ->
                            val active = currency == code
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .then(
                                        if (active) {
                                            Modifier.background(
                                                Brush.horizontalGradient(listOf(Color(0xFF02113B), Color(0xFF0047BA)))
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { currency = code }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lbl,
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (active) Color.White else Color(0xFF475569)
                                )
                            }
                        }
                    }
                }

                FinanzaTextField(
                    value = initialBalance,
                    onValueChange = { initialBalance = it },
                    label = "Saldo inicial (${CurrencyFormatter.symbolFor(currency)})",
                    keyboardType = KeyboardType.Decimal
                )
            }

            AccountSheetLabel("Color identificador")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                accountColorPalette.forEach { hex ->
                    val swatch = parseSafeColor(hex, Color(0xFF0047BA))
                    val isSelected = selectedColorHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.5.dp, Color(0xFF061B4E), CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { selectedColorHex = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Seleccionado",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Switch moderno para sobregiro / saldo negativo
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { allowNegative = !allowNegative },
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFF4F8FF),
                border = BorderStroke(1.dp, Color(0xFFE5EEFB))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Permitir saldo negativo",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF061B4E)
                        )
                        Text(
                            text = "Útil para tarjetas de crédito o líneas con sobregiro",
                            fontSize = 11.sp,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = allowNegative,
                        onCheckedChange = { allowNegative = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF0047BA),
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFFCBD5E1)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            AccountsMidnightPillButton(
                text = if (isEditing) "Guardar cambios" else "Guardar cuenta",
                enabled = !isSubmitting,
                loading = isSubmitting,
                onClick = {
                    onSave(
                        name,
                        type,
                        institution.ifBlank { null },
                        currency,
                        initialBalance,
                        allowNegative,
                        selectedColorHex
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun AccountSheetLabel(text: String) {
    Text(
        text = text,
        fontFamily = FinanzaDisplayFontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF061B4E)
    )
}

private fun buildTwoToneAccountAmount(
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
