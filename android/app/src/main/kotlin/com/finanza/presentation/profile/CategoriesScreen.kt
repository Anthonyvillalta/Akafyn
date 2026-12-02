package com.finanza.presentation.profile

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.core.common.UiState
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.Category
import com.finanza.presentation.dashboard.parseSafeColor

private val CatMidnightDeep = Color(0xFF02113B)
private val CatMidnightNavy = Color(0xFF03236B)
private val CatCobalt = Color(0xFF0047BA)
private val CatAzure = Color(0xFF1F74E6)
private val CatSkyGlow = Color(0xFF4CA2FF)
private val CatInkTitle = Color(0xFF061B4E)
private val CatInkMuted = Color(0xFF5E7196)
private val CatCardBorder = Color(0xFFE2ECFA)
private val CatSoftSurface = Color(0xFFF5F9FF)
private val CatSoftBorder = Color(0xFFE5EEFB)
private val CatIceBg = Color(0xFFEEF4FF)
private val CatIceBorder = Color(0xFFCFE0FF)
private val CatEmerald = Color(0xFF059669)
private val CatEmeraldBg = Color(0xFFE6F9F0)
private val CatRose = Color(0xFFE11D48)
private val CatRoseBg = Color(0xFFFFF0F3)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    onBack: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    var flowFilter by rememberSaveable { mutableStateOf("EXPENSE") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showCreateSheet by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            if (eff is ProfileEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    val expenseCount = remember(state.categories) { state.categories.count { it.flowType == "EXPENSE" } }
    val incomeCount = remember(state.categories) { state.categories.count { it.flowType == "INCOME" } }
    val customTotalCount = remember(state.categories) { state.categories.count { !it.isSystem } }

    val matchingCategories = remember(state.categories, flowFilter, searchQuery) {
        val q = searchQuery.trim()
        state.categories
            .filter { it.flowType == flowFilter }
            .filter { q.isBlank() || it.name.contains(q, ignoreCase = true) }
            .sortedBy { it.name.lowercase() }
    }
    val customCategories = remember(matchingCategories) { matchingCategories.filter { !it.isSystem } }
    val systemCategories = remember(matchingCategories) { matchingCategories.filter { it.isSystem } }

    val isInitialLoading = state.profileState is UiState.Loading && state.categories.isEmpty()

    if (isInitialLoading) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            CategoriesMidnightHero(
                totalCount = state.categories.size,
                customCount = customTotalCount,
                expenseCount = expenseCount,
                incomeCount = incomeCount,
                selectedFlow = flowFilter,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                onSelectFlow = { flowFilter = it },
                onBack = onBack,
                onCreateClick = { showCreateSheet = true }
            )
            FinanzaLoadingState("Cargando tus categorías...")
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Midnight Glass con buscador integrado y selector Gastos / Ingresos
            item(key = "categories_hero") {
                CategoriesMidnightHero(
                    totalCount = state.categories.size,
                    customCount = customTotalCount,
                    expenseCount = expenseCount,
                    incomeCount = incomeCount,
                    selectedFlow = flowFilter,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    onSelectFlow = { flowFilter = it },
                    onBack = onBack,
                    onCreateClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showCreateSheet = true
                    }
                )
            }

            // 2. Tarjeta Bento: Categorías personalizadas por el usuario
            item(key = "categories_custom") {
                CategoriesBentoCard(modifier = Modifier.padding(horizontal = 18.dp)) {
                    CategoriesSectionHeader(
                        icon = Icons.Rounded.AutoAwesome,
                        eyebrow = "PERSONALIZADAS",
                        title = "Tus categorías",
                        countBadge = customCategories.size.toString(),
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(listOf(CatMidnightDeep, CatCobalt, CatAzure))
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showCreateSheet = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Nueva categoría",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Nueva",
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (customCategories.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = CatSoftSurface,
                            border = BorderStroke(1.dp, CatSoftBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) {
                                        "Sin coincidencias en tus categorías"
                                    } else if (flowFilter == "EXPENSE") {
                                        "Aún no creas categorías de gasto"
                                    } else {
                                        "Aún no creas categorías de ingreso"
                                    },
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CatInkTitle,
                                    textAlign = TextAlign.Center
                                )
                                if (searchQuery.isBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Crea rubros propios con el color que prefieras para clasificar mejor tus movimientos.",
                                        fontSize = 11.5.sp,
                                        color = CatInkMuted,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            customCategories.forEach { cat ->
                                CategoryListTile(
                                    cat = cat,
                                    onRequestDelete = { categoryToDelete = cat }
                                )
                            }
                        }
                    }
                }
            }

            // 3. Tarjeta Bento: Categorías predefinidas del sistema
            item(key = "categories_system") {
                CategoriesBentoCard(modifier = Modifier.padding(horizontal = 18.dp)) {
                    CategoriesSectionHeader(
                        icon = Icons.Rounded.Verified,
                        eyebrow = "PREDEFINIDAS",
                        title = "Categorías del sistema",
                        countBadge = systemCategories.size.toString()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (systemCategories.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = CatSoftSurface,
                            border = BorderStroke(1.dp, CatSoftBorder)
                        ) {
                            Text(
                                text = "No se encontraron categorías del sistema con ese filtro.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CatInkMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 18.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            systemCategories.forEach { cat ->
                                CategoryListTile(
                                    cat = cat,
                                    onRequestDelete = {}
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // BottomSheet moderno para crear categoría con vista previa en vivo
    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
        ) {
            CreateCategoryBottomSheetContent(
                initialFlowType = flowFilter,
                isSubmitting = state.isSubmitting,
                onCreate = { name, flow, hex ->
                    viewModel.createCategory(name, flow, hex) {
                        flowFilter = flow
                        showCreateSheet = false
                    }
                }
            )
        }
    }

    // Diálogo de confirmación antes de eliminar
    categoryToDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "Eliminar categoría",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = CatInkTitle
                )
            },
            text = {
                Text(
                    text = "¿Seguro que deseas eliminar la categoría personalizada \"${cat.name}\"?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CatInkMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCategory(cat)
                        categoryToDelete = null
                    }
                ) {
                    Text("Eliminar", color = CatRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text("Cancelar", color = CatInkMuted, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun CategoriesMidnightHero(
    totalCount: Int,
    customCount: Int,
    expenseCount: Int,
    incomeCount: Int,
    selectedFlow: String,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSelectFlow: (String) -> Unit,
    onBack: () -> Unit,
    onCreateClick: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(CatMidnightDeep, CatMidnightNavy, CatCobalt, CatAzure)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CatSkyGlow.copy(alpha = 0.34f),
                        CatAzure.copy(alpha = 0.10f),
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
            // Top bar: back + título + botón crear (+)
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
                        text = "ORGANIZACIÓN DE MOVIMIENTOS",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp,
                        color = Color(0xFFBAE6FD)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "Categorías",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 22.sp,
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
                        .clickable(onClick = onCreateClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Crear categoría",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Píldoras resumen del catálogo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroStatChip(
                    label = if (totalCount == 1) "1 rubro total" else "$totalCount rubros totales",
                    modifier = Modifier.weight(1f)
                )
                HeroStatChip(
                    label = if (customCount == 1) "1 personalizada" else "$customCount personalizadas",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Buscador translúcido integrado
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color(0xFFBAE6FD),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Buscar categoría por nombre...",
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.68f)
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(Color(0xFF7DD3FC)),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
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

            Spacer(modifier = Modifier.height(12.dp))

            // Selector segmentado translúcido Gastos / Ingresos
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
                    val tabs = listOf(
                        "EXPENSE" to "Gastos ($expenseCount)",
                        "INCOME" to "Ingresos ($incomeCount)"
                    )
                    tabs.forEach { (code, label) ->
                        val selected = selectedFlow == code
                        val bg by animateColorAsState(
                            targetValue = if (selected) Color.White else Color.Transparent,
                            animationSpec = tween(200),
                            label = "catHeroTabBg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) {
                                if (code == "EXPENSE") CatRose else CatEmerald
                            } else Color.White.copy(alpha = 0.86f),
                            animationSpec = tween(200),
                            label = "catHeroTabFg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bg)
                                .clickable { onSelectFlow(code) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = fg,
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
private fun HeroStatChip(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.11f),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = Color(0xFFDBEAFE),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.5.dp)
        )
    }
}

@Composable
private fun CategoriesBentoCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = CatMidnightNavy.copy(alpha = 0.09f),
                spotColor = CatMidnightNavy.copy(alpha = 0.12f)
            ),
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, CatCardBorder)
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
private fun CategoriesSectionHeader(
    icon: ImageVector,
    eyebrow: String,
    title: String,
    countBadge: String,
    trailing: (@Composable () -> Unit)? = null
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
                    ambientColor = CatCobalt.copy(alpha = 0.28f),
                    spotColor = CatCobalt.copy(alpha = 0.30f)
                )
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(CatMidnightDeep, CatCobalt, CatAzure))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(11.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = CatAzure
            )
            Spacer(modifier = Modifier.height(1.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = CatInkTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(7.dp))
                Surface(shape = RoundedCornerShape(50), color = CatIceBg) {
                    Text(
                        text = countBadge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = CatCobalt,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                    )
                }
            }
        }

        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun CategoryListTile(
    cat: Category,
    onRequestDelete: () -> Unit
) {
    val dotColor = parseSafeColor(cat.colorHex, CatCobalt)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CatSoftSurface,
        border = BorderStroke(1.dp, CatSoftBorder)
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
                    .background(dotColor.copy(alpha = 0.14f))
                    .border(1.dp, dotColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cat.name,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = CatInkTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (cat.isSystem) "Predefinida en Akafyn" else "Creada por ti",
                    fontSize = 10.5.sp,
                    color = CatInkMuted
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (cat.isSystem) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    border = BorderStroke(0.8.dp, CatCardBorder)
                ) {
                    Text(
                        text = "Sistema",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CatInkMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(CatRoseBg)
                        .clickable(onClick = onRequestDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar categoría",
                        tint = CatRose,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateCategoryBottomSheetContent(
    initialFlowType: String,
    isSubmitting: Boolean,
    onCreate: (String, String, String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    var name by remember { mutableStateOf("") }
    var flowType by remember { mutableStateOf(initialFlowType) }
    var selectedHex by remember {
        mutableStateOf(if (initialFlowType == "INCOME") "#059669" else "#0047BA")
    }
    val hexChoices = remember {
        listOf(
            "#0047BA", "#1F74E6", "#059669", "#0D9488", "#6366F1",
            "#8B5CF6", "#EC4899", "#E11D48", "#D97706", "#334155"
        )
    }
    val previewColor = parseSafeColor(selectedHex, CatCobalt)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 22.dp, vertical = 10.dp)
    ) {
        Text(
            text = "NUEVA CATEGORÍA",
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.0.sp,
            color = CatAzure
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Personaliza tus movimientos",
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = CatInkTitle
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Vista previa en vivo
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = CatSoftSurface,
            border = BorderStroke(1.dp, CatSoftBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(previewColor.copy(alpha = 0.15f))
                        .border(1.dp, previewColor.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Category,
                        contentDescription = null,
                        tint = previewColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name.trim().ifBlank { "Nombre de categoría" },
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (name.isBlank()) CatInkMuted else CatInkTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Vista previa en tiempo real",
                        fontSize = 11.sp,
                        color = CatInkMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (flowType == "EXPENSE") CatRoseBg else CatEmeraldBg
                ) {
                    Text(
                        text = if (flowType == "EXPENSE") "Gasto" else "Ingreso",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (flowType == "EXPENSE") CatRose else CatEmerald,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Nombre",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1E325C),
            modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = { Text("Ej. Mascotas, Gimnasio, Freelance...", color = Color(0xFF8FA0BE)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = CatSoftSurface,
                focusedBorderColor = CatCobalt,
                unfocusedBorderColor = CatSoftBorder,
                cursorColor = CatCobalt
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Tipo de flujo",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1E325C),
            modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
        )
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
                listOf("EXPENSE" to "Gasto", "INCOME" to "Ingreso").forEach { (code, label) ->
                    val selected = flowType == code
                    val bg by animateColorAsState(
                        targetValue = if (selected) (if (code == "EXPENSE") CatRose else CatEmerald) else Color.Transparent,
                        animationSpec = tween(200),
                        label = "newCatFlowBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) Color.White else CatInkMuted,
                        animationSpec = tween(200),
                        label = "newCatFlowFg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .clickable { flowType = code }
                            .padding(vertical = 8.dp),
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

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Color identificador",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1E325C),
            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            hexChoices.forEach { hex ->
                val color = parseSafeColor(hex, CatCobalt)
                val selected = selectedHex == hex
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(color)
                        .then(
                            if (selected) {
                                Modifier
                                    .border(2.5.dp, Color.White, CircleShape)
                                    .border(1.5.dp, color, CircleShape)
                            } else Modifier
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedHex = hex
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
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

        Spacer(modifier = Modifier.height(22.dp))

        val canCreate = name.isNotBlank() && !isSubmitting
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .shadow(
                    elevation = if (canCreate) 10.dp else 2.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = CatCobalt.copy(alpha = 0.28f),
                    spotColor = CatCobalt.copy(alpha = 0.34f)
                )
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        if (canCreate) listOf(CatMidnightDeep, CatCobalt, CatAzure)
                        else listOf(
                            CatMidnightDeep.copy(alpha = 0.45f),
                            CatCobalt.copy(alpha = 0.45f),
                            CatAzure.copy(alpha = 0.45f)
                        )
                    )
                )
                .clickable(enabled = !isSubmitting) {
                    focusManager.clearFocus()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCreate(name.trim(), flowType, selectedHex)
                },
            contentAlignment = Alignment.Center
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.4.dp
                )
            } else {
                Text(
                    text = "Crear categoría",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}
