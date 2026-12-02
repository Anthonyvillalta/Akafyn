package com.finanza.presentation.onboarding

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.finanza.core.designsystem.components.FinanzaLogoMark
import com.finanza.core.designsystem.components.FinanzaPrimaryButton
import com.finanza.core.designsystem.components.FinanzaSecondaryButton
import com.finanza.core.designsystem.theme.FinanzaIceBlue
import com.finanza.core.designsystem.theme.FinanzaOrange
import com.finanza.core.designsystem.theme.FinanzaOrangeBright
import com.finanza.core.designsystem.theme.FinanzaRoyalBlue
import com.finanza.core.designsystem.theme.FinanzaRoyalBlueDark
import com.finanza.core.designsystem.theme.FinanzaRoyalBlueMid
import com.finanza.core.designsystem.theme.FinanzaTheme
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val stepLabel: String,
    val title: String,
    val description: String,
    val proTip: String,
    val icon: ImageVector
)

private val onboardingPages = listOf(
    OnboardingPage(
        stepLabel = "PASO 1 DE 4",
        title = "Primero, crea tu cuenta financiera",
        description = "Al entrar, registra tu cuenta bancaria, efectivo o billetera digital (Yape/Plin) con tu saldo actual. Todo tu control nace desde tus cuentas.",
        proTip = "Puedes tener varias cuentas en Soles (S/), Dólares ($) o Euros (€).",
        icon = Icons.Rounded.AccountBalanceWallet
    ),
    OnboardingPage(
        stepLabel = "PASO 2 DE 4",
        title = "Registra ingresos y gastos en segundos",
        description = "Usa el botón central azul (+) para anotar cada entrada o salida, elegir categoría, método de pago y adjuntar foto del comprobante.",
        proTip = "Tus saldos se actualizan solos y con precisión exacta al instante.",
        icon = Icons.Rounded.AddCircleOutline
    ),
    OnboardingPage(
        stepLabel = "PASO 3 DE 4",
        title = "Crea presupuestos y metas de ahorro",
        description = "Fija límites mensuales por categoría con alertas automáticas al 50%, 80% y 100%, y ahorra para tus metas sin duplicar gastos.",
        proTip = "Programa pagos recurrentes para no olvidar servicios ni suscripciones.",
        icon = Icons.Rounded.Savings
    ),
    OnboardingPage(
        stepLabel = "PASO 4 DE 4",
        title = "Domina tus métricas y reportes",
        description = "Visualiza gráficos claros de ingresos, gastos y evolución de saldo, y exporta reportes profesionales en PDF o Excel cuando quieras.",
        proTip = "Al iniciar sesión te guiaremos en vivo sobre cada botón del panel.",
        icon = Icons.Rounded.Insights
    )
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val colors = FinanzaTheme.colors
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == onboardingPages.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Cabecera superior Azul Real con logo y botón Omitir
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(FinanzaRoyalBlueDark, FinanzaRoyalBlue, FinanzaRoyalBlueMid)
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FinanzaLogoMark(onDarkHeader = true)
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.completeOnboarding(onFinished) }) {
                        Text(
                            text = "Omitir guía",
                            color = Color.White.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tu guía rápida para empezar",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Te mostramos el orden ideal para configurar tu dinero.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f)
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // Contenido paginado de los 4 pasos
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { index ->
            val page = onboardingPages[index]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = FinanzaIceBlue,
                    border = BorderStroke(1.dp, FinanzaRoyalBlue.copy(alpha = 0.16f))
                ) {
                    Text(
                        text = page.stepLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = FinanzaRoyalBlue,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(32.dp),
                            ambientColor = FinanzaRoyalBlue.copy(alpha = 0.25f),
                            spotColor = FinanzaRoyalBlue.copy(alpha = 0.25f)
                        )
                        .clip(RoundedCornerShape(32.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(FinanzaRoyalBlueDark, FinanzaRoyalBlue, FinanzaRoyalBlueMid)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = page.icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(54.dp)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(FinanzaOrangeBright, FinanzaOrange)))
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                Text(
                    text = page.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = page.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(FinanzaOrange.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = FinanzaOrange,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = page.proTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Indicadores de página + botones de navegación
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .padding(bottom = 18.dp)
                    .animateContentSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(onboardingPages.size) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(8.dp)
                            .width(if (active) 28.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (active) FinanzaOrange else colors.borderSubtle)
                    )
                }
            }

            if (pagerState.currentPage > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FinanzaSecondaryButton(
                        text = "Anterior",
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        },
                        modifier = Modifier.weight(0.42f)
                    )
                    FinanzaPrimaryButton(
                        text = if (isLast) "Empezar ahora" else "Siguiente",
                        onClick = {
                            if (isLast) {
                                viewModel.completeOnboarding(onFinished)
                            } else {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                        modifier = Modifier.weight(0.58f)
                    )
                }
            } else {
                FinanzaPrimaryButton(
                    text = "Siguiente paso",
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(1) }
                    }
                )
            }
        }
    }
}
