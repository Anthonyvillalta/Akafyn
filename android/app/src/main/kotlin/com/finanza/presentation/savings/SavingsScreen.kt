package com.finanza.presentation.savings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.common.DateTimeUtils
import com.finanza.core.common.UiState
import com.finanza.core.common.ValidationUtils
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaIceBlue
import com.finanza.core.designsystem.theme.FinanzaIncomeGreen
import com.finanza.core.designsystem.theme.FinanzaIncomeSoft
import com.finanza.core.designsystem.theme.FinanzaOrange
import com.finanza.core.designsystem.theme.FinanzaRoyalBlue
import com.finanza.core.designsystem.theme.FinanzaRoyalBlueDark
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.Account
import com.finanza.domain.model.SavingsContribution
import com.finanza.domain.model.SavingsGoal
import com.finanza.presentation.dashboard.parseSafeColor
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.ceil

// Paleta ejecutiva Akafyn 2026
private val SavingsMidnightDeep = Color(0xFF02113B)
private val SavingsMidnightNavy = Color(0xFF03236B)
private val SavingsCobalt = Color(0xFF0047BA)
private val SavingsAzure = Color(0xFF1F74E6)
private val SavingsSkyGlow = Color(0xFF4CA2FF)
private val SavingsInkTitle = Color(0xFF061B4E)
private val SavingsInkMuted = Color(0xFF52668A)
private val SavingsCardBorder = Color(0xFFE2ECFA)
private val SavingsSoftBg = Color(0xFFF5F9FF)

internal data class SavingsGoalTemplate(
    val shortLabel: String,
    val fullName: String,
    val tagline: String,
    val suggestedTarget: String,
    val suggestedMonths: Long,
    val colorHex: String,
    val icon: ImageVector
)

private val savingsGoalTemplates = listOf(
    SavingsGoalTemplate(
        shortLabel = "Emergencia",
        fullName = "Fondo de emergencia",
        tagline = "3 meses de tranquilidad",
        suggestedTarget = "3000",
        suggestedMonths = 6,
        colorHex = "#10B981",
        icon = Icons.Rounded.Shield
    ),
    SavingsGoalTemplate(
        shortLabel = "Viaje",
        fullName = "Viaje soñado",
        tagline = "Escapada o vacaciones",
        suggestedTarget = "2500",
        suggestedMonths = 6,
        colorHex = "#0EA5E9",
        icon = Icons.Rounded.FlightTakeoff
    ),
    SavingsGoalTemplate(
        shortLabel = "Auto",
        fullName = "Auto o moto",
        tagline = "Cuota inicial o renovación",
        suggestedTarget = "8000",
        suggestedMonths = 12,
        colorHex = "#0047BA",
        icon = Icons.Rounded.DirectionsCar
    ),
    SavingsGoalTemplate(
        shortLabel = "Estudios",
        fullName = "Estudios",
        tagline = "Cursos, diplomado o posgrado",
        suggestedTarget = "2000",
        suggestedMonths = 6,
        colorHex = "#7C3AED",
        icon = Icons.Rounded.School
    ),
    SavingsGoalTemplate(
        shortLabel = "Tecnología",
        fullName = "Renovar tecnología",
        tagline = "Laptop, celular o equipo",
        suggestedTarget = "3500",
        suggestedMonths = 3,
        colorHex = "#F59E0B",
        icon = Icons.Rounded.LaptopMac
    ),
    SavingsGoalTemplate(
        shortLabel = "Hogar",
        fullName = "Hogar o depa",
        tagline = "Equipamiento o cuota inicial",
        suggestedTarget = "5000",
        suggestedMonths = 12,
        colorHex = "#E11D48",
        icon = Icons.Rounded.Home
    )
)

private val savingsColorSwatches = listOf(
    "#0047BA" to "Cobalto",
    "#10B981" to "Esmeralda",
    "#0EA5E9" to "Cielo",
    "#7C3AED" to "Violeta",
    "#F59E0B" to "Ámbar",
    "#E11D48" to "Rubí"
)

/**
 * Calcula el aporte mensual estimado para cumplir la meta a tiempo antes de [targetDate].
 * Retorna `null` si el monto no es positivo o si la fecha límite no es futura.
 */
internal fun estimateMonthlySavingsPace(
    targetAmount: BigDecimal?,
    targetDate: LocalDate?,
    today: LocalDate = LocalDate.now()
): BigDecimal? {
    if (targetAmount == null || targetAmount <= BigDecimal.ZERO || targetDate == null) return null
    val days = ChronoUnit.DAYS.between(today, targetDate)
    if (days <= 0L) return null
    val months = ceil(days / 30.0).toLong().coerceAtLeast(1L)
    return targetAmount.divide(BigDecimal.valueOf(months), 2, RoundingMode.CEILING)
}

private fun resolveGoalIcon(name: String): ImageVector {
    val n = name.lowercase(Locale.forLanguageTag("es-PE"))
    return when {
        "emerg" in n || "salud" in n || "seguro" in n -> Icons.Rounded.Shield
        "viaj" in n || "vacac" in n || "vuel" in n -> Icons.Rounded.FlightTakeoff
        "auto" in n || "carro" in n || "moto" in n -> Icons.Rounded.DirectionsCar
        "estud" in n || "curso" in n || "maestr" in n || "univ" in n -> Icons.Rounded.School
        "lap" in n || "pc" in n || "cel" in n || "tecno" in n || "iphone" in n -> Icons.Rounded.LaptopMac
        "casa" in n || "depa" in n || "hogar" in n -> Icons.Rounded.Home
        else -> Icons.Rounded.Savings
    }
}

private fun formatShortSpanishDate(date: LocalDate): String {
    val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-PE"))
    return date.format(fmt)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsScreen(
    onBack: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    viewModel: SavingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors

    var showCreateSheet by remember { mutableStateOf(false) }
    var preselectedTemplate by remember { mutableStateOf<SavingsGoalTemplate?>(null) }
    var movementDialogGoal by remember { mutableStateOf<Pair<SavingsGoal, Boolean>?>(null) }

    fun openCreateGoal(template: SavingsGoalTemplate? = null) {
        preselectedTemplate = template
        showCreateSheet = true
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            if (eff is SavingsEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                if (!state.isSubmitting) {
                    showCreateSheet = false
                    preselectedTemplate = null
                }
            },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            CreateGoalSheetContent(
                initialTemplate = preselectedTemplate,
                accounts = state.accounts,
                isSubmitting = state.isSubmitting,
                onDismiss = {
                    if (!state.isSubmitting) {
                        showCreateSheet = false
                        preselectedTemplate = null
                    }
                },
                onSave = { name, target, accId, date, colorHex ->
                    viewModel.createGoal(name, target, accId, date, colorHex) {
                        showCreateSheet = false
                        preselectedTemplate = null
                    }
                }
            )
        }
    }

    if (movementDialogGoal != null) {
        val (goal, isContribute) = movementDialogGoal!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!state.isSubmitting) movementDialogGoal = null },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            GoalMovementSheetContent(
                goal = goal,
                isContribute = isContribute,
                accounts = state.accounts,
                isSubmitting = state.isSubmitting,
                onDismiss = { if (!state.isSubmitting) movementDialogGoal = null },
                onConfirm = { accId, amount, notes ->
                    if (isContribute) {
                        viewModel.contribute(goal.id, accId, amount, notes) { movementDialogGoal = null }
                    } else {
                        viewModel.withdraw(goal.id, accId, amount, notes) { movementDialogGoal = null }
                    }
                }
            )
        }
    }

    if (state.selectedGoalContributions != null) {
        val (goal, list) = state.selectedGoalContributions!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.openContributions(null) },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            GoalHistorySheetContent(
                goal = goal,
                contributions = list,
                onClose = { viewModel.openContributions(null) }
            )
        }
    }

    val goals = (state.contentState as? UiState.Success)?.data.orEmpty()
    val baseCurrency = goals.firstOrNull()?.currency ?: state.accounts.firstOrNull()?.currency ?: "PEN"
    val totalSaved = goals.fold(BigDecimal.ZERO) { acc, g -> acc.add(g.currentAmount) }
    val totalTarget = goals.fold(BigDecimal.ZERO) { acc, g -> acc.add(g.targetAmount) }
    val overallProgress = if (totalTarget > BigDecimal.ZERO) {
        totalSaved.divide(totalTarget, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    } else 0f
    val activeGoalsCount = goals.count { it.status != "COMPLETED" }
    val completedGoalsCount = goals.count { it.status == "COMPLETED" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Barra de estado segura en Azul Medianoche
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(SavingsMidnightDeep)
                .statusBarsPadding()
        )

        when (val content = state.contentState) {
            is UiState.Loading -> {
                SavingsMidnightHeroHeader(
                    totalSavedFormatted = CurrencyFormatter.format(BigDecimal.ZERO, baseCurrency),
                    overallProgress = 0f,
                    activeCount = 0,
                    completedCount = 0,
                    isCompact = true,
                    onBack = onBack,
                    onCreate = { openCreateGoal(null) }
                )
                FinanzaLoadingState("Cargando tus metas...")
            }
            is UiState.Error -> {
                SavingsMidnightHeroHeader(
                    totalSavedFormatted = CurrencyFormatter.format(BigDecimal.ZERO, baseCurrency),
                    overallProgress = 0f,
                    activeCount = 0,
                    completedCount = 0,
                    isCompact = true,
                    onBack = onBack,
                    onCreate = { openCreateGoal(null) }
                )
                FinanzaErrorState(content.message, onRetry = viewModel::loadAll)
            }
            is UiState.Empty -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        SavingsMidnightHeroHeader(
                            totalSavedFormatted = CurrencyFormatter.format(BigDecimal.ZERO, baseCurrency),
                            overallProgress = 0f,
                            activeCount = 0,
                            completedCount = 0,
                            isCompact = true,
                            onBack = onBack,
                            onCreate = { openCreateGoal(null) }
                        )
                    }

                    item {
                        EmptySavingsHeroCard(
                            onCreateCustom = { openCreateGoal(null) },
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }

                    item {
                        SavingsTemplatesCarouselSection(
                            currency = baseCurrency,
                            onSelectTemplate = { template -> openCreateGoal(template) }
                        )
                    }
                }
            }
            is UiState.Success -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        SavingsMidnightHeroHeader(
                            totalSavedFormatted = CurrencyFormatter.format(totalSaved, baseCurrency),
                            overallProgress = overallProgress,
                            activeCount = activeGoalsCount,
                            completedCount = completedGoalsCount,
                            isCompact = false,
                            onBack = onBack,
                            onCreate = { openCreateGoal(null) }
                        )
                    }

                    items(content.data, key = { it.id }) { goal ->
                        ModernSavingsGoalCard(
                            goal = goal,
                            onOpenHistory = { viewModel.openContributions(goal) },
                            onContribute = { movementDialogGoal = goal to true },
                            onWithdraw = { movementDialogGoal = goal to false },
                            onComplete = { viewModel.markCompleted(goal.id) },
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavingsMidnightHeroHeader(
    totalSavedFormatted: String,
    overallProgress: Float,
    activeCount: Int,
    completedCount: Int,
    isCompact: Boolean,
    onBack: () -> Unit,
    onCreate: () -> Unit
) {
    val heroShape = RoundedCornerShape(
        bottomStart = if (isCompact) 28.dp else 32.dp,
        bottomEnd = if (isCompact) 28.dp else 32.dp
    )
    val overallPct = (overallProgress * 100f).toInt().coerceIn(0, 100)
    val amountAnnotated = remember(totalSavedFormatted) {
        val dotIndex = totalSavedFormatted.lastIndexOf('.')
        buildAnnotatedString {
            if (dotIndex > 0) {
                withStyle(SpanStyle(color = Color.White)) {
                    append(totalSavedFormatted.substring(0, dotIndex))
                }
                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.48f))) {
                    append(totalSavedFormatted.substring(dotIndex))
                }
            } else {
                withStyle(SpanStyle(color = Color.White)) { append(totalSavedFormatted) }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isCompact) 10.dp else 14.dp,
                shape = heroShape,
                ambientColor = SavingsMidnightDeep.copy(alpha = 0.24f),
                spotColor = SavingsMidnightDeep.copy(alpha = 0.30f)
            )
            .clip(heroShape)
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to SavingsMidnightDeep,
                        0.42f to SavingsMidnightNavy,
                        0.82f to SavingsCobalt,
                        1.00f to SavingsAzure
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SavingsSkyGlow.copy(alpha = 0.36f), Color.Transparent),
                    center = Offset(size.width * 0.50f, size.height * 0.92f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.50f, size.height * 0.92f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 10.dp,
                    bottom = if (isCompact) 18.dp else 22.dp
                ),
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
                    text = "Metas de ahorro",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 16.sp,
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
                            contentDescription = "Nueva meta",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (isCompact) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFBFDBFE),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Separa dinero sin duplicar tus gastos",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Total ahorrado en metas",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.74f),
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = amountAnnotated,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 36.sp,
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
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    val summaryChip = buildString {
                        append(if (activeCount == 1) "1 activa" else "$activeCount activas")
                        if (completedCount > 0) append(" • $completedCount completadas")
                        append(" • $overallPct% logrado")
                    }
                    Text(
                        text = summaryChip,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = overallProgress.coerceAtLeast(if (overallProgress > 0f) 0.04f else 0f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFF6EE7B7), Color(0xFF34D399)))
                            )
                    )
                }
            }
        }
    }
}

/**
 * Vista vacía moderna Pure-White Bento para "Crea tu primera meta".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptySavingsHeroCard(
    onCreateCustom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val cardShape = RoundedCornerShape(28.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = cardShape,
                ambientColor = SavingsMidnightNavy.copy(alpha = 0.07f),
                spotColor = SavingsMidnightNavy.copy(alpha = 0.11f)
            ),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, SavingsCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Medallón escultórico con anillo degradado Cobalto → Esmeralda
            Box(
                modifier = Modifier.size(82.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 5.5.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = Color(0xFFE7EFFD),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(SavingsCobalt, SavingsSkyGlow, Color(0xFF10B981), SavingsCobalt)
                        ),
                        startAngle = -90f,
                        sweepAngle = 255f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFEEF5FF), Color(0xFFE0ECFF))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Savings,
                        contentDescription = null,
                        tint = SavingsCobalt,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Crea tu primera meta",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
                color = SavingsInkTitle,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Aparta dinero para tu fondo de emergencia, un viaje o un proyecto personal y sigue tu avance mes a mes.",
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = SavingsInkMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3 beneficios minimalistas adaptables a cualquier ancho de pantalla
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BenefitMicroPill(label = "Sin duplicar gastos", dotColor = Color(0xFF10B981))
                BenefitMicroPill(label = "Retiro libre", dotColor = SavingsCobalt)
                BenefitMicroPill(label = "Avance en vivo", dotColor = Color(0xFF0EA5E9))
            }

            Spacer(modifier = Modifier.height(20.dp))

            val ctaShape = RoundedCornerShape(18.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = ctaShape,
                        ambientColor = SavingsCobalt.copy(alpha = 0.28f),
                        spotColor = SavingsCobalt.copy(alpha = 0.34f)
                    )
                    .clip(ctaShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCreateCustom()
                    },
                shape = ctaShape,
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(SavingsMidnightDeep, SavingsMidnightNavy, SavingsAzure)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Nueva meta de ahorro",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BenefitMicroPill(label: String, dotColor: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = SavingsSoftBg,
        border = BorderStroke(1.dp, Color(0xFFE5EEFB))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.5.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = SavingsInkTitle,
                maxLines = 1
            )
        }
    }
}

/**
 * Carrusel horizontal de plantillas en 1 toque que prellenan el modal de Nueva meta de ahorro.
 */
@Composable
private fun SavingsTemplatesCarouselSection(
    currency: String,
    onSelectTemplate: (SavingsGoalTemplate) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val symbol = CurrencyFormatter.symbolFor(currency)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Empieza con una plantilla",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = SavingsInkTitle
                )
                Text(
                    text = "Toca una idea para prellenar tu meta al instante",
                    fontSize = 12.sp,
                    color = SavingsInkMuted
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFFE6F0FF)
            ) {
                Text(
                    text = "1 toque",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SavingsCobalt,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(savingsGoalTemplates, key = { it.fullName }) { template ->
                val accent = parseSafeColor(template.colorHex, SavingsCobalt)
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.965f else 1f,
                    animationSpec = tween(120),
                    label = "templateScale"
                )
                val cardShape = RoundedCornerShape(22.dp)

                Surface(
                    modifier = Modifier
                        .width(158.dp)
                        .height(158.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .shadow(
                            elevation = 5.dp,
                            shape = cardShape,
                            ambientColor = SavingsMidnightNavy.copy(alpha = 0.06f),
                            spotColor = SavingsMidnightNavy.copy(alpha = 0.09f)
                        )
                        .clip(cardShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTemplate(template)
                        },
                    shape = cardShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, SavingsCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(accent.copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = template.icon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SavingsSoftBg
                            ) {
                                Text(
                                    text = "${template.suggestedMonths}m",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = SavingsInkMuted,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = template.fullName,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.2).sp,
                                color = SavingsInkTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = template.tagline,
                                fontSize = 11.sp,
                                lineHeight = 14.5.sp,
                                color = SavingsInkMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$symbol ${template.suggestedTarget}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accent
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernSavingsGoalCard(
    goal: SavingsGoal,
    onOpenHistory: () -> Unit,
    onContribute: () -> Unit,
    onWithdraw: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    val progress = (goal.progressPercentage.toFloat() / 100f).coerceIn(0f, 1f)
    val pctInt = goal.progressPercentage.setScale(0, RoundingMode.HALF_UP).toInt().coerceIn(0, 100)
    val isDone = goal.status == "COMPLETED"
    val accentColor = if (isDone) FinanzaIncomeGreen else parseSafeColor(goal.colorHex, SavingsCobalt)
    val cardShape = RoundedCornerShape(24.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = cardShape,
                ambientColor = SavingsMidnightNavy.copy(alpha = 0.08f),
                spotColor = SavingsMidnightNavy.copy(alpha = 0.11f)
            )
            .clip(cardShape)
            .clickable(onClick = onOpenHistory),
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE3ECFA))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(58.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 6.dp.toPx()
                        val inset = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(
                            color = accentColor.copy(alpha = 0.14f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = (progress * 360f).coerceAtLeast(if (progress > 0f) 10f else 0f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completada",
                            tint = FinanzaIncomeGreen,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Text(
                            text = "$pctInt%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = SavingsInkTitle
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = goal.name,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SavingsInkTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDone) FinanzaIncomeSoft else FinanzaIceBlue
                        ) {
                            Text(
                                text = if (isDone) "Completada" else "En progreso",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDone) FinanzaIncomeGreen else FinanzaRoyalBlue,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val metaSub = buildString {
                        if (!goal.linkedAccountName.isNullOrBlank()) append(goal.linkedAccountName)
                        if (!goal.targetDate.isNullOrBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append("Meta: ${DateTimeUtils.formatLocalDate(goal.targetDate)}")
                        }
                        if (isEmpty()) append("Toca para ver historial de aportes")
                    }
                    Text(
                        text = metaSub,
                        fontSize = 11.5.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFF4F8FF),
                border = BorderStroke(1.dp, Color(0xFFE6EEFB))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ahorrado", fontSize = 11.sp, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = CurrencyFormatter.format(goal.currentAmount, goal.currency),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = SavingsInkTitle,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(Color(0xFFDCE6F7))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDone) "Objetivo" else "Por ahorrar",
                            fontSize = 11.sp,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = CurrencyFormatter.format(
                                if (isDone) goal.targetAmount else goal.remainingAmount,
                                goal.currency
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isDone) FinanzaIncomeGreen else FinanzaRoyalBlue,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFFEDF2FA))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isDone) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onContribute),
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(listOf(SavingsMidnightNavy, SavingsAzure))
                                )
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+ Aportar",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onWithdraw),
                    shape = RoundedCornerShape(50),
                    color = FinanzaIceBlue
                ) {
                    Text(
                        text = "Retirar",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SavingsMidnightNavy,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }

                if (!isDone) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onComplete),
                        shape = RoundedCornerShape(50),
                        color = FinanzaIncomeSoft
                    ) {
                        Text(
                            text = "Completar",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = FinanzaIncomeGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Bottom sheet ejecutivo moderno para crear una nueva meta de ahorro:
 * vista previa dinámica en tiempo real, cálculo automático de ahorro mensual,
 * plantillas de 1 toque, montos rápidos, selector de color con halo y DatePicker nativo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateGoalSheetContent(
    initialTemplate: SavingsGoalTemplate?,
    accounts: List<Account>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Long?, String?, String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val today = remember { LocalDate.now() }
    var name by remember(initialTemplate) { mutableStateOf(initialTemplate?.fullName.orEmpty()) }
    var target by remember(initialTemplate) { mutableStateOf(initialTemplate?.suggestedTarget.orEmpty()) }
    var linkedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id) }
    var selectedDate by remember(initialTemplate) {
        mutableStateOf(
            initialTemplate?.suggestedMonths?.let { today.plusMonths(it) }
        )
    }
    var selectedHex by remember(initialTemplate) {
        mutableStateOf(initialTemplate?.colorHex ?: "#0047BA")
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedAccount = accounts.firstOrNull { it.id == linkedAccountId }
    val activeCurrency = selectedAccount?.currency ?: "PEN"
    val currencySymbol = CurrencyFormatter.symbolFor(activeCurrency)
    val accentColor by animateColorAsState(
        targetValue = parseSafeColor(selectedHex, SavingsCobalt),
        animationSpec = tween(260),
        label = "goalAccentColor"
    )
    val parsedTarget = remember(target) { ValidationUtils.parsePositiveAmount(target) }
    val monthlyPace = remember(parsedTarget, selectedDate) {
        estimateMonthlySavingsPace(parsedTarget, selectedDate)
    }
    val isFormValid = name.trim().length >= 2 && parsedTarget != null

    val quickAmounts = remember { listOf("500", "1000", "2500", "5000", "10000") }
    val quickDeadlines = remember {
        listOf(
            "Sin fecha" to null,
            "3 meses" to 3L,
            "6 meses" to 6L,
            "1 año" to 12L
        )
    }

    if (showDatePicker) {
        val initialMillis = remember(selectedDate) {
            (selectedDate ?: LocalDate.now().plusMonths(6))
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(
                        text = "Listo",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = SavingsCobalt
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar", color = SavingsInkMuted)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
    ) {
        // Indicador superior + cabecera limpia del sheet
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFD6E0F0))
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "METAS DE AHORRO",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = SavingsAzure
                )
                Text(
                    text = "Nueva meta de ahorro",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    color = SavingsInkTitle
                )
            }
            Surface(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isSubmitting, onClick = onDismiss),
                shape = CircleShape,
                color = Color(0xFFF3F6FC),
                border = BorderStroke(1.dp, SavingsCardBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar",
                        tint = SavingsInkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Contenido desplazable del formulario
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Vista previa interactiva en vivo
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = accentColor.copy(alpha = 0.07f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.24f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(52.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 5.dp.toPx()
                                val inset = stroke / 2f
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                drawArc(
                                    color = accentColor.copy(alpha = 0.20f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = accentColor,
                                    startAngle = -90f,
                                    sweepAngle = if (isFormValid) 120f else 40f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                            Icon(
                                imageVector = resolveGoalIcon(name),
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name.trim().ifBlank { "Tu nueva meta" },
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SavingsInkTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = CurrencyFormatter.format(parsedTarget ?: BigDecimal.ZERO, activeCurrency),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accentColor,
                                maxLines = 1
                            )
                            val previewMeta = buildString {
                                append(selectedAccount?.name ?: "Meta libre")
                                append(" • ")
                                append(selectedDate?.let { formatShortSpanishDate(it) } ?: "Sin fecha límite")
                            }
                            Text(
                                text = previewMeta,
                                fontSize = 11.5.sp,
                                color = SavingsInkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = monthlyPace != null,
                        enter = fadeIn(tween(200)) + expandVertically(),
                        exit = fadeOut(tween(150)) + shrinkVertically()
                    ) {
                        if (monthlyPace != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.20f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Ritmo sugerido: ≈ ${CurrencyFormatter.format(monthlyPace, activeCurrency)} / mes",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = SavingsInkTitle
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Ideas rápidas en 1 toque
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetSectionLabel("Ideas rápidas")
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(savingsGoalTemplates, key = { it.shortLabel }) { tpl ->
                        val selected = name.equals(tpl.fullName, ignoreCase = true)
                        val tplColor = parseSafeColor(tpl.colorHex, SavingsCobalt)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    name = tpl.fullName
                                    selectedHex = tpl.colorHex
                                    if (target.isBlank()) target = tpl.suggestedTarget
                                },
                            shape = RoundedCornerShape(50),
                            color = if (selected) tplColor else SavingsSoftBg,
                            border = BorderStroke(1.dp, if (selected) tplColor else SavingsCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = tpl.icon,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else tplColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = tpl.shortLabel,
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else SavingsInkTitle
                                )
                            }
                        }
                    }
                }
            }

            // 3. Nombre de la meta
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SheetSectionLabel("Nombre de la meta")
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Ej. Fondo de emergencia", color = Color(0xFF94A3B8)) },
                    leadingIcon = {
                        Icon(
                            imageVector = resolveGoalIcon(name),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = SavingsCardBorder,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = SavingsSoftBg,
                        cursorColor = accentColor,
                        focusedTextColor = SavingsInkTitle,
                        unfocusedTextColor = SavingsInkTitle
                    )
                )
            }

            // 4. Monto objetivo protagonista + chips de montos rápidos
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetSectionLabel("Monto objetivo")
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = SavingsSoftBg,
                    border = BorderStroke(
                        width = if (parsedTarget != null) 1.3.dp else 1.dp,
                        color = if (parsedTarget != null) accentColor.copy(alpha = 0.55f) else SavingsCardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accentColor.copy(alpha = 0.13f)
                        ) {
                            Text(
                                text = currencySymbol,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (target.isEmpty()) {
                                Text(
                                    text = "0.00",
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFB4C3DC)
                                )
                            }
                            BasicTextField(
                                value = target,
                                onValueChange = { raw ->
                                    val cleaned = raw.replace(",", ".")
                                    if (cleaned.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))) {
                                        target = cleaned
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                cursorBrush = SolidColor(accentColor),
                                textStyle = TextStyle(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SavingsInkTitle,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                        if (target.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Limpiar monto",
                                tint = SavingsInkMuted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { target = "" }
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickAmounts) { preset ->
                        val isSelected = target == preset
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    target = preset
                                },
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) accentColor.copy(alpha = 0.14f) else Color.White,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) accentColor else SavingsCardBorder
                            )
                        ) {
                            Text(
                                text = "$currencySymbol $preset",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isSelected) accentColor else SavingsInkTitle,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 5. Color de anillo con halo animado
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetSectionLabel("Color de la meta")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    savingsColorSwatches.forEach { (hex, label) ->
                        val swatchColor = parseSafeColor(hex, SavingsCobalt)
                        val isSelected = selectedHex.equals(hex, ignoreCase = true)
                        val outerSize by animateDpAsState(
                            targetValue = if (isSelected) 40.dp else 34.dp,
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                            label = "swatchSize$hex"
                        )
                        Box(
                            modifier = Modifier
                                .size(outerSize)
                                .clip(CircleShape)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.dp, swatchColor, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedHex = hex
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 30.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = label,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Cuenta asociada en tarjetas compactas
            if (accounts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SheetSectionLabel("Cuenta asociada")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(accounts, key = { it.id }) { acc ->
                            val isSelected = acc.id == linkedAccountId
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        linkedAccountId = acc.id
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) Color(0xFFEEF5FF) else SavingsSoftBg,
                                border = BorderStroke(
                                    if (isSelected) 1.3.dp else 1.dp,
                                    if (isSelected) SavingsCobalt else SavingsCardBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = if (isSelected) SavingsCobalt else SavingsInkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = acc.name,
                                            fontFamily = FinanzaDisplayFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SavingsInkTitle,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = CurrencyFormatter.format(acc.currentBalance, acc.currency),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = if (isSelected) SavingsCobalt else SavingsInkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Fecha límite inteligente con accesos de 1 toque + DatePicker nativo
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SheetSectionLabel("Fecha límite (opcional)")
                    if (selectedDate != null) {
                        Text(
                            text = formatShortSpanishDate(selectedDate!!),
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickDeadlines) { (label, months) ->
                        val targetLocalDate = months?.let { today.plusMonths(it) }
                        val isSelected = selectedDate == targetLocalDate
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedDate = targetLocalDate
                                },
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) SavingsMidnightNavy else SavingsSoftBg,
                            border = BorderStroke(1.dp, if (isSelected) SavingsMidnightNavy else SavingsCardBorder)
                        ) {
                            Text(
                                text = label,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else SavingsInkTitle,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }

                    item {
                        val isCustomDate = selectedDate != null &&
                            quickDeadlines.none { (_, m) -> m != null && today.plusMonths(m) == selectedDate }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showDatePicker = true
                                },
                            shape = RoundedCornerShape(50),
                            color = if (isCustomDate) SavingsMidnightNavy else Color.White,
                            border = BorderStroke(1.dp, if (isCustomDate) SavingsMidnightNavy else SavingsCobalt.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = if (isCustomDate) Color.White else SavingsCobalt,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isCustomDate) formatShortSpanishDate(selectedDate!!) else "Elegir fecha",
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCustomDate) Color.White else SavingsCobalt
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        // Pie fijo con botón CTA principal en degradado
        HorizontalDivider(color = Color(0xFFEDF3FC))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            val ctaShape = RoundedCornerShape(18.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .shadow(
                        elevation = if (isFormValid) 10.dp else 2.dp,
                        shape = ctaShape,
                        ambientColor = SavingsCobalt.copy(alpha = 0.28f),
                        spotColor = SavingsCobalt.copy(alpha = 0.34f)
                    )
                    .clip(ctaShape)
                    .clickable(enabled = !isSubmitting) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSave(
                            name,
                            target,
                            linkedAccountId,
                            selectedDate?.toString(),
                            selectedHex
                        )
                    },
                shape = ctaShape,
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (isFormValid) {
                                Brush.horizontalGradient(
                                    listOf(SavingsMidnightDeep, SavingsMidnightNavy, SavingsAzure)
                                )
                            } else {
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF94A3B8), Color(0xFF94A3B8))
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSubmitting) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Creando meta...",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Crear meta de ahorro",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 14.5.sp,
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

@Composable
private fun SheetSectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = FinanzaDisplayFontFamily,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        color = SavingsInkTitle
    )
}

/**
 * Bottom sheet coherente para Aportar o Retirar de una meta de ahorro.
 */
@Composable
private fun GoalMovementSheetContent(
    goal: SavingsGoal,
    isContribute: Boolean,
    accounts: List<Account>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long?, String, String?) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedAccId by remember { mutableStateOf(goal.linkedAccountId ?: accounts.firstOrNull()?.id) }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val accent = if (isContribute) SavingsCobalt else FinanzaOrange
    val symbol = CurrencyFormatter.symbolFor(goal.currency)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFD6E0F0))
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isContribute) "APORTAR A META" else "RETIRAR DE META",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = accent
                )
                Text(
                    text = goal.name,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SavingsInkTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isSubmitting, onClick = onDismiss),
                shape = CircleShape,
                color = Color(0xFFF3F6FC),
                border = BorderStroke(1.dp, SavingsCardBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar",
                        tint = SavingsInkMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        if (accounts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetSectionLabel(if (isContribute) "Desde cuenta" else "Hacia cuenta")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(accounts, key = { it.id }) { acc ->
                        val isSelected = acc.id == selectedAccId
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedAccId = acc.id
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) Color(0xFFEEF5FF) else SavingsSoftBg,
                            border = BorderStroke(1.dp, if (isSelected) accent else SavingsCardBorder)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = acc.name,
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SavingsInkTitle
                                )
                                Text(
                                    text = CurrencyFormatter.format(acc.currentBalance, acc.currency),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isSelected) accent else SavingsInkMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SheetSectionLabel("Monto (${goal.currency})")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = SavingsSoftBg,
                border = BorderStroke(1.dp, SavingsCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = symbol,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (amount.isEmpty()) {
                            Text(
                                text = "0.00",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFB4C3DC)
                            )
                        }
                        BasicTextField(
                            value = amount,
                            onValueChange = { raw ->
                                val cleaned = raw.replace(",", ".")
                                if (cleaned.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))) {
                                    amount = cleaned
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            cursorBrush = SolidColor(accent),
                            textStyle = TextStyle(
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SavingsInkTitle,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nota (opcional)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = SavingsCardBorder,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = SavingsSoftBg
            )
        )

        val ctaShape = RoundedCornerShape(18.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(ctaShape)
                .clickable(enabled = !isSubmitting) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onConfirm(selectedAccId, amount, notes.ifBlank { null })
                },
            shape = ctaShape,
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isContribute) {
                            Brush.horizontalGradient(listOf(SavingsMidnightDeep, SavingsMidnightNavy, SavingsAzure))
                        } else {
                            Brush.horizontalGradient(listOf(FinanzaOrange, Color(0xFFFF8A33)))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isSubmitting) "Procesando..." else if (isContribute) "Confirmar aporte" else "Confirmar retiro",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Bottom sheet limpio para el historial de aportes y retiros de una meta.
 */
@Composable
private fun GoalHistorySheetContent(
    goal: SavingsGoal,
    contributions: List<SavingsContribution>,
    onClose: () -> Unit
) {
    val colors = FinanzaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFD6E0F0))
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "HISTORIAL DE MOVIMIENTOS",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = SavingsAzure
                )
                Text(
                    text = goal.name,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SavingsInkTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                shape = CircleShape,
                color = Color(0xFFF3F6FC),
                border = BorderStroke(1.dp, SavingsCardBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar",
                        tint = SavingsInkMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        if (contributions.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = SavingsSoftBg,
                border = BorderStroke(1.dp, SavingsCardBorder)
            ) {
                Text(
                    text = "Aún no registras aportes ni retiros en esta meta.",
                    fontSize = 13.sp,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 22.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                contributions.take(20).forEach { c ->
                    val isContrib = c.movementKind == "CONTRIBUTION"
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SavingsSoftBg,
                        border = BorderStroke(1.dp, Color(0xFFE8F0FC))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = RoundedCornerShape(11.dp),
                                color = if (isContrib) FinanzaIncomeSoft else colors.accentSoft
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isContrib) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                        contentDescription = null,
                                        tint = if (isContrib) FinanzaIncomeGreen else FinanzaOrange,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isContrib) "Aporte desde ${c.accountName}" else "Retiro hacia ${c.accountName}",
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FinanzaRoyalBlueDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = DateTimeUtils.formatInstantCompact(c.contributedAt),
                                    fontSize = 11.sp,
                                    color = colors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = CurrencyFormatter.format(c.amount, goal.currency),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isContrib) FinanzaIncomeGreen else FinanzaOrange
                            )
                        }
                    }
                }
            }
        }
    }
}
