package com.finanza.presentation.recurring

import android.app.Activity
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.finanza.core.common.ValidationUtils
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaFilterChipsRow
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.components.FinanzaTextField
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.Account
import com.finanza.domain.model.Category
import com.finanza.domain.model.RecurringItem
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private enum class SemiMonthlyInputMode {
    AMOUNTS,
    PERCENTAGE
}

private data class RecurringTemplateDraft(
    val kind: String = "INCOME",
    val title: String = "",
    val frequency: String = "SEMI_MONTHLY",
    val firstDayOfMonth: Int = 14,
    val firstMonthOfYear: Int = 7,
    val secondDayOfMonth: Int = 15,
    val secondMonthOfYear: Int = 12,
    val endOfMonth: Boolean = true,
    val oneTimeDate: LocalDate = nextOccurrenceOfDay(LocalDate.now(), 10)
)

@Composable
fun RecurringScreen(
    onBack: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    viewModel: RecurringViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors

    var createTemplate by remember { mutableStateOf<RecurringTemplateDraft?>(null) }
    var editingItem by remember { mutableStateOf<RecurringItem?>(null) }
    var kindFilter by remember { mutableStateOf("ALL") }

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
            if (eff is RecurringEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    createTemplate?.let { template ->
        RecurringFormBottomSheet(
            initialItem = null,
            template = template,
            accounts = state.accounts,
            categories = state.categories,
            isSubmitting = state.isSubmitting,
            onDismiss = { createTemplate = null },
            onSubmit = { form ->
                viewModel.create(
                    kind = form.kind,
                    accountId = form.accountId,
                    categoryId = form.categoryId,
                    title = form.title,
                    rawAmount = form.rawAmount,
                    frequency = form.frequency,
                    startDate = form.startDate,
                    rawSecondAmount = form.rawSecondAmount,
                    firstDayOfMonth = form.firstDayOfMonth,
                    firstMonthOfYear = form.firstMonthOfYear,
                    secondDayOfMonth = form.secondDayOfMonth,
                    secondMonthOfYear = form.secondMonthOfYear,
                    endOfMonth = form.endOfMonth,
                    firstSplitPercentage = form.firstSplitPercentage
                ) { createTemplate = null }
            }
        )
    }

    editingItem?.let { current ->
        RecurringFormBottomSheet(
            initialItem = current,
            template = null,
            accounts = state.accounts,
            categories = state.categories,
            isSubmitting = state.isSubmitting,
            onDismiss = { editingItem = null },
            onSubmit = { form ->
                viewModel.update(
                    id = current.id,
                    accountId = form.accountId,
                    categoryId = form.categoryId,
                    title = form.title,
                    rawAmount = form.rawAmount,
                    frequency = form.frequency,
                    rawSecondAmount = form.rawSecondAmount,
                    firstDayOfMonth = form.firstDayOfMonth,
                    firstMonthOfYear = form.firstMonthOfYear,
                    secondDayOfMonth = form.secondDayOfMonth,
                    secondMonthOfYear = form.secondMonthOfYear,
                    endOfMonth = form.endOfMonth,
                    firstSplitPercentage = form.firstSplitPercentage,
                    startDate = if (form.frequency == "ONCE") form.startDate else null
                ) { editingItem = null }
            }
        )
    }

    val allItems = (state.contentState as? UiState.Success)?.data.orEmpty()
    val baseCurrency = allItems.firstOrNull()?.currency
        ?: state.accounts.firstOrNull()?.currency
        ?: "PEN"
    val activeItems = remember(allItems) { allItems.filter { it.active } }
    val monthlyIncome = remember(activeItems) {
        activeItems
            .filter { it.kind == "INCOME" }
            .fold(BigDecimal.ZERO) { acc, item -> acc.add(item.projectedMonthlyAmount()) }
    }
    val monthlyExpense = remember(activeItems) {
        activeItems
            .filter { it.kind == "EXPENSE" }
            .fold(BigDecimal.ZERO) { acc, item -> acc.add(item.projectedMonthlyAmount()) }
    }
    val pendingOnceItems = remember(activeItems) { activeItems.filter { it.frequency == "ONCE" } }
    val pendingOnceNet = remember(pendingOnceItems) {
        pendingOnceItems.fold(BigDecimal.ZERO) { acc, item ->
            if (item.kind == "INCOME") acc.add(item.amount) else acc.subtract(item.amount)
        }
    }
    val nextCountdownLabel = remember(activeItems) {
        val earliest = activeItems
            .mapNotNull { runCatching { LocalDate.parse(it.nextExecutionDate) }.getOrNull() }
            .minOrNull()
        earliest?.let { formatDaysUntilChip(it) }
    }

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

        when (val content = state.contentState) {
            is UiState.Loading -> {
                RecurringMidnightHeroHeader(
                    monthlyIncome = BigDecimal.ZERO,
                    monthlyExpense = BigDecimal.ZERO,
                    activeCount = 0,
                    pendingOnceCount = 0,
                    pendingOnceNet = BigDecimal.ZERO,
                    nextCountdownLabel = null,
                    currency = baseCurrency,
                    onBack = onBack,
                    onCreate = { createTemplate = RecurringTemplateDraft() }
                )
                FinanzaLoadingState("Cargando tus programaciones...")
            }

            is UiState.Error -> {
                RecurringMidnightHeroHeader(
                    monthlyIncome = BigDecimal.ZERO,
                    monthlyExpense = BigDecimal.ZERO,
                    activeCount = 0,
                    pendingOnceCount = 0,
                    pendingOnceNet = BigDecimal.ZERO,
                    nextCountdownLabel = null,
                    currency = baseCurrency,
                    onBack = onBack,
                    onCreate = { createTemplate = RecurringTemplateDraft() }
                )
                FinanzaErrorState(content.message, onRetry = viewModel::loadAll)
            }

            is UiState.Empty -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        RecurringMidnightHeroHeader(
                            monthlyIncome = BigDecimal.ZERO,
                            monthlyExpense = BigDecimal.ZERO,
                            activeCount = 0,
                            pendingOnceCount = 0,
                            pendingOnceNet = BigDecimal.ZERO,
                            nextCountdownLabel = null,
                            currency = baseCurrency,
                            onBack = onBack,
                            onCreate = { createTemplate = RecurringTemplateDraft() }
                        )
                    }
                    item {
                        RecurringEmptyOnboardingCard(
                            onCreateCustom = { createTemplate = RecurringTemplateDraft() },
                            onUseOnceTemplate = {
                                createTemplate = RecurringTemplateDraft(
                                    kind = "INCOME",
                                    title = "",
                                    frequency = "ONCE",
                                    oneTimeDate = nextOccurrenceOfDay(LocalDate.now(), 10)
                                )
                            },
                            onUseSalaryTemplate = {
                                createTemplate = RecurringTemplateDraft(
                                    kind = "INCOME",
                                    title = "Sueldo",
                                    frequency = "SEMI_MONTHLY",
                                    firstDayOfMonth = 14,
                                    endOfMonth = true
                                )
                            },
                            onUseGratiTemplate = {
                                createTemplate = RecurringTemplateDraft(
                                    kind = "INCOME",
                                    title = "Gratificación",
                                    frequency = "SEMI_ANNUAL",
                                    firstDayOfMonth = 15,
                                    firstMonthOfYear = 7,
                                    secondDayOfMonth = 15,
                                    secondMonthOfYear = 12,
                                    endOfMonth = false
                                )
                            },
                            onUseCtsTemplate = {
                                createTemplate = RecurringTemplateDraft(
                                    kind = "INCOME",
                                    title = "CTS",
                                    frequency = "SEMI_ANNUAL",
                                    firstDayOfMonth = 15,
                                    firstMonthOfYear = 5,
                                    secondDayOfMonth = 15,
                                    secondMonthOfYear = 11,
                                    endOfMonth = false
                                )
                            },
                            onUseBillTemplate = {
                                createTemplate = RecurringTemplateDraft(
                                    kind = "EXPENSE",
                                    title = "",
                                    frequency = "MONTHLY",
                                    firstDayOfMonth = LocalDate.now().dayOfMonth.coerceIn(1, 28),
                                    endOfMonth = false
                                )
                            },
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val sortedItems = remember(allItems, kindFilter) {
                    allItems
                        .filter { item ->
                            when (kindFilter) {
                                "INCOME" -> item.kind == "INCOME"
                                "EXPENSE" -> item.kind == "EXPENSE"
                                else -> true
                            }
                        }
                        .sortedWith(
                            compareBy<RecurringItem> {
                                when {
                                    it.active -> 0
                                    !it.completed -> 1
                                    else -> 2
                                }
                            }.thenBy { it.nextExecutionDate }
                        )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    item {
                        RecurringMidnightHeroHeader(
                            monthlyIncome = monthlyIncome,
                            monthlyExpense = monthlyExpense,
                            activeCount = activeItems.size,
                            pendingOnceCount = pendingOnceItems.size,
                            pendingOnceNet = pendingOnceNet,
                            nextCountdownLabel = nextCountdownLabel,
                            currency = baseCurrency,
                            onBack = onBack,
                            onCreate = { createTemplate = RecurringTemplateDraft() }
                        )
                    }

                    item {
                        RecurringSegmentedFilterBar(
                            selected = kindFilter,
                            allCount = allItems.size,
                            incomeCount = allItems.count { it.kind == "INCOME" },
                            expenseCount = allItems.count { it.kind == "EXPENSE" },
                            onSelect = { kindFilter = it },
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }

                    if (sortedItems.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE3ECFA))
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Sin programaciones en este filtro",
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF061B4E)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Agrega una nueva operación fija, puntual, Grati o CTS con el botón + superior.",
                                        fontSize = 12.5.sp,
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(sortedItems, key = { it.id }) { item ->
                            ModernRecurringScheduleCard(
                                item = item,
                                onEdit = { editingItem = item },
                                onToggleActive = { viewModel.toggleActive(item) },
                                onExecuteNow = { viewModel.executeNow(item.id) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecurringMidnightHeroHeader(
    monthlyIncome: BigDecimal,
    monthlyExpense: BigDecimal,
    activeCount: Int,
    pendingOnceCount: Int,
    pendingOnceNet: BigDecimal,
    nextCountdownLabel: String?,
    currency: String,
    onBack: () -> Unit,
    onCreate: () -> Unit
) {
    val heroShape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
    val net = monthlyIncome.subtract(monthlyExpense)
    val netFormatted = CurrencyFormatter.format(net, currency, showSign = true)
    val netColor = when {
        net > BigDecimal.ZERO -> Color(0xFF6EE7B7)
        net < BigDecimal.ZERO -> Color(0xFFFDA4AF)
        else -> Color.White
    }
    val netAnnotated = remember(netFormatted, netColor) {
        buildTwoToneMoney(netFormatted, netColor, 0.50f)
    }

    val totalVolume = monthlyIncome.add(monthlyExpense)
    val incomeShare = if (totalVolume > BigDecimal.ZERO) {
        monthlyIncome.divide(totalVolume, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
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
                    text = "Operaciones recurrentes",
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
                            contentDescription = "Nueva operación programada",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Flujo fijo proyectado / mes",
                fontSize = 12.5.sp,
                color = Color.White.copy(alpha = 0.74f),
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = netAnnotated,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 35.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.0).sp,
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
                val summaryChip = buildString {
                    append(if (activeCount == 1) "1 activa" else "$activeCount activas")
                    if (nextCountdownLabel != null) append(" • Próxima: $nextCountdownLabel")
                }
                Text(
                    text = summaryChip,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            if (pendingOnceCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF38BDF8).copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, Color(0xFF93C5FD).copy(alpha = 0.34f))
                ) {
                    val label = if (pendingOnceCount == 1) "1 puntual programada" else "$pendingOnceCount puntuales programadas"
                    val amountTxt = CurrencyFormatter.format(pendingOnceNet, currency, showSign = true)
                    Text(
                        text = "$label: $amountTxt",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroGlassStatTile(
                    label = "Ingresos fijos",
                    amountFormatted = CurrencyFormatter.format(monthlyIncome, currency),
                    dotColor = Color(0xFF34D399),
                    valueColor = Color(0xFF6EE7B7),
                    modifier = Modifier.weight(1f)
                )
                HeroGlassStatTile(
                    label = "Gastos fijos",
                    amountFormatted = CurrencyFormatter.format(monthlyExpense, currency),
                    dotColor = Color(0xFFFB7185),
                    valueColor = Color(0xFFFDA4AF),
                    modifier = Modifier.weight(1f)
                )
            }

            if (totalVolume > BigDecimal.ZERO) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.18f)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (monthlyIncome > BigDecimal.ZERO) {
                        Box(
                            modifier = Modifier
                                .weight(incomeShare.coerceAtLeast(0.05f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(listOf(Color(0xFF6EE7B7), Color(0xFF34D399)))
                                )
                        )
                    }
                    if (monthlyExpense > BigDecimal.ZERO) {
                        Box(
                            modifier = Modifier
                                .weight((1f - incomeShare).coerceAtLeast(0.05f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(listOf(Color(0xFFFB7185), Color(0xFFF43F5E)))
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroGlassStatTile(
    label: String,
    amountFormatted: String,
    dotColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val annotated = remember(amountFormatted, valueColor) {
        buildTwoToneMoney(amountFormatted, valueColor, 0.56f)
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
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = annotated,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 16.sp,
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
private fun RecurringSegmentedFilterBar(
    selected: String,
    allCount: Int,
    incomeCount: Int,
    expenseCount: Int,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        "ALL" to "Todos ($allCount)",
        "INCOME" to "Ingresos ($incomeCount)",
        "EXPENSE" to "Gastos ($expenseCount)"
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
private fun RecurringEmptyOnboardingCard(
    onCreateCustom: () -> Unit,
    onUseOnceTemplate: () -> Unit,
    onUseSalaryTemplate: () -> Unit,
    onUseGratiTemplate: () -> Unit,
    onUseCtsTemplate: () -> Unit,
    onUseBillTemplate: () -> Unit,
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
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = Color(0xFF0047BA).copy(alpha = 0.25f),
                            spotColor = Color(0xFF0047BA).copy(alpha = 0.30f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF1F74E6))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Autorenew,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "AUTOMATIZA TUS FINANZAS",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = Color(0xFF1F74E6)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Sin operaciones programadas aún",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF061B4E),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Programa ingresos o gastos de una sola fecha, tu sueldo en 2 quincenas, Gratificación, CTS o pagos fijos mensuales.",
                    fontSize = 12.5.sp,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                MidnightGradientPillButton(
                    text = "Programar operación",
                    icon = Icons.Rounded.Add,
                    onClick = onCreateCustom,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Text(
            text = "PLANTILLAS RÁPIDAS",
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = Color(0xFF1F74E6),
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
        )

        RecurringTemplateTile(
            title = "Una sola fecha (puntual)",
            subtitle = "Se ejecuta 1 sola vez en la fecha elegida y luego se detiene",
            icon = Icons.Rounded.EventAvailable,
            iconBg = Color(0xFFEAF2FF),
            iconTint = Color(0xFF0047BA),
            onClick = onUseOnceTemplate
        )
        RecurringTemplateTile(
            title = "Sueldo en 2 quincenas",
            subtitle = "Día 14 + Fin de mes • Monto exacto o porcentaje (%)",
            icon = Icons.Rounded.Payments,
            iconBg = Color(0xFFE6F9F0),
            iconTint = Color(0xFF059669),
            onClick = onUseSalaryTemplate
        )
        RecurringTemplateTile(
            title = "Gratificación (2 partes al año)",
            subtitle = "15 de Julio y 15 de Diciembre automáticamente",
            icon = Icons.Rounded.CardGiftcard,
            iconBg = Color(0xFFEEF2FF),
            iconTint = Color(0xFF4F46E5),
            onClick = onUseGratiTemplate
        )
        RecurringTemplateTile(
            title = "CTS (2 partes al año)",
            subtitle = "15 de Mayo y 15 de Noviembre automáticamente",
            icon = Icons.Rounded.Savings,
            iconBg = Color(0xFFECFDF5),
            iconTint = Color(0xFF0D9488),
            onClick = onUseCtsTemplate
        )
        RecurringTemplateTile(
            title = "Pago fijo mensual",
            subtitle = "Alquiler, internet, luz o suscripciones cada mes",
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            iconBg = Color(0xFFFFF0F3),
            iconTint = Color(0xFFE11D48),
            onClick = onUseBillTemplate
        )
    }
}

@Composable
private fun RecurringTemplateTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    val colors = FinanzaTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = Modifier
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
        border = BorderStroke(1.dp, Color(0xFFE3ECFA))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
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
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
private fun ModernRecurringScheduleCard(
    item: RecurringItem,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onExecuteNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    val isIncome = item.kind == "INCOME"
    val isOnce = item.frequency == "ONCE"
    val isSemiMonthly = item.frequency == "SEMI_MONTHLY"
    val isSemiAnnual = item.frequency == "SEMI_ANNUAL"
    val isTwoPart = isSemiMonthly || isSemiAnnual
    val isCompletedOnce = item.completed || (isOnce && !item.active && item.completed)

    val accentTint = when {
        isCompletedOnce -> Color(0xFF059669)
        !item.active -> Color(0xFF64748B)
        isIncome -> Color(0xFF059669)
        else -> Color(0xFFE11D48)
    }
    val badgeBg = when {
        isCompletedOnce -> Color(0xFFE6F9F0)
        !item.active -> Color(0xFFF1F5F9)
        isIncome -> Color(0xFFE6F9F0)
        else -> Color(0xFFFFF0F3)
    }
    val cardShape = RoundedCornerShape(22.dp)
    val nextAmountFormatted = CurrencyFormatter.format(item.nextExecutionAmount, item.currency)
    val scheduleAmountColor = when {
        !item.active && !isCompletedOnce -> Color(0xFF64748B)
        isIncome -> Color(0xFF059669)
        else -> Color(0xFF061B4E)
    }
    val nextAmountAnnotated = remember(nextAmountFormatted, scheduleAmountColor) {
        buildTwoToneMoney(nextAmountFormatted, scheduleAmountColor, 0.45f)
    }
    val schedulePeriodLabel = remember(item.frequency, item.kind) {
        formatScheduleAmountSubtitle(item)
    }
    val countdownTag = remember(item.nextExecutionDate) {
        runCatching { LocalDate.parse(item.nextExecutionDate) }.getOrNull()?.let { formatDaysUntilChip(it) }
    }

    val (statusLabel, statusBg, statusFg) = when {
        isCompletedOnce -> Triple("Ejecutada", Color(0xFFE6F9F0), Color(0xFF059669))
        !item.active -> Triple("Pausada", Color(0xFFF1F5F9), Color(0xFF64748B))
        isOnce -> Triple("1 sola vez", Color(0xFFE8F1FF), Color(0xFF0047BA))
        else -> Triple("Activa", Color(0xFFE6F9F0), Color(0xFF059669))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (item.active) 7.dp else 3.dp,
                shape = cardShape,
                ambientColor = Color(0xFF03236B).copy(alpha = 0.07f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.10f)
            )
            .alpha(if (item.active || isCompletedOnce) 1f else 0.86f),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, if (item.active) Color(0xFFE3ECFA) else Color(0xFFE8EEF7))
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp)) {
            // Cabecera compacta: ícono + nombre completo (hasta 2 líneas) + estado a la derecha
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isCompletedOnce -> Icons.Rounded.CheckCircle
                            !item.active -> Icons.Rounded.Pause
                            isOnce -> Icons.Rounded.EventAvailable
                            isIncome -> Icons.Rounded.ArrowDownward
                            else -> Icons.Rounded.ArrowUpward
                        },
                        contentDescription = null,
                        tint = accentTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = item.title,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 15.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.2).sp,
                            color = Color(0xFF061B4E),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            modifier = Modifier.padding(top = 1.dp),
                            shape = RoundedCornerShape(50),
                            color = statusBg
                        ) {
                            Text(
                                text = statusLabel,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 9.5.sp,
                                color = statusFg,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${formatFrequencySummary(item)} · ${item.categoryName}",
                        fontSize = 11.5.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Desglose visual de 2 partes (Quincenal 2/mes o Semestral 2/año como Grati / CTS)
            if (isTwoPart) {
                Spacer(modifier = Modifier.height(10.dp))
                val firstAmt = item.amount
                val secondAmt = item.secondAmount ?: item.amount
                val total = firstAmt.add(secondAmt).takeIf { it > BigDecimal.ZERO } ?: BigDecimal.ONE
                val totalCycleFormatted = CurrencyFormatter.format(firstAmt.add(secondAmt), item.currency)
                val firstPct = item.firstSplitPercentage
                    ?: firstAmt.multiply(BigDecimal("100")).divide(total, 1, RoundingMode.HALF_UP)
                val secondPct = BigDecimal("100").subtract(firstPct).max(BigDecimal.ZERO)
                val firstWeight = (firstPct.toFloat() / 100f).coerceIn(0.12f, 0.88f)
                val nextIsSecond = if (isSemiMonthly) {
                    isNextExecutionSecondMonthlySlot(item)
                } else {
                    isNextExecutionSecondAnnualSlot(item)
                }

                val slot1Title = if (isSemiMonthly) "1ra quincena" else "1ra parte"
                val slot2Title = if (isSemiMonthly) "2da quincena" else "2da parte"
                val day1Label = if (isSemiMonthly) {
                    "Día ${item.firstDayOfMonth ?: 15}"
                } else {
                    "${item.firstDayOfMonth ?: 15} ${shortSpanishMonth(item.firstMonthOfYear ?: 7)}"
                }
                val day2Label = if (isSemiMonthly) {
                    if (item.endOfMonth || item.secondDayOfMonth == null) "Fin de mes" else "Día ${item.secondDayOfMonth}"
                } else {
                    "${item.secondDayOfMonth ?: 15} ${shortSpanishMonth(item.secondMonthOfYear ?: 12)}"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isSemiMonthly) "Total / mes" else "Total / año",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary
                    )
                    Text(
                        text = totalCycleFormatted,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = scheduleAmountColor
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFEAF2FF)),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(firstWeight)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFF02113B), Color(0xFF0047BA)))
                            )
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f - firstWeight)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFF1F74E6), Color(0xFF38BDF8)))
                            )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModernSplitSlotTile(
                        slotTitle = slot1Title,
                        dayLabel = day1Label,
                        amountText = CurrencyFormatter.format(firstAmt, item.currency),
                        percentText = "${firstPct.stripTrailingZeros().toPlainString()}%",
                        isNext = item.active && !nextIsSecond,
                        modifier = Modifier.weight(1f)
                    )
                    ModernSplitSlotTile(
                        slotTitle = slot2Title,
                        dayLabel = day2Label,
                        amountText = CurrencyFormatter.format(secondAmt, item.currency),
                        percentText = "${secondPct.stripTrailingZeros().toPlainString()}%",
                        isNext = item.active && nextIsSecond,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Franja compacta: izquierda (fecha + cuenta) | derecha (monto + periodo al mes / único)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp),
                color = if (isCompletedOnce) Color(0xFFF0FDF6) else Color(0xFFF4F8FF),
                border = BorderStroke(1.dp, if (isCompletedOnce) Color(0xFFD1FAE5) else Color(0xFFE5EEFB))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCompletedOnce) {
                                    Brush.verticalGradient(listOf(Color(0xFF10B981), Color(0xFF059669)))
                                } else {
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF02113B), Color(0xFF03236B), Color(0xFF1F74E6))
                                    )
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCompletedOnce) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = if (isCompletedOnce) {
                                    "Aplicada ${DateTimeUtils.formatLocalDate(item.nextExecutionDate)}"
                                } else {
                                    DateTimeUtils.formatLocalDate(item.nextExecutionDate)
                                },
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isCompletedOnce) Color(0xFF065F46) else Color(0xFF061B4E),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (item.active && countdownTag != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFE3EEFF)
                                ) {
                                    Text(
                                        text = countdownTag,
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0047BA),
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = item.accountName,
                            fontSize = 11.sp,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = nextAmountAnnotated,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = schedulePeriodLabel,
                            fontSize = 10.5.sp,
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            if (isCompletedOnce) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Operación única completada · No volverá a ejecutarse.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF059669)
                )
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        SoftActionPill(
                            text = "Editar",
                            icon = Icons.Rounded.Edit,
                            tint = Color(0xFF03236B),
                            onClick = onEdit
                        )
                        SoftActionPill(
                            text = if (item.active) "Pausar" else "Reanudar",
                            icon = if (item.active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            tint = if (item.active) Color(0xFF475569) else Color(0xFF059669),
                            onClick = onToggleActive
                        )
                    }

                    if (item.active) {
                        MidnightGradientPillButton(
                            text = "Ejecutar",
                            icon = Icons.Rounded.Bolt,
                            onClick = onExecuteNow,
                            compact = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SoftActionPill(
    text: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = Color(0xFFF2F6FE),
        border = BorderStroke(1.dp, Color(0xFFDCE7FA))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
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
private fun MidnightGradientPillButton(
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
                        modifier = Modifier.size(if (compact) 15.dp else 18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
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
private fun ModernSplitSlotTile(
    slotTitle: String,
    dayLabel: String,
    amountText: String,
    percentText: String,
    isNext: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    val tileShape = RoundedCornerShape(18.dp)
    val amountAnnotated = remember(amountText) {
        buildTwoToneMoney(amountText, Color(0xFF061B4E), 0.45f)
    }

    Surface(
        modifier = modifier.then(
            if (isNext) {
                Modifier.shadow(
                    elevation = 6.dp,
                    shape = tileShape,
                    ambientColor = Color(0xFF1F74E6).copy(alpha = 0.14f),
                    spotColor = Color(0xFF1F74E6).copy(alpha = 0.18f)
                )
            } else {
                Modifier
            }
        ),
        shape = tileShape,
        color = if (isNext) Color.White else Color(0xFFF6F9FF),
        border = BorderStroke(
            width = if (isNext) 1.4.dp else 1.dp,
            color = if (isNext) Color(0xFF1F74E6) else Color(0xFFE5EEFB)
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dayLabel,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF061B4E),
                    maxLines = 1
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isNext) Color(0xFF061B4E) else Color(0xFFE8F1FF)
                ) {
                    Text(
                        text = if (isNext) "Siguiente" else percentText,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isNext) Color.White else Color(0xFF0047BA),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = amountAnnotated,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = "$slotTitle · $percentText",
                fontSize = 10.sp,
                color = colors.textSecondary,
                maxLines = 1
            )
        }
    }
}

private data class RecurringFormSubmission(
    val kind: String,
    val accountId: Long?,
    val categoryId: Long?,
    val title: String,
    val rawAmount: String,
    val rawSecondAmount: String?,
    val frequency: String,
    val firstDayOfMonth: Int?,
    val firstMonthOfYear: Int?,
    val secondDayOfMonth: Int?,
    val secondMonthOfYear: Int?,
    val endOfMonth: Boolean,
    val firstSplitPercentage: BigDecimal?,
    val startDate: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecurringFormBottomSheet(
    initialItem: RecurringItem?,
    template: RecurringTemplateDraft?,
    accounts: List<Account>,
    categories: List<Category>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (RecurringFormSubmission) -> Unit
) {
    val colors = FinanzaTheme.colors
    val isEditing = initialItem != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var kind by remember { mutableStateOf(initialItem?.kind ?: template?.kind ?: "INCOME") }
    var title by remember { mutableStateOf(initialItem?.title ?: template?.title ?: "") }
    var frequency by remember { mutableStateOf(initialItem?.frequency ?: template?.frequency ?: "SEMI_MONTHLY") }

    // Montos y modo porcentaje para quincenal
    var inputMode by remember { mutableStateOf(SemiMonthlyInputMode.AMOUNTS) }
    var firstAmountRaw by remember {
        mutableStateOf(initialItem?.amount?.stripTrailingZeros()?.toPlainString() ?: "")
    }
    var secondAmountRaw by remember {
        mutableStateOf(initialItem?.secondAmount?.stripTrailingZeros()?.toPlainString() ?: "")
    }
    var monthlyTotalRaw by remember {
        val total = if (initialItem?.frequency == "SEMI_MONTHLY") {
            initialItem.amount.add(initialItem.secondAmount ?: initialItem.amount).stripTrailingZeros().toPlainString()
        } else {
            ""
        }
        mutableStateOf(total)
    }
    var firstPercentRaw by remember {
        mutableStateOf(initialItem?.firstSplitPercentage?.stripTrailingZeros()?.toPlainString() ?: "45")
    }

    // Quincenal / Mensual días
    var firstDayRaw by remember {
        mutableStateOf((initialItem?.firstDayOfMonth ?: template?.firstDayOfMonth ?: 14).toString())
    }
    var useEndOfMonth by remember {
        mutableStateOf(initialItem?.endOfMonth ?: template?.endOfMonth ?: (frequency == "SEMI_MONTHLY"))
    }
    var secondDayRaw by remember {
        mutableStateOf((initialItem?.secondDayOfMonth ?: 30).toString())
    }
    var monthlyDayRaw by remember {
        val fallbackDay = initialItem?.firstDayOfMonth
            ?: template?.firstDayOfMonth
            ?: runCatching { LocalDate.parse(initialItem?.startDate).dayOfMonth }.getOrElse { LocalDate.now().dayOfMonth }
        mutableStateOf(fallbackDay.toString())
    }

    // Semestral (2 veces al año — Grati / CTS / Personalizado)
    var semiAnnualSameAmount by remember {
        val initialSame = initialItem == null ||
            initialItem.frequency != "SEMI_ANNUAL" ||
            initialItem.secondAmount == null ||
            initialItem.secondAmount.compareTo(initialItem.amount) == 0
        mutableStateOf(initialSame)
    }
    var firstAnnualMonth by remember {
        mutableStateOf(initialItem?.firstMonthOfYear ?: template?.firstMonthOfYear ?: 7)
    }
    var firstAnnualDayRaw by remember {
        mutableStateOf((initialItem?.firstDayOfMonth ?: template?.firstDayOfMonth ?: 15).toString())
    }
    var secondAnnualMonth by remember {
        mutableStateOf(initialItem?.secondMonthOfYear ?: template?.secondMonthOfYear ?: 12)
    }
    var secondAnnualDayRaw by remember {
        mutableStateOf((initialItem?.secondDayOfMonth ?: template?.secondDayOfMonth ?: 15).toString())
    }

    // Una sola fecha (ONCE) y fecha de inicio general
    var oneTimeDate by remember {
        val parsed = initialItem?.nextExecutionDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: template?.oneTimeDate
            ?: nextOccurrenceOfDay(LocalDate.now(), 10)
        mutableStateOf(parsed)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var startDate by remember { mutableStateOf(initialItem?.startDate ?: LocalDate.now().toString()) }

    var accId by remember { mutableStateOf(initialItem?.accountId ?: accounts.firstOrNull()?.id) }
    val filteredCats = remember(categories, kind) { categories.filter { it.flowType == kind } }
    var catId by remember(kind, filteredCats) {
        val preferred = initialItem?.categoryId?.takeIf { id -> filteredCats.any { it.id == id } }
            ?: filteredCats.firstOrNull { it.name.equals("Sueldo", ignoreCase = true) }?.id
            ?: filteredCats.firstOrNull()?.id
        mutableStateOf(preferred)
    }

    val selectedCurrency = accounts.firstOrNull { it.id == accId }?.currency ?: "PEN"

    if (showDatePicker) {
        val initialMillis = oneTimeDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            oneTimeDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar", color = Color(0xFF0047BA), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    // Cálculo en vivo de montos quincenales
    val computedSemiMonthly = remember(frequency, inputMode, firstAmountRaw, secondAmountRaw, monthlyTotalRaw, firstPercentRaw) {
        if (frequency != "SEMI_MONTHLY") null
        else if (inputMode == SemiMonthlyInputMode.PERCENTAGE) {
            val total = ValidationUtils.parsePositiveAmount(monthlyTotalRaw)
            val pct = firstPercentRaw.trim().replace(",", ".").toBigDecimalOrNull()
            if (total != null && pct != null && pct > BigDecimal.ZERO && pct < BigDecimal("100")) {
                val amt1 = total.multiply(pct).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
                val amt2 = total.subtract(amt1).setScale(2, RoundingMode.HALF_UP)
                if (amt1 > BigDecimal.ZERO && amt2 > BigDecimal.ZERO) {
                    Triple(amt1, amt2, pct.setScale(2, RoundingMode.HALF_UP))
                } else null
            } else null
        } else {
            val amt1 = ValidationUtils.parsePositiveAmount(firstAmountRaw)
            val amt2 = ValidationUtils.parsePositiveAmount(secondAmountRaw)
            if (amt1 != null && amt2 != null) {
                val total = amt1.add(amt2)
                val pct = amt1.multiply(BigDecimal("100")).divide(total, 2, RoundingMode.HALF_UP)
                    .coerceIn(BigDecimal("0.01"), BigDecimal("99.99"))
                Triple(amt1.setScale(2, RoundingMode.HALF_UP), amt2.setScale(2, RoundingMode.HALF_UP), pct)
            } else null
        }
    }

    // Cálculo en vivo semestral (Grati / CTS / 2 partes al año)
    val computedSemiAnnual = remember(frequency, semiAnnualSameAmount, firstAmountRaw, secondAmountRaw) {
        if (frequency != "SEMI_ANNUAL") null
        else {
            val amt1 = ValidationUtils.parsePositiveAmount(firstAmountRaw)
            val amt2 = if (semiAnnualSameAmount) amt1 else ValidationUtils.parsePositiveAmount(secondAmountRaw)
            if (amt1 != null && amt2 != null) {
                val total = amt1.add(amt2)
                val pct = amt1.multiply(BigDecimal("100")).divide(total, 2, RoundingMode.HALF_UP)
                    .coerceIn(BigDecimal("0.01"), BigDecimal("99.99"))
                Triple(amt1.setScale(2, RoundingMode.HALF_UP), amt2.setScale(2, RoundingMode.HALF_UP), pct)
            } else null
        }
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
                        text = if (isEditing) "EDITAR PROGRAMACIÓN" else "NUEVA PROGRAMACIÓN",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = Color(0xFF1F74E6)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isEditing) "Ajustar operación" else "Programar operación",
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

            // Accesos rápidos de 1 toque al crear (1 sola vez, Quincenal, Grati, CTS)
            if (!isEditing) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        QuickPresetChip(
                            label = "1 sola vez",
                            selected = frequency == "ONCE",
                            onClick = { frequency = "ONCE" }
                        )
                    }
                    item {
                        QuickPresetChip(
                            label = "Sueldo quincenal",
                            selected = frequency == "SEMI_MONTHLY",
                            onClick = {
                                kind = "INCOME"
                                if (title.isBlank() || title == "Gratificación" || title == "CTS") title = "Sueldo"
                                frequency = "SEMI_MONTHLY"
                                firstDayRaw = "14"
                                useEndOfMonth = true
                            }
                        )
                    }
                    item {
                        QuickPresetChip(
                            label = "Gratificación (Jul/Dic)",
                            selected = frequency == "SEMI_ANNUAL" && firstAnnualMonth == 7 && secondAnnualMonth == 12,
                            onClick = {
                                kind = "INCOME"
                                title = "Gratificación"
                                frequency = "SEMI_ANNUAL"
                                firstAnnualMonth = 7
                                firstAnnualDayRaw = "15"
                                secondAnnualMonth = 12
                                secondAnnualDayRaw = "15"
                            }
                        )
                    }
                    item {
                        QuickPresetChip(
                            label = "CTS (May/Nov)",
                            selected = frequency == "SEMI_ANNUAL" && firstAnnualMonth == 5 && secondAnnualMonth == 11,
                            onClick = {
                                kind = "INCOME"
                                title = "CTS"
                                frequency = "SEMI_ANNUAL"
                                firstAnnualMonth = 5
                                firstAnnualDayRaw = "15"
                                secondAnnualMonth = 11
                                secondAnnualDayRaw = "15"
                            }
                        )
                    }
                }

                SheetSegmentedToggle(
                    leftLabel = "Ingreso",
                    rightLabel = "Gasto",
                    isLeftSelected = kind == "INCOME",
                    onSelectLeft = { kind = "INCOME" },
                    onSelectRight = { kind = "EXPENSE" }
                )
            }

            FinanzaTextField(
                value = title,
                onValueChange = { title = it },
                label = "Concepto",
                placeholder = when {
                    frequency == "ONCE" && kind == "INCOME" -> "Ej. Bono, Pago cliente, Venta"
                    frequency == "ONCE" -> "Ej. Matrícula, Cuota única, Impuesto"
                    frequency == "SEMI_ANNUAL" -> "Ej. Gratificación, CTS, Bono semestral"
                    kind == "INCOME" -> "Ej. Sueldo, Honorarios"
                    else -> "Ej. Alquiler, Internet, Luz"
                }
            )

            SheetSectionLabel("Frecuencia")
            FinanzaFilterChipsRow(
                options = listOf(
                    "ONCE" to "Una sola vez",
                    "SEMI_MONTHLY" to "Quincenal (2/mes)",
                    "SEMI_ANNUAL" to "2 veces al año",
                    "MONTHLY" to "Mensual",
                    "BIWEEKLY" to "Cada 15 días",
                    "WEEKLY" to "Semanal",
                    "DAILY" to "Diario",
                    "YEARLY" to "Anual"
                ),
                selected = frequency,
                onSelect = { nextFreq ->
                    frequency = nextFreq
                    if (nextFreq == "SEMI_MONTHLY" && initialItem?.frequency != "SEMI_MONTHLY") {
                        useEndOfMonth = true
                    }
                }
            )

            when (frequency) {
                "ONCE" -> {
                    FinanzaTextField(
                        value = firstAmountRaw,
                        onValueChange = { firstAmountRaw = it },
                        label = "Monto único",
                        placeholder = "1500",
                        keyboardType = KeyboardType.Decimal
                    )

                    SheetSectionLabel("Fecha única de ejecución")

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showDatePicker = true },
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF4F8FF),
                        border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(Color(0xFF02113B), Color(0xFF0047BA)))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = DateTimeUtils.formatLocalDate(oneTimeDate.toString()),
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF061B4E)
                                    )
                                    Text(
                                        text = formatDaysUntilChip(oneTimeDate),
                                        fontSize = 11.sp,
                                        color = Color(0xFF1F74E6),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFDCE7FA))
                            ) {
                                Text(
                                    text = "Elegir fecha",
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF03236B),
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    val today = LocalDate.now()
                    val quickDateOptions = listOf(
                        "Hoy" to today,
                        "Mañana" to today.plusDays(1),
                        "Día 10" to nextOccurrenceOfDay(today, 10),
                        "Día 15" to nextOccurrenceOfDay(today, 15),
                        "Fin de mes" to YearMonth.from(today).atEndOfMonth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickDateOptions) { (label, dateVal) ->
                            QuickPresetChip(
                                label = label,
                                selected = oneTimeDate == dateVal,
                                onClick = { oneTimeDate = dateVal }
                            )
                        }
                    }

                    val parsedOnceAmt = ValidationUtils.parsePositiveAmount(firstAmountRaw)
                    if (parsedOnceAmt != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF02113B), Color(0xFF03236B), Color(0xFF0047BA))
                                    )
                                )
                                .padding(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "EJECUCIÓN ÚNICA",
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = Color(0xFF93C5FD)
                                    )
                                    Text(
                                        text = CurrencyFormatter.format(parsedOnceAmt, selectedCurrency),
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (kind == "INCOME") Color(0xFF6EE7B7) else Color(0xFFFDA4AF)
                                    )
                                }
                                Text(
                                    text = "Se registrará el ${DateTimeUtils.formatLocalDate(oneTimeDate.toString())} y luego se desactivará automáticamente.",
                                    fontSize = 11.5.sp,
                                    color = Color.White.copy(alpha = 0.90f),
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                "SEMI_MONTHLY" -> {
                    SheetSectionLabel("Cómo dividir las 2 quincenas")
                    SheetSegmentedToggle(
                        leftLabel = "Montos exactos",
                        rightLabel = "Por porcentaje (%)",
                        isLeftSelected = inputMode == SemiMonthlyInputMode.AMOUNTS,
                        onSelectLeft = {
                            inputMode = SemiMonthlyInputMode.AMOUNTS
                            if (computedSemiMonthly != null) {
                                firstAmountRaw = computedSemiMonthly.first.stripTrailingZeros().toPlainString()
                                secondAmountRaw = computedSemiMonthly.second.stripTrailingZeros().toPlainString()
                            }
                        },
                        onSelectRight = {
                            inputMode = SemiMonthlyInputMode.PERCENTAGE
                            if (computedSemiMonthly != null) {
                                monthlyTotalRaw = computedSemiMonthly.first.add(computedSemiMonthly.second).stripTrailingZeros().toPlainString()
                                firstPercentRaw = computedSemiMonthly.third.stripTrailingZeros().toPlainString()
                            }
                        }
                    )

                    if (inputMode == SemiMonthlyInputMode.AMOUNTS) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FinanzaTextField(
                                value = firstAmountRaw,
                                onValueChange = { firstAmountRaw = it },
                                label = "1ra quincena",
                                placeholder = "1200",
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.weight(1f)
                            )
                            FinanzaTextField(
                                value = secondAmountRaw,
                                onValueChange = { secondAmountRaw = it },
                                label = "2da quincena",
                                placeholder = "1590",
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        FinanzaTextField(
                            value = monthlyTotalRaw,
                            onValueChange = { monthlyTotalRaw = it },
                            label = "Sueldo / monto total al mes",
                            placeholder = "2790",
                            keyboardType = KeyboardType.Decimal
                        )
                        FinanzaTextField(
                            value = firstPercentRaw,
                            onValueChange = { firstPercentRaw = it },
                            label = "% en la 1ra quincena (el resto va a fin de mes)",
                            placeholder = "43",
                            keyboardType = KeyboardType.Decimal
                        )
                        FinanzaFilterChipsRow(
                            options = listOf("40" to "40% / 60%", "45" to "45% / 55%", "50" to "50% / 50%"),
                            selected = firstPercentRaw,
                            onSelect = { firstPercentRaw = it }
                        )
                    }

                    SheetSectionLabel("Fechas de cada mes")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FinanzaTextField(
                            value = firstDayRaw,
                            onValueChange = { txt -> firstDayRaw = txt.filter { it.isDigit() }.take(2) },
                            label = "Día 1ra quincena",
                            placeholder = "14",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Accesos rápidos",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("14", "15").forEach { presetDay ->
                                    val selected = firstDayRaw == presetDay
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { firstDayRaw = presetDay },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) Color(0xFF061B4E) else Color(0xFFF2F6FE),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) Color(0xFF061B4E) else Color(0xFFDCE7FA)
                                        )
                                    ) {
                                        Text(
                                            text = "Día $presetDay",
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.White else Color(0xFF03236B),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SheetSegmentedToggle(
                        leftLabel = "2da: Fin de mes (28/30/31)",
                        rightLabel = "2da: Día fijo",
                        isLeftSelected = useEndOfMonth,
                        onSelectLeft = { useEndOfMonth = true },
                        onSelectRight = { useEndOfMonth = false }
                    )

                    if (!useEndOfMonth) {
                        FinanzaTextField(
                            value = secondDayRaw,
                            onValueChange = { txt -> secondDayRaw = txt.filter { it.isDigit() }.take(2) },
                            label = "Día 2da quincena (ej. 28 o 30)",
                            placeholder = "30",
                            keyboardType = KeyboardType.Number
                        )
                    }

                    val d1Int = firstDayRaw.toIntOrNull()?.coerceIn(1, 28) ?: 14
                    val d2Int = if (useEndOfMonth) null else secondDayRaw.toIntOrNull()?.coerceIn(2, 31)
                    if (computedSemiMonthly != null) {
                        val (amt1, amt2, pct1) = computedSemiMonthly
                        val pct2 = BigDecimal("100").subtract(pct1).setScale(2, RoundingMode.HALF_UP)
                        val previewPair = previewNextTwoSemiMonthlyDates(
                            referenceDate = LocalDate.now(),
                            firstDay = d1Int,
                            secondDay = d2Int,
                            endOfMonth = useEndOfMonth,
                            firstAmount = amt1,
                            secondAmount = amt2
                        )
                        MidnightSplitPreviewCard(
                            eyebrow = "VISTA PREVIA MENSUAL",
                            totalFormatted = CurrencyFormatter.format(amt1.add(amt2), selectedCurrency),
                            line1 = "• Día $d1Int (${pct1.stripTrailingZeros().toPlainString()}%): ${CurrencyFormatter.format(amt1, selectedCurrency)}",
                            line2 = "• ${if (useEndOfMonth) "Fin de mes" else "Día ${d2Int ?: 30}"} (${pct2.stripTrailingZeros().toPlainString()}%): ${CurrencyFormatter.format(amt2, selectedCurrency)}",
                            nextDatesText = "Próximas fechas: ${previewPair.first} → ${previewPair.second}"
                        )
                    }
                }

                "SEMI_ANNUAL" -> {
                    SheetSectionLabel("Plantilla anual (2 partes al año)")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickPresetChip(
                            label = "Grati (Jul / Dic)",
                            selected = firstAnnualMonth == 7 && secondAnnualMonth == 12 && firstAnnualDayRaw == "15" && secondAnnualDayRaw == "15",
                            onClick = {
                                if (title.isBlank() || title == "CTS") title = "Gratificación"
                                firstAnnualMonth = 7
                                firstAnnualDayRaw = "15"
                                secondAnnualMonth = 12
                                secondAnnualDayRaw = "15"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickPresetChip(
                            label = "CTS (May / Nov)",
                            selected = firstAnnualMonth == 5 && secondAnnualMonth == 11 && firstAnnualDayRaw == "15" && secondAnnualDayRaw == "15",
                            onClick = {
                                if (title.isBlank() || title == "Gratificación") title = "CTS"
                                firstAnnualMonth = 5
                                firstAnnualDayRaw = "15"
                                secondAnnualMonth = 11
                                secondAnnualDayRaw = "15"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    SheetSegmentedToggle(
                        leftLabel = "Mismo monto ambas",
                        rightLabel = "Montos distintos",
                        isLeftSelected = semiAnnualSameAmount,
                        onSelectLeft = { semiAnnualSameAmount = true },
                        onSelectRight = {
                            semiAnnualSameAmount = false
                            if (secondAmountRaw.isBlank()) secondAmountRaw = firstAmountRaw
                        }
                    )

                    if (semiAnnualSameAmount) {
                        FinanzaTextField(
                            value = firstAmountRaw,
                            onValueChange = { firstAmountRaw = it },
                            label = "Monto de cada parte",
                            placeholder = "2790",
                            keyboardType = KeyboardType.Decimal
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FinanzaTextField(
                                value = firstAmountRaw,
                                onValueChange = { firstAmountRaw = it },
                                label = "1ra parte (${shortSpanishMonth(firstAnnualMonth)})",
                                placeholder = "2790",
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.weight(1f)
                            )
                            FinanzaTextField(
                                value = secondAmountRaw,
                                onValueChange = { secondAmountRaw = it },
                                label = "2da parte (${shortSpanishMonth(secondAnnualMonth)})",
                                placeholder = "2790",
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    SheetSectionLabel("Fechas de ambas partes del año")
                    AnnualMonthDayPickerRow(
                        partLabel = "1ra parte",
                        month = firstAnnualMonth,
                        dayRaw = firstAnnualDayRaw,
                        onMonthChange = { firstAnnualMonth = it },
                        onDayChange = { firstAnnualDayRaw = it.filter { c -> c.isDigit() }.take(2) }
                    )
                    AnnualMonthDayPickerRow(
                        partLabel = "2da parte",
                        month = secondAnnualMonth,
                        dayRaw = secondAnnualDayRaw,
                        onMonthChange = { secondAnnualMonth = it },
                        onDayChange = { secondAnnualDayRaw = it.filter { c -> c.isDigit() }.take(2) }
                    )

                    val d1Int = firstAnnualDayRaw.toIntOrNull()?.coerceIn(1, 31) ?: 15
                    val d2Int = secondAnnualDayRaw.toIntOrNull()?.coerceIn(1, 31) ?: 15
                    if (computedSemiAnnual != null &&
                        (secondAnnualMonth > firstAnnualMonth || (secondAnnualMonth == firstAnnualMonth && d2Int > d1Int))
                    ) {
                        val (amt1, amt2, pct1) = computedSemiAnnual
                        val pct2 = BigDecimal("100").subtract(pct1).setScale(2, RoundingMode.HALF_UP)
                        val previewPair = previewNextTwoSemiAnnualDates(
                            referenceDate = LocalDate.now(),
                            firstMonth = firstAnnualMonth,
                            firstDay = d1Int,
                            secondMonth = secondAnnualMonth,
                            secondDay = d2Int,
                            firstAmount = amt1,
                            secondAmount = amt2
                        )
                        MidnightSplitPreviewCard(
                            eyebrow = "TOTAL ANUAL (2 PARTES)",
                            totalFormatted = CurrencyFormatter.format(amt1.add(amt2), selectedCurrency),
                            line1 = "• $d1Int ${shortSpanishMonth(firstAnnualMonth)} (${pct1.stripTrailingZeros().toPlainString()}%): ${CurrencyFormatter.format(amt1, selectedCurrency)}",
                            line2 = "• $d2Int ${shortSpanishMonth(secondAnnualMonth)} (${pct2.stripTrailingZeros().toPlainString()}%): ${CurrencyFormatter.format(amt2, selectedCurrency)}",
                            nextDatesText = "Próximas fechas: ${previewPair.first} → ${previewPair.second}"
                        )
                    }
                }

                else -> {
                    FinanzaTextField(
                        value = firstAmountRaw,
                        onValueChange = { firstAmountRaw = it },
                        label = "Monto",
                        placeholder = "0.00",
                        keyboardType = KeyboardType.Decimal
                    )

                    if (frequency == "MONTHLY") {
                        SheetSegmentedToggle(
                            leftLabel = "Día fijo del mes",
                            rightLabel = "Fin de mes (28/30/31)",
                            isLeftSelected = !useEndOfMonth,
                            onSelectLeft = { useEndOfMonth = false },
                            onSelectRight = { useEndOfMonth = true }
                        )
                        if (!useEndOfMonth) {
                            FinanzaTextField(
                                value = monthlyDayRaw,
                                onValueChange = { txt -> monthlyDayRaw = txt.filter { it.isDigit() }.take(2) },
                                label = "Día de cada mes (1 al 31)",
                                placeholder = "15",
                                keyboardType = KeyboardType.Number
                            )
                        }
                    } else if (!isEditing) {
                        FinanzaTextField(
                            value = startDate,
                            onValueChange = { startDate = it },
                            label = "Fecha de inicio (YYYY-MM-DD)"
                        )
                        if (frequency == "BIWEEKLY") {
                            val parsedStart = runCatching { LocalDate.parse(startDate.trim()) }.getOrNull()
                            if (parsedStart != null) {
                                val next1 = parsedStart.plusDays(15)
                                val next2 = parsedStart.plusDays(30)
                                Text(
                                    text = "Se repetirá cada 15 días · Siguientes: ${DateTimeUtils.formatLocalDate(next1.toString())} y ${DateTimeUtils.formatLocalDate(next2.toString())}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF1F74E6)
                                )
                            }
                        }
                    } else if (frequency == "BIWEEKLY") {
                        Text(
                            text = "Se repetirá automáticamente cada 15 días a partir de la próxima ejecución.",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1F74E6)
                        )
                    }
                }
            }

            if (accounts.isNotEmpty()) {
                SheetSectionLabel("Cuenta")
                FinanzaFilterChipsRow(
                    options = accounts.map { it.id to it.name },
                    selected = accId ?: -1L,
                    onSelect = { accId = it }
                )
            }

            if (filteredCats.isNotEmpty()) {
                SheetSectionLabel("Categoría")
                FinanzaFilterChipsRow(
                    options = filteredCats.map { it.id to it.name },
                    selected = catId ?: -1L,
                    onSelect = { catId = it }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            MidnightGradientPillButton(
                text = if (isEditing) "Guardar cambios" else "Guardar programación",
                enabled = !isSubmitting,
                loading = isSubmitting,
                onClick = {
                    val today = LocalDate.now()
                    val submission = when (frequency) {
                        "ONCE" -> RecurringFormSubmission(
                            kind = kind,
                            accountId = accId,
                            categoryId = catId,
                            title = title,
                            rawAmount = firstAmountRaw,
                            rawSecondAmount = null,
                            frequency = "ONCE",
                            firstDayOfMonth = null,
                            firstMonthOfYear = null,
                            secondDayOfMonth = null,
                            secondMonthOfYear = null,
                            endOfMonth = false,
                            firstSplitPercentage = null,
                            startDate = oneTimeDate.toString()
                        )
                        "SEMI_MONTHLY" -> {
                            val amt1Str = computedSemiMonthly?.first?.toPlainString() ?: firstAmountRaw
                            val amt2Str = computedSemiMonthly?.second?.toPlainString() ?: secondAmountRaw
                            val pct = computedSemiMonthly?.third
                            val d1 = firstDayRaw.toIntOrNull()
                            val d2 = if (useEndOfMonth) null else secondDayRaw.toIntOrNull()
                            RecurringFormSubmission(
                                kind = kind,
                                accountId = accId,
                                categoryId = catId,
                                title = title,
                                rawAmount = amt1Str,
                                rawSecondAmount = amt2Str,
                                frequency = "SEMI_MONTHLY",
                                firstDayOfMonth = d1,
                                firstMonthOfYear = null,
                                secondDayOfMonth = d2,
                                secondMonthOfYear = null,
                                endOfMonth = useEndOfMonth,
                                firstSplitPercentage = pct,
                                startDate = today.toString()
                            )
                        }
                        "SEMI_ANNUAL" -> {
                            val amt1Str = computedSemiAnnual?.first?.toPlainString() ?: firstAmountRaw
                            val amt2Str = if (semiAnnualSameAmount) amt1Str else (computedSemiAnnual?.second?.toPlainString() ?: secondAmountRaw)
                            val pct = computedSemiAnnual?.third
                            RecurringFormSubmission(
                                kind = kind,
                                accountId = accId,
                                categoryId = catId,
                                title = title,
                                rawAmount = amt1Str,
                                rawSecondAmount = amt2Str,
                                frequency = "SEMI_ANNUAL",
                                firstDayOfMonth = firstAnnualDayRaw.toIntOrNull(),
                                firstMonthOfYear = firstAnnualMonth,
                                secondDayOfMonth = secondAnnualDayRaw.toIntOrNull(),
                                secondMonthOfYear = secondAnnualMonth,
                                endOfMonth = false,
                                firstSplitPercentage = pct,
                                startDate = today.toString()
                            )
                        }
                        "MONTHLY" -> {
                            val dayInt = if (useEndOfMonth) null else monthlyDayRaw.toIntOrNull()
                            RecurringFormSubmission(
                                kind = kind,
                                accountId = accId,
                                categoryId = catId,
                                title = title,
                                rawAmount = firstAmountRaw,
                                rawSecondAmount = null,
                                frequency = "MONTHLY",
                                firstDayOfMonth = dayInt,
                                firstMonthOfYear = null,
                                secondDayOfMonth = null,
                                secondMonthOfYear = null,
                                endOfMonth = useEndOfMonth,
                                firstSplitPercentage = null,
                                startDate = today.toString()
                            )
                        }
                        else -> RecurringFormSubmission(
                            kind = kind,
                            accountId = accId,
                            categoryId = catId,
                            title = title,
                            rawAmount = firstAmountRaw,
                            rawSecondAmount = null,
                            frequency = frequency,
                            firstDayOfMonth = null,
                            firstMonthOfYear = null,
                            secondDayOfMonth = null,
                            secondMonthOfYear = null,
                            endOfMonth = false,
                            firstSplitPercentage = null,
                            startDate = startDate
                        )
                    }
                    onSubmit(submission)
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun MidnightSplitPreviewCard(
    eyebrow: String,
    totalFormatted: String,
    line1: String,
    line2: String,
    nextDatesText: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF02113B), Color(0xFF03236B), Color(0xFF0047BA))
                )
            )
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = eyebrow,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = Color(0xFF93C5FD)
                )
                Text(
                    text = totalFormatted,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF6EE7B7)
                )
            }
            Text(text = line1, fontSize = 12.sp, color = Color.White.copy(alpha = 0.92f))
            Text(text = line2, fontSize = 12.sp, color = Color.White.copy(alpha = 0.92f))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White.copy(alpha = 0.12f)
            ) {
                Text(
                    text = nextDatesText,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) Color(0xFF061B4E) else Color(0xFFF2F6FE),
        border = BorderStroke(1.dp, if (selected) Color(0xFF061B4E) else Color(0xFFDCE7FA))
    ) {
        Text(
            text = label,
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else Color(0xFF03236B),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun AnnualMonthDayPickerRow(
    partLabel: String,
    month: Int,
    dayRaw: String,
    onMonthChange: (Int) -> Unit,
    onDayChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val monthNames = remember {
        listOf(
            1 to "Enero", 2 to "Febrero", 3 to "Marzo", 4 to "Abril",
            5 to "Mayo", 6 to "Junio", 7 to "Julio", 8 to "Agosto",
            9 to "Septiembre", 10 to "Octubre", 11 to "Noviembre", 12 to "Diciembre"
        )
    }
    val selectedMonthName = monthNames.firstOrNull { it.first == month }?.second ?: "Julio"

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.weight(1.35f)) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { expanded = true },
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFF4F8FF),
                border = BorderStroke(1.dp, Color(0xFFDCE7FA))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Mes $partLabel",
                            fontSize = 10.sp,
                            color = Color(0xFF64748B),
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = selectedMonthName,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF061B4E)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Elegir mes",
                        tint = Color(0xFF03236B),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = Color.White
            ) {
                monthNames.forEach { (mNum, mName) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = mName,
                                fontWeight = if (mNum == month) FontWeight.Bold else FontWeight.Normal,
                                color = if (mNum == month) Color(0xFF0047BA) else Color(0xFF061B4E)
                            )
                        },
                        onClick = {
                            onMonthChange(mNum)
                            expanded = false
                        }
                    )
                }
            }
        }

        FinanzaTextField(
            value = dayRaw,
            onValueChange = onDayChange,
            label = "Día",
            placeholder = "15",
            keyboardType = KeyboardType.Number,
            modifier = Modifier.weight(0.65f)
        )
    }
}

@Composable
private fun SheetSectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = FinanzaDisplayFontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF061B4E)
    )
}

@Composable
private fun SheetSegmentedToggle(
    leftLabel: String,
    rightLabel: String,
    isLeftSelected: Boolean,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit
) {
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
            listOf(
                Triple(leftLabel, isLeftSelected, onSelectLeft),
                Triple(rightLabel, !isLeftSelected, onSelectRight)
            ).forEach { (label, active, onClick) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (active) {
                                Modifier.background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF02113B), Color(0xFF0047BA))
                                    )
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable(onClick = onClick)
                        .padding(vertical = 9.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (active) Color.White else Color(0xFF475569),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun buildTwoToneMoney(
    formatted: String,
    primaryColor: Color,
    decimalAlpha: Float
) = buildAnnotatedString {
    val dotIndex = formatted.lastIndexOf('.')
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

private fun nextOccurrenceOfDay(reference: LocalDate, day: Int): LocalDate {
    val ym = YearMonth.from(reference)
    val thisMonth = ym.atDay(day.coerceIn(1, ym.lengthOfMonth()))
    return if (!thisMonth.isBefore(reference)) {
        thisMonth
    } else {
        val nextYm = ym.plusMonths(1)
        nextYm.atDay(day.coerceIn(1, nextYm.lengthOfMonth()))
    }
}

private fun formatDaysUntilChip(targetDate: LocalDate): String {
    val days = ChronoUnit.DAYS.between(LocalDate.now(), targetDate)
    return when {
        days < 0 -> "Pendiente"
        days == 0L -> "Hoy"
        days == 1L -> "Mañana"
        else -> "En $days días"
    }
}

private fun shortSpanishMonth(month: Int): String = when (month) {
    1 -> "Ene"
    2 -> "Feb"
    3 -> "Mar"
    4 -> "Abr"
    5 -> "May"
    6 -> "Jun"
    7 -> "Jul"
    8 -> "Ago"
    9 -> "Sep"
    10 -> "Oct"
    11 -> "Nov"
    12 -> "Dic"
    else -> month.toString()
}

internal fun formatScheduleAmountSubtitle(item: RecurringItem): String = when {
    item.frequency == "ONCE" -> if (item.kind == "INCOME") "ingreso único" else "pago único"
    item.frequency == "SEMI_MONTHLY" -> "próxima cuota"
    item.frequency == "SEMI_ANNUAL" -> "próxima parte"
    else -> formatUnitPeriod(item.frequency)
}

private fun formatUnitPeriod(frequency: String): String = when (frequency) {
    "ONCE" -> "1 sola vez"
    "MONTHLY" -> "al mes"
    "BIWEEKLY" -> "cada 15 días"
    "WEEKLY" -> "por semana"
    "DAILY" -> "al día"
    "SEMI_ANNUAL" -> "total / año"
    "YEARLY" -> "al año"
    else -> "por ciclo"
}

internal fun RecurringItem.projectedMonthlyAmount(): BigDecimal = when (frequency) {
    "ONCE" -> BigDecimal.ZERO
    "SEMI_MONTHLY" -> amount.add(secondAmount ?: amount)
    "SEMI_ANNUAL" -> amount.add(secondAmount ?: amount).divide(BigDecimal("12"), 2, RoundingMode.HALF_UP)
    "BIWEEKLY" -> amount.multiply(BigDecimal("2"))
    "WEEKLY" -> amount.multiply(BigDecimal("4"))
    "DAILY" -> amount.multiply(BigDecimal("30"))
    "YEARLY" -> amount.divide(BigDecimal("12"), 2, RoundingMode.HALF_UP)
    else -> amount
}

private fun formatFrequencySummary(item: RecurringItem): String = when (item.frequency) {
    "ONCE" -> "Una sola vez"
    "SEMI_MONTHLY" -> {
        val d1 = item.firstDayOfMonth ?: 15
        val d2 = if (item.endOfMonth || item.secondDayOfMonth == null) "Fin de mes" else "Día ${item.secondDayOfMonth}"
        "Quincenal · Día $d1 y $d2"
    }
    "SEMI_ANNUAL" -> {
        val d1 = "${item.firstDayOfMonth ?: 15} ${shortSpanishMonth(item.firstMonthOfYear ?: 7)}"
        val d2 = "${item.secondDayOfMonth ?: 15} ${shortSpanishMonth(item.secondMonthOfYear ?: 12)}"
        "2 veces/año · $d1 y $d2"
    }
    "MONTHLY" -> {
        when {
            item.endOfMonth -> "Mensual · Fin de mes"
            item.firstDayOfMonth != null -> "Mensual · Día ${item.firstDayOfMonth}"
            else -> "Mensual"
        }
    }
    "BIWEEKLY" -> "Quincenal · Cada 15 días"
    "WEEKLY" -> "Semanal"
    "DAILY" -> "Diario"
    "YEARLY" -> "Anual"
    else -> item.frequency
}

private fun isNextExecutionSecondMonthlySlot(item: RecurringItem): Boolean {
    if (item.frequency != "SEMI_MONTHLY") return false
    val next = runCatching { LocalDate.parse(item.nextExecutionDate) }.getOrNull() ?: return false
    val ym = YearMonth.from(next)
    val d1 = ym.atDay((item.firstDayOfMonth ?: 15).coerceIn(1, ym.lengthOfMonth()))
    val d2 = if (item.endOfMonth || item.secondDayOfMonth == null) {
        ym.atEndOfMonth()
    } else {
        ym.atDay(item.secondDayOfMonth.coerceIn(1, ym.lengthOfMonth()))
    }
    return next == d2 && d2 != d1
}

private fun isNextExecutionSecondAnnualSlot(item: RecurringItem): Boolean {
    if (item.frequency != "SEMI_ANNUAL") return false
    val next = runCatching { LocalDate.parse(item.nextExecutionDate) }.getOrNull() ?: return false
    val m1 = item.firstMonthOfYear ?: 7
    val d1 = item.firstDayOfMonth ?: 15
    val m2 = item.secondMonthOfYear ?: 12
    val d2 = item.secondDayOfMonth ?: 15
    val ym1 = YearMonth.of(next.year, m1.coerceIn(1, 12))
    val ym2 = YearMonth.of(next.year, m2.coerceIn(1, 12))
    val firstDate = ym1.atDay(d1.coerceIn(1, ym1.lengthOfMonth()))
    val secondDate = ym2.atDay(d2.coerceIn(1, ym2.lengthOfMonth()))
    return next == secondDate && secondDate != firstDate
}

private fun previewNextTwoSemiMonthlyDates(
    referenceDate: LocalDate,
    firstDay: Int,
    secondDay: Int?,
    endOfMonth: Boolean,
    firstAmount: BigDecimal,
    secondAmount: BigDecimal
): Pair<String, String> {
    val fmt = DateTimeFormatter.ofPattern("dd MMM", Locale.forLanguageTag("es-PE"))
    val ym = YearMonth.from(referenceDate)
    val d1 = ym.atDay(firstDay.coerceIn(1, ym.lengthOfMonth()))
    val d2 = if (endOfMonth || secondDay == null) ym.atEndOfMonth() else ym.atDay(secondDay.coerceIn(1, ym.lengthOfMonth()))

    val (firstNextDate, firstNextIsSecond) = when {
        !referenceDate.isAfter(d1) -> d1 to false
        !referenceDate.isAfter(d2) -> d2 to true
        else -> ym.plusMonths(1).atDay(firstDay.coerceIn(1, ym.plusMonths(1).lengthOfMonth())) to false
    }

    val secondNextDate = if (!firstNextIsSecond) {
        val nextYm = YearMonth.from(firstNextDate)
        if (endOfMonth || secondDay == null) nextYm.atEndOfMonth() else nextYm.atDay(secondDay.coerceIn(1, nextYm.lengthOfMonth()))
    } else {
        val nextYm = YearMonth.from(firstNextDate).plusMonths(1)
        nextYm.atDay(firstDay.coerceIn(1, nextYm.lengthOfMonth()))
    }

    val amt1 = if (firstNextIsSecond) secondAmount else firstAmount
    val amt2 = if (firstNextIsSecond) firstAmount else secondAmount
    val s1 = "${fmt.format(firstNextDate).replace(".", "")} (${amt1.stripTrailingZeros().toPlainString()})"
    val s2 = "${fmt.format(secondNextDate).replace(".", "")} (${amt2.stripTrailingZeros().toPlainString()})"
    return s1 to s2
}

private fun previewNextTwoSemiAnnualDates(
    referenceDate: LocalDate,
    firstMonth: Int,
    firstDay: Int,
    secondMonth: Int,
    secondDay: Int,
    firstAmount: BigDecimal,
    secondAmount: BigDecimal
): Pair<String, String> {
    val fmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("es-PE"))
    val y = referenceDate.year
    val ym1 = YearMonth.of(y, firstMonth.coerceIn(1, 12))
    val ym2 = YearMonth.of(y, secondMonth.coerceIn(1, 12))
    val d1 = ym1.atDay(firstDay.coerceIn(1, ym1.lengthOfMonth()))
    val d2 = ym2.atDay(secondDay.coerceIn(1, ym2.lengthOfMonth()))

    val (firstNextDate, firstNextIsSecond) = when {
        !referenceDate.isAfter(d1) -> d1 to false
        !referenceDate.isAfter(d2) -> d2 to true
        else -> {
            val nextYm1 = YearMonth.of(y + 1, firstMonth.coerceIn(1, 12))
            nextYm1.atDay(firstDay.coerceIn(1, nextYm1.lengthOfMonth())) to false
        }
    }

    val secondNextDate = if (!firstNextIsSecond) {
        val nextYm2 = YearMonth.of(firstNextDate.year, secondMonth.coerceIn(1, 12))
        nextYm2.atDay(secondDay.coerceIn(1, nextYm2.lengthOfMonth()))
    } else {
        val nextYm1 = YearMonth.of(firstNextDate.year + 1, firstMonth.coerceIn(1, 12))
        nextYm1.atDay(firstDay.coerceIn(1, nextYm1.lengthOfMonth()))
    }

    val amt1 = if (firstNextIsSecond) secondAmount else firstAmount
    val amt2 = if (firstNextIsSecond) firstAmount else secondAmount
    val s1 = "${fmt.format(firstNextDate).replace(".", "")} (${amt1.stripTrailingZeros().toPlainString()})"
    val s2 = "${fmt.format(secondNextDate).replace(".", "")} (${amt2.stripTrailingZeros().toPlainString()})"
    return s1 to s2
}
