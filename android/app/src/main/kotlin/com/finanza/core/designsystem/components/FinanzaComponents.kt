package com.finanza.core.designsystem.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaOrange
import com.finanza.core.designsystem.theme.FinanzaOrangeBright
import com.finanza.core.designsystem.theme.FinanzaRoyalBlue
import com.finanza.core.designsystem.theme.FinanzaRoyalBlueDark
import com.finanza.core.designsystem.theme.FinanzaRoyalBlueMid
import com.finanza.core.designsystem.theme.FinanzaTheme

@Composable
fun FinanzaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = FinanzaTheme.colors
    val cardModifier = if (onClick != null) {
        modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick)
    } else {
        modifier
    }
    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceCard),
        border = BorderStroke(1.dp, colors.borderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 2.dp)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun FinanzaGradientHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val brush = Brush.linearGradient(
        colors = listOf(
            FinanzaRoyalBlueDark,
            FinanzaRoyalBlue,
            FinanzaRoyalBlueMid
        )
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp
    ) {
        Box(modifier = Modifier.background(brush)) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val orangeAccent = Path().apply {
                    moveTo(size.width * 0.78f, 0f)
                    quadraticTo(size.width * 0.94f, size.height * 0.45f, size.width, size.height * 0.35f)
                    lineTo(size.width, 0f)
                    close()
                }
                drawPath(
                    path = orangeAccent,
                    brush = Brush.linearGradient(
                        listOf(FinanzaOrange.copy(alpha = 0.85f), FinanzaOrangeBright.copy(alpha = 0.55f))
                    )
                )
            }
            Column(
                modifier = Modifier.padding(20.dp),
                content = content
            )
        }
    }
}

/**
 * Cabecera azul real estilo banca con curva sutil naranja y soporte para navegación trasera y acciones.
 */
@Composable
fun FinanzaBlueHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    listOf(FinanzaRoyalBlueDark, FinanzaRoyalBlue, FinanzaRoyalBlueMid)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val orangeWave = Path().apply {
                moveTo(size.width * 0.72f, size.height)
                quadraticTo(size.width * 0.86f, size.height * 0.25f, size.width, size.height * 0.12f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(
                path = orangeWave,
                brush = Brush.linearGradient(
                    listOf(FinanzaOrange, FinanzaOrangeBright)
                )
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
            actions()
        }
    }
}

@Composable
fun FinanzaPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = FinanzaOrange,
            contentColor = Color.White,
            disabledContainerColor = FinanzaOrange.copy(alpha = 0.40f),
            disabledContentColor = Color.White.copy(alpha = 0.75f)
        )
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
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun FinanzaSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = FinanzaTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, colors.brandBlue.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.brandBlue)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun FinanzaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    errorText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    singleLine: Boolean = true
) {
    val colors = FinanzaTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = if (placeholder.isNotBlank()) ({ Text(placeholder, color = colors.textSecondary) }) else null,
            leadingIcon = leadingIcon?.let {
                { Icon(imageVector = it, contentDescription = null, tint = colors.brandBlue) }
            },
            isError = errorText != null,
            singleLine = singleLine,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onDone = { onImeAction?.invoke() },
                onNext = { onImeAction?.invoke() }
            ),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceCard,
                unfocusedContainerColor = colors.surfaceElevated.copy(alpha = if (colors.isDark) 1f else 0.55f),
                errorContainerColor = colors.surfaceCard,
                focusedBorderColor = colors.brandBlue,
                unfocusedBorderColor = colors.borderSubtle,
                errorBorderColor = colors.expense,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedLabelColor = colors.brandBlue,
                unfocusedLabelColor = colors.textSecondary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.expense,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
fun FinanzaPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    errorText: String? = null,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null
) {
    var visible by remember { mutableStateOf(false) }
    val colors = FinanzaTheme.colors

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            leadingIcon = leadingIcon?.let {
                { Icon(imageVector = it, contentDescription = null, tint = colors.brandBlue) }
            },
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña",
                        tint = colors.textSecondary
                    )
                }
            },
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            isError = errorText != null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onDone = { onImeAction?.invoke() },
                onNext = { onImeAction?.invoke() }
            ),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceCard,
                unfocusedContainerColor = colors.surfaceElevated.copy(alpha = if (colors.isDark) 1f else 0.55f),
                errorContainerColor = colors.surfaceCard,
                focusedBorderColor = colors.brandBlue,
                unfocusedBorderColor = colors.borderSubtle,
                errorBorderColor = colors.expense,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedLabelColor = colors.brandBlue,
                unfocusedLabelColor = colors.textSecondary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.expense,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
fun FinanzaTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    val colors = FinanzaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.brandBlueSoft)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Volver",
                    tint = colors.brandBlue
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        actions()
    }
}

@Composable
fun FinanzaLoadingState(
    message: String = "Cargando información financiera...",
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "finanzaLoading")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )
    val shimmerProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerProgress"
    )
    val haloAlpha by transition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = Color(0xFF03236B).copy(alpha = 0.10f),
                    spotColor = Color(0xFF03236B).copy(alpha = 0.14f)
                ),
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2ECFA))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 3.5.dp.toPx()
                        val inset = strokePx + 3.dp.toPx()
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF38BDF8).copy(alpha = haloAlpha),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension * 0.52f
                        )
                        drawArc(
                            color = Color(0xFFE8F0FE),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFF38BDF8),
                                    Color(0xFF0047BA),
                                    Color(0xFF02113B)
                                )
                            ),
                            startAngle = orbitAngle,
                            sweepAngle = 250f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF02113B),
                                        Color(0xFF0047BA),
                                        Color(0xFF1F74E6)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        FinanzaEmblemGlyph(
                            size = 24.dp,
                            primaryColor = Color.White,
                            accentColor = Color(0xFF7DD3FC)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "AKAFYN",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.8.sp,
                    color = Color(0xFF1F74E6)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF061B4E),
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Canvas(
                    modifier = Modifier
                        .width(128.dp)
                        .height(4.dp)
                ) {
                    val radius = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = Color(0xFFE8F0FE),
                        cornerRadius = radius
                    )
                    val thumbWidth = size.width * 0.42f
                    val travel = size.width - thumbWidth
                    val left = travel * shimmerProgress
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF02113B), Color(0xFF0047BA), Color(0xFF38BDF8)),
                            startX = left,
                            endX = left + thumbWidth
                        ),
                        topLeft = Offset(left, 0f),
                        size = Size(thumbWidth, size.height),
                        cornerRadius = radius
                    )
                }
            }
        }
    }
}

@Composable
fun FinanzaEmptyState(
    title: String,
    subtitle: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector = Icons.Rounded.Inbox,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.brandBlueSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = colors.brandBlue, modifier = Modifier.size(32.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, textAlign = TextAlign.Center)
            if (!actionText.isNullOrBlank() && onAction != null) {
                Spacer(modifier = Modifier.height(20.dp))
                FinanzaPrimaryButton(
                    text = actionText,
                    onClick = onAction,
                    modifier = Modifier.width(220.dp)
                )
            }
        }
    }
}

@Composable
fun FinanzaErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.expenseSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = colors.expense,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No se pudo cargar",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            FinanzaPrimaryButton(
                text = "Reintentar",
                onClick = onRetry,
                modifier = Modifier.width(180.dp)
            )
        }
    }
}

@Composable
fun <T> FinanzaFilterChipsRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanzaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelect(value) },
                shape = RoundedCornerShape(50),
                color = if (isSelected) colors.brandBlue else colors.brandBlueSoft,
                border = if (isSelected) null else BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) Color.White else colors.textPrimary,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/**
 * Monograma geométrico Akafyn (ápice 'A' ascendente + barra de pulso celeste + punto de crecimiento).
 */
@Composable
fun FinanzaEmblemGlyph(
    size: Dp = 24.dp,
    primaryColor: Color = Color.White,
    accentColor: Color = Color(0xFF7DD3FC),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val legStroke = w * 0.145f
        val barStroke = w * 0.112f

        // Pierna derecha descendente con sutil brillo hielo
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(primaryColor, accentColor.copy(alpha = 0.85f)),
                start = Offset(w * 0.50f, h * 0.14f),
                end = Offset(w * 0.82f, h * 0.82f)
            ),
            start = Offset(w * 0.50f, h * 0.14f),
            end = Offset(w * 0.82f, h * 0.82f),
            strokeWidth = legStroke,
            cap = StrokeCap.Round
        )
        // Pierna izquierda ascendente en blanco nítido
        drawLine(
            color = primaryColor,
            start = Offset(w * 0.18f, h * 0.82f),
            end = Offset(w * 0.50f, h * 0.14f),
            strokeWidth = legStroke,
            cap = StrokeCap.Round
        )
        // Barra transversal ascendente estilo pulso financiero
        drawLine(
            color = accentColor,
            start = Offset(w * 0.33f, h * 0.64f),
            end = Offset(w * 0.67f, h * 0.50f),
            strokeWidth = barStroke,
            cap = StrokeCap.Round
        )
        // Punto focal de crecimiento centrado en la base
        drawCircle(
            color = Color(0xFF38BDF8),
            radius = w * 0.072f,
            center = Offset(w * 0.50f, h * 0.82f)
        )
    }
}

/**
 * Logotipo moderno Akafyn (medallón Midnight Glass + tipografía geométrica en dos tonos).
 */
@Composable
fun FinanzaLogoMark(
    onDarkHeader: Boolean = true,
    modifier: Modifier = Modifier
) {
    val primaryTextColor = if (onDarkHeader) Color.White else Color(0xFF061B4E)
    val accentTextColor = if (onDarkHeader) Color(0xFFBAE6FD) else Color(0xFF0047BA)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(31.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (onDarkHeader) {
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.White.copy(alpha = 0.08f)
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF02113B),
                                Color(0xFF0047BA),
                                Color(0xFF1F74E6)
                            )
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (onDarkHeader) Color.White.copy(alpha = 0.30f) else Color.Transparent,
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            FinanzaEmblemGlyph(
                size = 18.dp,
                primaryColor = Color.White,
                accentColor = Color(0xFF7DD3FC)
            )
        }
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = primaryTextColor)) { append("Aka") }
                withStyle(SpanStyle(color = accentTextColor)) { append("fyn") }
            },
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.6).sp
        )
    }
}

@Composable
fun FinanzaBrandBadge(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        FinanzaLogoMark(onDarkHeader = FinanzaTheme.colors.isDark)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Inteligencia financiera personal",
            style = MaterialTheme.typography.labelSmall,
            color = FinanzaTheme.colors.textSecondary
        )
    }
}
