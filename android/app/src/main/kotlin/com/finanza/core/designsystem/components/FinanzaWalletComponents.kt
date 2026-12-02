package com.finanza.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaIceBlue
import com.finanza.core.designsystem.theme.FinanzaRoyalBlue
import com.finanza.core.designsystem.theme.FinanzaRoyalBlueDark
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.Account

data class WalletBankStyle(
    val brandTitle: String,
    val gradientColors: List<Color>,
    val primaryEmblemColor: Color,
    val secondaryEmblemColor: Color
)

fun resolveWalletBankStyle(account: Account): WalletBankStyle {
    val searchText = "${account.institutionName.orEmpty()} ${account.name}".lowercase()
    return when {
        searchText.contains("bcp") || searchText.contains("credito del peru") -> WalletBankStyle(
            brandTitle = "BCP",
            gradientColors = listOf(Color(0xFF003BB5), Color(0xFF002A8D), Color(0xFF001959)),
            primaryEmblemColor = Color(0xFFFF7800),
            secondaryEmblemColor = Color(0xFF38BDF8)
        )
        searchText.contains("interbank") -> WalletBankStyle(
            brandTitle = "Interbank",
            gradientColors = listOf(Color(0xFF00AD45), Color(0xFF008535), Color(0xFF005723)),
            primaryEmblemColor = Color(0xFF0039A6),
            secondaryEmblemColor = Color(0xFF6EE7B7)
        )
        searchText.contains("bbva") -> WalletBankStyle(
            brandTitle = "BBVA",
            gradientColors = listOf(Color(0xFF0056A3), Color(0xFF072A5E), Color(0xFF041838)),
            primaryEmblemColor = Color(0xFF2DCCCD),
            secondaryEmblemColor = Color(0xFF60A5FA)
        )
        searchText.contains("scotia") -> WalletBankStyle(
            brandTitle = "Scotiabank",
            gradientColors = listOf(Color(0xFFE0241A), Color(0xFFB5140C), Color(0xFF7A0A05)),
            primaryEmblemColor = Color(0xFFFFFFFF),
            secondaryEmblemColor = Color(0xFFFCA5A5)
        )
        searchText.contains("yape") -> WalletBankStyle(
            brandTitle = "Yape",
            gradientColors = listOf(Color(0xFF8B2E9E), Color(0xFF6B1E7B), Color(0xFF471054)),
            primaryEmblemColor = Color(0xFF00D1B2),
            secondaryEmblemColor = Color(0xFFE879F9)
        )
        searchText.contains("plin") -> WalletBankStyle(
            brandTitle = "Plin",
            gradientColors = listOf(Color(0xFF00C2B8), Color(0xFF008C9E), Color(0xFF005C70)),
            primaryEmblemColor = Color(0xFF5EEAD4),
            secondaryEmblemColor = Color(0xFF38BDF8)
        )
        searchText.contains("banbif") -> WalletBankStyle(
            brandTitle = "BanBif",
            gradientColors = listOf(Color(0xFF009CE0), Color(0xFF006EA6), Color(0xFF00456B)),
            primaryEmblemColor = Color(0xFFFF8A1F),
            secondaryEmblemColor = Color(0xFF7DD3FC)
        )
        searchText.contains("pichincha") -> WalletBankStyle(
            brandTitle = "Pichincha",
            gradientColors = listOf(Color(0xFF1F2B47), Color(0xFF152038), Color(0xFF0D1526)),
            primaryEmblemColor = Color(0xFFFFDD00),
            secondaryEmblemColor = Color(0xFFF59E0B)
        )
        searchText.contains("falabella") || searchText.contains("cmr") -> WalletBankStyle(
            brandTitle = "Falabella",
            gradientColors = listOf(Color(0xFF1C8B3E), Color(0xFF13682D), Color(0xFF0B421C)),
            primaryEmblemColor = Color(0xFFA3E635),
            secondaryEmblemColor = Color(0xFF4ADE80)
        )
        account.accountType == "CASH" || searchText.contains("efectivo") -> WalletBankStyle(
            brandTitle = "Efectivo",
            gradientColors = listOf(Color(0xFF1F6346), Color(0xFF154732), Color(0xFF0D2E20)),
            primaryEmblemColor = Color(0xFFFBBF24),
            secondaryEmblemColor = Color(0xFF34D399)
        )
        else -> {
            val baseColor = parseWalletSafeColor(account.colorHex, Color(0xFF4B4E57))
            val lightTone = lerp(baseColor, Color.White, 0.14f)
            val darkTone = lerp(baseColor, Color.Black, 0.38f)
            val label = account.institutionName?.takeIf { it.isNotBlank() } ?: account.name
            WalletBankStyle(
                brandTitle = label,
                gradientColors = listOf(lightTone, baseColor, darkTone),
                primaryEmblemColor = Color(0xFFEB001B),
                secondaryEmblemColor = Color(0xFFF79E1B)
            )
        }
    }
}

private fun parseWalletSafeColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}

/**
 * Billetera consolidada para el Dashboard (Inicio):
 * - Muestra tus tarjetas reales (hasta 3) apiladas una encima de otra, viéndose claramente qué banco es cada una.
 * - NO es deslizable aquí; abajo muestra SIEMPRE el saldo total consolidado (suma de todas tus cuentas).
 * - Al tocarla te lleva a "Mis cuentas".
 */
@Composable
fun ConsolidatedStackedWalletCard(
    accounts: List<Account>,
    totalBalanceFormatted: String,
    balanceVisible: Boolean,
    onToggleVisibility: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val walletShape = RoundedCornerShape(26.dp)
    val visibleCards = remember(accounts) {
        val active = accounts.filter { it.status == "ACTIVE" }
        active.ifEmpty { accounts }.take(3)
    }

    val cardCount = visibleCards.size
    val walletHeight: Dp = when {
        cardCount >= 3 -> 252.dp
        cardCount == 2 -> 224.dp
        else -> 196.dp
    }
    val pocketStartFraction = when {
        cardCount >= 3 -> 0.50f
        cardCount == 2 -> 0.44f
        else -> 0.37f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(walletHeight)
            .shadow(
                elevation = 16.dp,
                shape = walletShape,
                ambientColor = Color.Black.copy(alpha = 0.34f),
                spotColor = Color.Black.copy(alpha = 0.38f)
            )
            .clip(walletShape)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF212226), Color(0xFF1A1B1F)))
            )
            .clickable(onClick = onClick)
    ) {
        // Tarjetas apiladas de atrás hacia adelante: cada una asoma suficiente altura para ver su banco y color
        if (visibleCards.isEmpty()) {
            WalletBankCardFace(
                account = null,
                balanceVisible = balanceVisible,
                compactHeader = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 15.dp, end = 15.dp, top = 14.dp)
                    .height(104.dp)
            )
        } else {
            // La tarjeta trasera va primero (más arriba y ligeramente más angosta), la frontal queda abajo al frente
            val stackedOrder = visibleCards.reversed()
            val stepDp = if (cardCount >= 3) 34.dp else 36.dp
            val baseTopDp = 12.dp

            stackedOrder.forEachIndexed { stackIdx, account ->
                val depthFromFront = (stackedOrder.lastIndex - stackIdx)
                val sideInset = 15.dp + (depthFromFront * 5).dp
                val topOffset = baseTopDp + (stepDp * stackIdx)
                val isFront = stackIdx == stackedOrder.lastIndex

                WalletBankCardFace(
                    account = account,
                    balanceVisible = balanceVisible,
                    compactHeader = !isFront,
                    depthDarkenFactor = depthFromFront * 0.08f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = sideInset, end = sideInset, top = topOffset)
                        .height(98.dp)
                )
            }
        }

        // Bolsillo frontal de cuero grafito con costura punteada y muesca curva central
        WalletStitchedLeatherPocketCanvas(
            pocketTopFraction = pocketStartFraction,
            modifier = Modifier.fillMaxSize()
        )

        // Zona inferior izquierda: SIEMPRE el saldo total consolidado + ojo de privacidad
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, end = 24.dp, bottom = 20.dp)
        ) {
            Text(
                text = "Saldo disponible",
                fontSize = 13.sp,
                color = Color(0xFFA0A4AE),
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = totalBalanceFormatted,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(12.dp))
                WalletEyeToggle(
                    balanceVisible = balanceVisible,
                    onToggle = onToggleVisibility
                )
            }
        }
    }
}

/**
 * Carrusel deslizable de tarjetas bancarias completas para la pantalla "Cuentas financieras"
 * (sin diseño de billetera de cuero): cada tarjeta muestra su marca/color real (BCP, Interbank,
 * Yape, BBVA, etc.), chip metálico, tipo/estado y su saldo individual real.
 */
@Composable
fun SwipeableBankCardsCarousel(
    accounts: List<Account>,
    totalConsolidatedFormatted: String,
    baseCurrency: String,
    balanceVisible: Boolean,
    onToggleVisibility: () -> Unit,
    onSelectAccountMovements: (Account) -> Unit,
    modifier: Modifier = Modifier,
    showConsolidatedBanner: Boolean = true
) {
    val activeAccounts = remember(accounts) {
        val active = accounts.filter { it.status == "ACTIVE" }
        active.ifEmpty { accounts }
    }
    if (activeAccounts.isEmpty()) return

    val hasMultiple = activeAccounts.size > 1
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { activeAccounts.size }
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(
                start = 18.dp,
                end = if (hasMultiple) 34.dp else 18.dp
            ),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val acc = activeAccounts[page]
            FullBankPlasticCard(
                account = acc,
                balanceVisible = balanceVisible,
                onToggleVisibility = onToggleVisibility,
                onClick = { onSelectAccountMovements(acc) }
            )
        }

        if (hasMultiple) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(activeAccounts.size.coerceAtMost(8)) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(if (selected) 22.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) Color(0xFF0047BA) else Color(0xFF0047BA).copy(alpha = 0.20f)
                            )
                    )
                }
            }
        }

        if (showConsolidatedBanner) {
            // Franja compacta con la suma total consolidada
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                shape = RoundedCornerShape(16.dp),
                color = FinanzaIceBlue,
                border = BorderStroke(1.dp, FinanzaRoyalBlue.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Saldo total consolidado ($baseCurrency)",
                            style = MaterialTheme.typography.labelMedium,
                            color = FinanzaTheme.colors.textSecondary,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (activeAccounts.size == 1) "1 cuenta activa" else "${activeAccounts.size} cuentas activas",
                            style = MaterialTheme.typography.labelSmall,
                            color = FinanzaRoyalBlue
                        )
                    }
                    Text(
                        text = totalConsolidatedFormatted,
                        style = MaterialTheme.typography.titleLarge,
                        color = FinanzaRoyalBlueDark,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun FullBankPlasticCard(
    account: Account,
    balanceVisible: Boolean,
    onToggleVisibility: () -> Unit,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(24.dp)
    val style = remember(account) { resolveWalletBankStyle(account) }
    val balanceText = if (balanceVisible) {
        CurrencyFormatter.format(account.currentBalance, account.currency)
    } else {
        "${CurrencyFormatter.symbolFor(account.currency)} ••••••"
    }
    val balanceAnnotated = remember(balanceText, balanceVisible) {
        val dotIndex = if (balanceVisible) balanceText.lastIndexOf('.') else -1
        buildAnnotatedString {
            if (dotIndex > 0) {
                withStyle(SpanStyle(color = Color.White)) {
                    append(balanceText.substring(0, dotIndex))
                }
                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.56f))) {
                    append(balanceText.substring(dotIndex))
                }
            } else {
                withStyle(SpanStyle(color = Color.White)) {
                    append(balanceText)
                }
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(186.dp)
            .shadow(
                elevation = 12.dp,
                shape = cardShape,
                ambientColor = style.gradientColors.last().copy(alpha = 0.35f),
                spotColor = style.gradientColors.last().copy(alpha = 0.40f)
            )
            .clip(cardShape)
            .clickable(onClick = onClick),
        shape = cardShape,
        color = style.gradientColors.first(),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(style.gradientColors))
        ) {
            // Reflejos metálicos y ondas suaves sobre la tarjeta bancaria
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cw = size.width
                val ch = size.height

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(cw * 0.85f, ch * 0.20f),
                        radius = cw * 0.55f
                    ),
                    radius = cw * 0.55f,
                    center = Offset(cw * 0.85f, ch * 0.20f)
                )

                val diagonalSheen = Path().apply {
                    moveTo(cw * 0.42f, 0f)
                    lineTo(cw * 0.68f, 0f)
                    lineTo(cw * 0.44f, ch)
                    lineTo(cw * 0.18f, ch)
                    close()
                }
                drawPath(
                    path = diagonalSheen,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)
                    )
                )

                // Acento curvo sutil con el color característico del banco
                val accentArc = Path().apply {
                    moveTo(cw * 0.56f, ch)
                    cubicTo(cw * 0.70f, ch * 0.72f, cw * 0.86f, ch * 0.52f, cw, ch * 0.42f)
                }
                drawPath(
                    path = accentArc,
                    color = style.primaryEmblemColor.copy(alpha = 0.45f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Fila superior: emblema + marca del banco (izq) y chip + moneda (der)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(modifier = Modifier.size(width = 30.dp, height = 19.dp)) {
                        val r = size.height / 2f
                        drawCircle(color = style.primaryEmblemColor, radius = r, center = Offset(r, r))
                        drawCircle(
                            color = style.secondaryEmblemColor.copy(alpha = 0.90f),
                            radius = r,
                            center = Offset(size.width - r, r)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = style.brandTitle,
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 15.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = account.name,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.82f),
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Chip metálico dorado sutil
                    Canvas(modifier = Modifier.size(width = 34.dp, height = 24.dp)) {
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFFF59E0B))
                            ),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                        drawLine(
                            color = Color.Black.copy(alpha = 0.25f),
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = Color.Black.copy(alpha = 0.25f),
                            start = Offset(size.width * 0.35f, 0f),
                            end = Offset(size.width * 0.35f, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = Color.Black.copy(alpha = 0.25f),
                            start = Offset(size.width * 0.65f, 0f),
                            end = Offset(size.width * 0.65f, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }

                // Zona inferior: saldo individual grande + ojo + moneda
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Saldo disponible",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.78f),
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = balanceAnnotated,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.6).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .clickable(onClick = onToggleVisibility),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (balanceVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (balanceVisible) "Ocultar saldo" else "Mostrar saldo",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f))
                    ) {
                        Text(
                            text = account.currency,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletBankCardFace(
    account: Account?,
    balanceVisible: Boolean,
    compactHeader: Boolean,
    depthDarkenFactor: Float = 0f,
    modifier: Modifier = Modifier
) {
    val bankStyle = remember(account) {
        if (account != null) {
            resolveWalletBankStyle(account)
        } else {
            WalletBankStyle(
                brandTitle = "Akafyn Card",
                gradientColors = listOf(Color(0xFF42444B), Color(0xFF5A5D66), Color(0xFF484B52)),
                primaryEmblemColor = Color(0xFFEB001B),
                secondaryEmblemColor = Color(0xFFF79E1B)
            )
        }
    }
    val shadedColors = remember(bankStyle, depthDarkenFactor) {
        if (depthDarkenFactor <= 0f) {
            bankStyle.gradientColors
        } else {
            bankStyle.gradientColors.map { lerp(it, Color.Black, depthDarkenFactor.coerceIn(0f, 0.35f)) }
        }
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (depthDarkenFactor == 0f) 6.dp else 2.dp,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                ambientColor = Color.Black.copy(alpha = 0.38f),
                spotColor = Color.Black.copy(alpha = 0.38f)
            )
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(Brush.linearGradient(shadedColors))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cw = size.width
            val ch = size.height

            val sheen1 = Path().apply {
                moveTo(cw * 0.16f, ch)
                lineTo(cw * 0.36f, 0f)
                lineTo(cw * 0.56f, 0f)
                lineTo(cw * 0.34f, ch)
                close()
            }
            drawPath(
                path = sheen1,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.02f))
                )
            )

            val sheen2 = Path().apply {
                moveTo(cw * 0.46f, 0f)
                lineTo(cw * 0.64f, 0f)
                lineTo(cw * 0.80f, ch)
                lineTo(cw * 0.56f, ch)
                close()
            }
            drawPath(path = sheen2, color = Color.Black.copy(alpha = 0.10f))

            // Borde luminoso superior para separar visualmente las tarjetas apiladas
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(0f, 1.dp.toPx()),
                end = Offset(cw, 1.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compactHeader) 8.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(width = 26.dp, height = 16.dp)) {
                val r = size.height / 2f
                drawCircle(color = bankStyle.primaryEmblemColor, radius = r, center = Offset(r, r))
                drawCircle(
                    color = bankStyle.secondaryEmblemColor.copy(alpha = 0.90f),
                    radius = r,
                    center = Offset(size.width - r, r)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = bankStyle.brandTitle,
                fontSize = if (compactHeader) 12.sp else 13.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(10.dp))
            val rightLabel = when {
                account == null -> "Agrega tu primera cuenta"
                !balanceVisible -> "••••  ${account.currency}"
                account.name.equals(bankStyle.brandTitle, ignoreCase = true) -> account.currency
                else -> "${account.name}  •  ${account.currency}"
            }
            Text(
                text = rightLabel,
                fontSize = if (compactHeader) 11.sp else 11.5.sp,
                color = Color.White.copy(alpha = 0.90f),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun WalletStitchedLeatherPocketCanvas(
    pocketTopFraction: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val notchDepthFraction = 0.14f

        val pocketPath = buildLeatherPocketPath(w, h, pocketTopFraction, notchDepthFraction, inset = 0f)
        val stitchPath = buildLeatherPocketPath(w, h, pocketTopFraction, notchDepthFraction, inset = 7.5.dp.toPx())

        // Sombra proyectada del borde superior del bolsillo sobre las tarjetas
        val shadowTopPath = buildLeatherPocketTopEdge(w, h, pocketTopFraction, notchDepthFraction, yOffset = (-2.5).dp.toPx())
        drawPath(
            path = shadowTopPath,
            color = Color.Black.copy(alpha = 0.48f),
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
        )

        // Cuerpo principal del bolsillo de cuero mate oscuro
        drawPath(
            path = pocketPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF393A40),
                    Color(0xFF2B2C31),
                    Color(0xFF202125)
                ),
                startY = h * pocketTopFraction,
                endY = h
            )
        )

        // Micro-textura sutil de cuero mate
        val stepX = 14.dp.toPx()
        val stepY = 12.dp.toPx()
        var y = h * (pocketTopFraction + 0.05f)
        var rowIdx = 0
        while (y < h - 8.dp.toPx()) {
            var x = if (rowIdx % 2 == 0) 10.dp.toPx() else 17.dp.toPx()
            while (x < w - 10.dp.toPx()) {
                drawCircle(
                    color = if ((rowIdx + x.toInt()) % 3 == 0) {
                        Color.White.copy(alpha = 0.028f)
                    } else {
                        Color.Black.copy(alpha = 0.045f)
                    },
                    radius = 1.dp.toPx(),
                    center = Offset(x, y)
                )
                x += stepX
            }
            y += stepY
            rowIdx++
        }

        // Bisel superior fino iluminado
        drawPath(
            path = buildLeatherPocketTopEdge(w, h, pocketTopFraction, notchDepthFraction, yOffset = 0.8.dp.toPx()),
            color = Color.White.copy(alpha = 0.14f),
            style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Remaches sutiles en ambos hombros
        val rivetY = h * pocketTopFraction + 20.dp.toPx()
        val rivetRadius = 5.5.dp.toPx()
        listOf(22.dp.toPx(), w - 22.dp.toPx()).forEach { cx ->
            drawCircle(color = Color(0xFF1F2024), radius = rivetRadius, center = Offset(cx, rivetY))
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = rivetRadius,
                center = Offset(cx, rivetY),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Costura punteada gris claro recorriendo todo el bolsillo y la curva central
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()), 0f)
        drawPath(
            path = stitchPath,
            color = Color.Black.copy(alpha = 0.40f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashEffect)
        )
        drawPath(
            path = stitchPath,
            color = Color(0xFF9EA2AC).copy(alpha = 0.62f),
            style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashEffect)
        )
    }
}

@Composable
private fun WalletEyeToggle(
    balanceVisible: Boolean,
    onToggle: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(25.dp)
            .clip(CircleShape)
            .background(Color(0xFF8C909A).copy(alpha = 0.85f))
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (balanceVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
            contentDescription = if (balanceVisible) "Ocultar saldo" else "Mostrar saldo",
            tint = Color(0xFF202125),
            modifier = Modifier.size(15.dp)
        )
    }
}

private fun buildLeatherPocketPath(
    w: Float,
    h: Float,
    topFraction: Float,
    notchDepthFraction: Float,
    inset: Float
): Path {
    val topY = h * topFraction + inset
    val notchBottomY = h * (topFraction + notchDepthFraction) + inset
    val cornerR = (w * 0.07f - inset * 0.5f).coerceAtLeast(10f)
    val left = inset
    val right = w - inset
    val bottom = h - inset
    val shoulderLeftX = w * 0.32f
    val shoulderRightX = w * 0.68f

    return Path().apply {
        moveTo(left, topY + cornerR)
        quadraticTo(left, topY, left + cornerR, topY)
        lineTo(shoulderLeftX, topY)
        cubicTo(w * 0.39f, topY, w * 0.41f, notchBottomY, w * 0.50f, notchBottomY)
        cubicTo(w * 0.59f, notchBottomY, w * 0.61f, topY, shoulderRightX, topY)
        lineTo(right - cornerR, topY)
        quadraticTo(right, topY, right, topY + cornerR)
        lineTo(right, bottom - cornerR)
        quadraticTo(right, bottom, right - cornerR, bottom)
        lineTo(left + cornerR, bottom)
        quadraticTo(left, bottom, left, bottom - cornerR)
        close()
    }
}

private fun buildLeatherPocketTopEdge(
    w: Float,
    h: Float,
    topFraction: Float,
    notchDepthFraction: Float,
    yOffset: Float
): Path {
    val topY = h * topFraction + yOffset
    val notchBottomY = h * (topFraction + notchDepthFraction) + yOffset
    val cornerR = (w * 0.07f).coerceAtLeast(10f)
    val shoulderLeftX = w * 0.32f
    val shoulderRightX = w * 0.68f

    return Path().apply {
        moveTo(0f, topY + cornerR)
        quadraticTo(0f, topY, cornerR, topY)
        lineTo(shoulderLeftX, topY)
        cubicTo(w * 0.39f, topY, w * 0.41f, notchBottomY, w * 0.50f, notchBottomY)
        cubicTo(w * 0.59f, notchBottomY, w * 0.61f, topY, shoulderRightX, topY)
        lineTo(w - cornerR, topY)
        quadraticTo(w, topY, w, topY + cornerR)
    }
}
