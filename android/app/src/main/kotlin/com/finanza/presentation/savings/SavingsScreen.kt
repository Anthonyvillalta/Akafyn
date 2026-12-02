package com.finanza.presentation.savings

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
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
import com.finanza.core.designsystem.components.FinanzaEmptyState
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaFilterChipsRow
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.components.FinanzaTextField
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaIceBlue
import com.finanza.core.designsystem.theme.FinanzaIncomeGreen
import com.finanza.core.designsystem.theme.FinanzaIncomeSoft
import com.finanza.core.designsystem.theme.FinanzaOrange
import com.finanza.core.designsystem.theme.FinanzaRoyalBlue
import com.finanza.core.designsystem.theme.FinanzaRoyalBlueDark
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.Account
import com.finanza.domain.model.SavingsGoal
import com.finanza.presentation.dashboard.parseSafeColor
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun SavingsScreen(
    onBack: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    viewModel: SavingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors

    var showCreateDialog by remember { mutableStateOf(false) }
    var movementDialogGoal by remember { mutableStateOf<Pair<SavingsGoal, Boolean>?>(null) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            if (eff is SavingsEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    if (showCreateDialog) {
        CreateGoalDialog(
            accounts = state.accounts,
            isSubmitting = state.isSubmitting,
            onDismiss = { showCreateDialog = false },
            onSave = { name, target, accId, date, colorHex ->
                viewModel.createGoal(name, target, accId, date, colorHex) { showCreateDialog = false }
            }
        )
    }

    if (movementDialogGoal != null) {
        val (goal, isContribute) = movementDialogGoal!!
        GoalMovementDialog(
            goal = goal,
            isContribute = isContribute,
            accounts = state.accounts,
            isSubmitting = state.isSubmitting,
            onDismiss = { movementDialogGoal = null },
            onConfirm = { accId, amount, notes ->
                if (isContribute) {
                    viewModel.contribute(goal.id, accId, amount, notes) { movementDialogGoal = null }
                } else {
                    viewModel.withdraw(goal.id, accId, amount, notes) { movementDialogGoal = null }
                }
            }
        )
    }

    if (state.selectedGoalContributions != null) {
        val (goal, list) = state.selectedGoalContributions!!
        AlertDialog(
            onDismissRequest = { viewModel.openContributions(null) },
            containerColor = colors.surfaceCard,
            title = {
                Text(
                    text = "Historial — ${goal.name}",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = FinanzaRoyalBlueDark
                )
            },
            text = {
                if (list.isEmpty()) {
                    Text(
                        text = "Aún no registras aportes ni retiros en esta meta.",
                        color = colors.textSecondary
                    )
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        list.take(12).forEach { c ->
                            val isContrib = c.movementKind == "CONTRIBUTION"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
            },
            confirmButton = {
                TextButton(onClick = { viewModel.openContributions(null) }) {
                    Text("Cerrar", color = FinanzaRoyalBlue, fontWeight = FontWeight.Bold)
                }
            }
        )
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
                .background(Color(0xFF02113B))
                .statusBarsPadding()
        )

        when (val content = state.contentState) {
            is UiState.Loading -> {
                SavingsMidnightHeroHeader(
                    totalSavedFormatted = CurrencyFormatter.format(BigDecimal.ZERO, baseCurrency),
                    overallProgress = 0f,
                    activeCount = 0,
                    completedCount = 0,
                    onBack = onBack,
                    onCreate = { showCreateDialog = true }
                )
                FinanzaLoadingState("Cargando tus metas...")
            }
            is UiState.Error -> {
                SavingsMidnightHeroHeader(
                    totalSavedFormatted = CurrencyFormatter.format(BigDecimal.ZERO, baseCurrency),
                    overallProgress = 0f,
                    activeCount = 0,
                    completedCount = 0,
                    onBack = onBack,
                    onCreate = { showCreateDialog = true }
                )
                FinanzaErrorState(content.message, onRetry = viewModel::loadAll)
            }
            is UiState.Empty -> {
                SavingsMidnightHeroHeader(
                    totalSavedFormatted = CurrencyFormatter.format(BigDecimal.ZERO, baseCurrency),
                    overallProgress = 0f,
                    activeCount = 0,
                    completedCount = 0,
                    onBack = onBack,
                    onCreate = { showCreateDialog = true }
                )
                FinanzaEmptyState(
                    title = "Crea tu primera meta",
                    subtitle = "Separa dinero para tu fondo de emergencia, un viaje o un proyecto personal sin duplicar tus gastos.",
                    actionText = "Nueva meta de ahorro",
                    onAction = { showCreateDialog = true },
                    icon = Icons.Rounded.Savings
                )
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
                            onBack = onBack,
                            onCreate = { showCreateDialog = true }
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
    onBack: () -> Unit,
    onCreate: () -> Unit
) {
    val heroShape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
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
                        0.42f to Color(0xFF03236B),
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

            // Barra de avance global limpia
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
    val accentColor = if (isDone) FinanzaIncomeGreen else parseSafeColor(goal.colorHex, Color(0xFF0047BA))
    val cardShape = RoundedCornerShape(24.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = cardShape,
                ambientColor = Color(0xFF03236B).copy(alpha = 0.08f),
                spotColor = Color(0xFF03236B).copy(alpha = 0.11f)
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
                // Anillo circular escultórico con porcentaje o check de completado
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
                            color = Color(0xFF061B4E)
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
                            color = Color(0xFF061B4E),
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

            // Franja de montos: Ahorrado vs Falta / Objetivo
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
                            color = Color(0xFF061B4E),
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

            // Botones modernos en píldora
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
                                    Brush.horizontalGradient(listOf(Color(0xFF03236B), Color(0xFF1F74E6)))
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
                        color = Color(0xFF03236B),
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

@Composable
private fun CreateGoalDialog(
    accounts: List<Account>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Long?, String?, String) -> Unit
) {
    val colors = FinanzaTheme.colors
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var linkedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var targetDate by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf("#0047BA") }
    val hexChoices = listOf("#0047BA", "#10B981", "#2563EB", "#7C3AED", "#FF6B00", "#0EA5E9")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        title = {
            Text(
                text = "Nueva meta de ahorro",
                fontFamily = FinanzaDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                color = FinanzaRoyalBlueDark
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Ideas rápidas", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                FinanzaFilterChipsRow(
                    options = listOf(
                        "Fondo de emergencia" to "Emergencia",
                        "Viaje" to "Viaje",
                        "Auto" to "Auto",
                        "Estudios" to "Estudios"
                    ),
                    selected = name,
                    onSelect = { name = it }
                )
                FinanzaTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Nombre de la meta",
                    placeholder = "Ej. Fondo de emergencia"
                )
                FinanzaTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = "Monto objetivo",
                    keyboardType = KeyboardType.Decimal
                )
                Text("Color de anillo", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    hexChoices.forEach { hex ->
                        val c = parseSafeColor(hex, FinanzaRoyalBlue)
                        Box(
                            modifier = Modifier
                                .size(if (selectedHex == hex) 32.dp else 26.dp)
                                .clip(CircleShape)
                                .background(c)
                                .clickable { selectedHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedHex == hex) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                if (accounts.isNotEmpty()) {
                    Text("Cuenta asociada", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    FinanzaFilterChipsRow(
                        options = accounts.map { it.id to "${it.name} (${it.currency})" },
                        selected = linkedAccountId ?: -1L,
                        onSelect = { linkedAccountId = it }
                    )
                }
                FinanzaTextField(
                    value = targetDate,
                    onValueChange = { targetDate = it },
                    label = "Fecha límite opcional (YYYY-MM-DD)"
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = { onSave(name, target, linkedAccountId, targetDate.ifBlank { null }, selectedHex) }
            ) {
                Text("Crear meta", color = FinanzaRoyalBlue, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = colors.textSecondary) }
        }
    )
}

@Composable
private fun GoalMovementDialog(
    goal: SavingsGoal,
    isContribute: Boolean,
    accounts: List<Account>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long?, String, String?) -> Unit
) {
    val colors = FinanzaTheme.colors
    var selectedAccId by remember { mutableStateOf(goal.linkedAccountId ?: accounts.firstOrNull()?.id) }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        title = {
            Text(
                text = if (isContribute) "Aportar a ${goal.name}" else "Retirar de ${goal.name}",
                fontFamily = FinanzaDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                color = FinanzaRoyalBlueDark
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (accounts.isNotEmpty()) {
                    Text(
                        text = if (isContribute) "Desde cuenta" else "Hacia cuenta",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    FinanzaFilterChipsRow(
                        options = accounts.map { it.id to "${it.name} (${CurrencyFormatter.format(it.currentBalance, it.currency)})" },
                        selected = selectedAccId ?: -1L,
                        onSelect = { selectedAccId = it }
                    )
                }
                FinanzaTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = "Monto (${goal.currency})",
                    keyboardType = KeyboardType.Decimal
                )
                FinanzaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Nota (opcional)"
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = { onConfirm(selectedAccId, amount, notes.ifBlank { null }) }
            ) {
                Text("Confirmar", color = FinanzaRoyalBlue, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = colors.textSecondary) }
        }
    )
}
