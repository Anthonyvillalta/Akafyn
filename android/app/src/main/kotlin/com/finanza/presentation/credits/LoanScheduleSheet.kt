package com.finanza.presentation.credits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.domain.model.LoanItem
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.pow

enum class ScheduleRowStatus {
    PAID,
    OVERDUE,
    NEXT,
    PENDING
}

data class LoanScheduleRow(
    val installmentNumber: Int,
    val dueDate: LocalDate,
    val dueDateLabel: String,
    val capitalAmount: BigDecimal,
    val interestAmount: BigDecimal,
    val insuranceAmount: BigDecimal,
    val quotaAmount: BigDecimal,
    val remainingBalanceAfter: BigDecimal,
    val status: ScheduleRowStatus
)

/**
 * Genera el cronograma de pagos completo (cuotas 1..N) estilo banco peruano:
 * desglosa Capital, Interés (según TEM o TEA), Seguro desgravamen, Cuota y Saldo pendiente,
 * cuadrando al céntimo con el saldo pendiente actual del préstamo.
 */
internal fun buildLoanAmortizationSchedule(
    loan: LoanItem,
    today: LocalDate = LocalDate.now()
): List<LoanScheduleRow> {
    val total = loan.totalInstallments.coerceAtLeast(1)
    val paidCount = loan.paidInstallments.coerceIn(0, total)
    val nextDate = runCatching { LocalDate.parse(loan.nextPaymentDate) }.getOrDefault(today)
    val anchorDay = loan.paymentDay.coerceIn(1, 31)
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    // Tasa efectiva mensual (TEM): prioriza TEM explícita, si no la deriva desde TEA
    val monthlyRate = when {
        loan.tem != null && loan.tem > BigDecimal.ZERO -> loan.tem.toDouble() / 100.0
        loan.tea != null && loan.tea > BigDecimal.ZERO -> (1.0 + loan.tea.toDouble() / 100.0).pow(1.0 / 12.0) - 1.0
        else -> 0.0
    }

    val totalInsurance = loan.insuranceAmount?.takeIf { it > BigDecimal.ZERO } ?: BigDecimal.ZERO
    val monthlyInsuranceBase = if (totalInsurance > BigDecimal.ZERO) {
        totalInsurance.divide(BigDecimal(total), 2, RoundingMode.HALF_UP)
    } else {
        BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
    }

    val baseQuota = loan.monthlyInstallment.setScale(2, RoundingMode.HALF_UP)
    val paidPaymentsByNum = loan.payments
        .filter { it.installmentNumber != null }
        .associateBy { it.installmentNumber!! }

    // Calcula montos exactos de cada cuota para que las pendientes sumen exactamente `loan.remainingBalance`
    val quotas = MutableList(total) { baseQuota }
    for (idx in 0 until paidCount) {
        val num = idx + 1
        val recorded = paidPaymentsByNum[num]?.amount?.setScale(2, RoundingMode.HALF_UP)
        quotas[idx] = recorded ?: baseQuota
    }

    var remainingPayable = loan.remainingBalance.setScale(2, RoundingMode.HALF_UP).max(BigDecimal.ZERO)
    for (idx in paidCount until total) {
        val isLast = idx == total - 1
        val quota = if (isLast) {
            remainingPayable
        } else {
            baseQuota.min(remainingPayable)
        }
        quotas[idx] = quota.setScale(2, RoundingMode.HALF_UP)
        remainingPayable = remainingPayable.subtract(quotas[idx]).max(BigDecimal.ZERO)
    }

    // Saldo total de cuotas al inicio del crédito (pagadas + saldo pendiente actual)
    val totalPaidPart = quotas.take(paidCount).fold(BigDecimal.ZERO) { acc, v -> acc.add(v) }
    var runningRemainingBalance = totalPaidPart.add(loan.remainingBalance.setScale(2, RoundingMode.HALF_UP))
    var capitalBalance = (loan.financedAmount ?: loan.principalAmount).setScale(2, RoundingMode.HALF_UP)
    var remainingInsurance = totalInsurance.setScale(2, RoundingMode.HALF_UP)

    val rows = ArrayList<LoanScheduleRow>(total)
    for (idx in 0 until total) {
        val num = idx + 1
        val isLast = idx == total - 1
        val monthOffset = (num - (paidCount + 1)).toLong()
        val dueDate = if (monthOffset == 0L) {
            nextDate
        } else {
            val targetYm = YearMonth.from(nextDate).plusMonths(monthOffset)
            targetYm.atDay(anchorDay.coerceIn(1, targetYm.lengthOfMonth()))
        }

        val quota = quotas[idx]
        val rawInterest = if (monthlyRate > 0.0 && capitalBalance > BigDecimal.ZERO) {
            BigDecimal.valueOf(capitalBalance.toDouble() * monthlyRate).setScale(2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }
        val insurance = if (totalInsurance > BigDecimal.ZERO) {
            val targetIns = if (isLast) remainingInsurance else monthlyInsuranceBase.min(remainingInsurance)
            targetIns.min(quota).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }
        remainingInsurance = remainingInsurance.subtract(insurance).max(BigDecimal.ZERO)
        val maxInterest = quota.subtract(insurance).max(BigDecimal.ZERO)
        val interest = rawInterest.min(maxInterest)
        val capital = quota.subtract(interest).subtract(insurance).max(BigDecimal.ZERO)

        capitalBalance = capitalBalance.subtract(capital).max(BigDecimal.ZERO)
        runningRemainingBalance = runningRemainingBalance.subtract(quota).max(BigDecimal.ZERO)

        val status = when {
            num <= paidCount || loan.status == "PAID_OFF" -> ScheduleRowStatus.PAID
            num == paidCount + 1 && dueDate.isBefore(today) -> ScheduleRowStatus.OVERDUE
            num == paidCount + 1 -> ScheduleRowStatus.NEXT
            else -> ScheduleRowStatus.PENDING
        }

        rows += LoanScheduleRow(
            installmentNumber = num,
            dueDate = dueDate,
            dueDateLabel = dueDate.format(formatter),
            capitalAmount = capital,
            interestAmount = interest,
            insuranceAmount = insurance,
            quotaAmount = quota,
            remainingBalanceAfter = runningRemainingBalance,
            status = status
        )
    }

    return rows
}

@Composable
internal fun LoanScheduleSheetContent(
    loan: LoanItem,
    onDismiss: () -> Unit,
    onPayNextClick: () -> Unit
) {
    val allRows = remember(loan) { buildLoanAmortizationSchedule(loan) }
    val showInsuranceCol = remember(loan, allRows) {
        (loan.insuranceAmount != null && loan.insuranceAmount > BigDecimal.ZERO) ||
            allRows.any { it.insuranceAmount > BigDecimal.ZERO }
    }
    val paidRowsCount = remember(allRows) { allRows.count { it.status == ScheduleRowStatus.PAID } }
    val pendingRowsCount = remember(allRows) { allRows.count { it.status != ScheduleRowStatus.PAID } }

    // 0 = Todas, 1 = Pendientes, 2 = Pagadas
    var filterTab by remember { mutableIntStateOf(0) }
    val visibleRows = remember(allRows, filterTab) {
        when (filterTab) {
            1 -> allRows.filter { it.status != ScheduleRowStatus.PAID }
            2 -> allRows.filter { it.status == ScheduleRowStatus.PAID }
            else -> allRows
        }
    }

    val sumCapital = remember(visibleRows) { visibleRows.fold(BigDecimal.ZERO) { a, r -> a.add(r.capitalAmount) } }
    val sumInterest = remember(visibleRows) { visibleRows.fold(BigDecimal.ZERO) { a, r -> a.add(r.interestAmount) } }
    val sumInsurance = remember(visibleRows) { visibleRows.fold(BigDecimal.ZERO) { a, r -> a.add(r.insuranceAmount) } }
    val sumQuota = remember(visibleRows) { visibleRows.fold(BigDecimal.ZERO) { a, r -> a.add(r.quotaAmount) } }
    val symbol = CurrencyFormatter.symbolFor(loan.currency)
    val tableHScroll = rememberScrollState()
    val tableWidth = if (showInsuranceCol) 660.dp else 586.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Drag handle
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(42.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(CrCardBorder)
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(CrMidnightDeep, CrCobalt, CrAzure))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CalendarMonth, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CRONOGRAMA DE PAGOS · ${loan.lenderName.uppercase(Locale.forLanguageTag("es-PE"))}",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp,
                    color = CrCobalt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = loan.name,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CrInkTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(CrSoftSurface)
                    .border(1.dp, CrCardBorder, CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, "Cerrar", tint = CrInkMuted, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Resumen compacto (3 KPIs)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScheduleKpiMiniTile(
                label = "Cuotas",
                value = "${loan.paidInstallments}/${loan.totalInstallments}",
                accent = CrCobalt,
                modifier = Modifier.weight(0.85f)
            )
            ScheduleKpiMiniTile(
                label = "Valor cuota",
                value = CurrencyFormatter.format(loan.monthlyInstallment, loan.currency),
                accent = CrInkTitle,
                modifier = Modifier.weight(1.05f)
            )
            ScheduleKpiMiniTile(
                label = "Saldo pend.",
                value = CurrencyFormatter.format(loan.remainingBalance, loan.currency),
                accent = if (loan.remainingBalance <= BigDecimal.ZERO) CrEmerald else CrRose,
                modifier = Modifier.weight(1.1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Filtros rápidos: Todas | Pendientes | Pagadas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            ScheduleFilterPill("Todas (${allRows.size})", filterTab == 0, { filterTab = 0 }, Modifier.weight(1f))
            ScheduleFilterPill("Pend. ($pendingRowsCount)", filterTab == 1, { filterTab = 1 }, Modifier.weight(1f))
            ScheduleFilterPill("Pagadas ($paidRowsCount)", filterTab == 2, { filterTab = 2 }, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Desliza horizontalmente la tabla para ver Capital, Interés, Cuota y Saldo.",
            fontSize = 11.sp,
            color = CrInkMuted
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Tabla bancaria tipo cronograma de pagos (scroll horizontal + vertical)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.dp, CrCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(tableHScroll)
            ) {
                Column(modifier = Modifier.width(tableWidth)) {
                    // Cabecera fija de tabla (Midnight Navy)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(listOf(CrMidnightDeep, CrMidnightNavy, CrCobalt))
                            )
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableHeaderCell("N.º", 42.dp, TextAlign.Center)
                        TableHeaderCell("Vencimiento", 92.dp, TextAlign.Start)
                        TableHeaderCell("Capital", 84.dp, TextAlign.End)
                        TableHeaderCell("Interés", 80.dp, TextAlign.End)
                        if (showInsuranceCol) {
                            TableHeaderCell("Seguro", 74.dp, TextAlign.End)
                        }
                        TableHeaderCell("Cuota ($symbol)", 88.dp, TextAlign.End)
                        TableHeaderCell("Saldo ($symbol)", 96.dp, TextAlign.End)
                        TableHeaderCell("Estado", 84.dp, TextAlign.Center)
                    }

                    // Filas desplazables verticalmente
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (visibleRows.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text("No hay cuotas en este filtro.", fontSize = 13.sp, color = CrInkMuted)
                            }
                        } else {
                            visibleRows.forEachIndexed { idx, row ->
                                val rowBg = when (row.status) {
                                    ScheduleRowStatus.NEXT -> CrIceBg
                                    ScheduleRowStatus.OVERDUE -> CrRoseBg.copy(alpha = 0.55f)
                                    else -> if (idx % 2 == 0) Color.White else CrSoftSurface
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(rowBg)
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TableValueCell(
                                        text = row.installmentNumber.toString().padStart(2, '0'),
                                        width = 42.dp,
                                        align = TextAlign.Center,
                                        bold = row.status == ScheduleRowStatus.NEXT || row.status == ScheduleRowStatus.OVERDUE,
                                        color = if (row.status == ScheduleRowStatus.NEXT) CrCobalt else CrInkTitle
                                    )
                                    TableValueCell(row.dueDateLabel, 92.dp, TextAlign.Start, bold = row.status == ScheduleRowStatus.NEXT)
                                    TableValueCell(formatPlainAmount(row.capitalAmount), 84.dp, TextAlign.End)
                                    TableValueCell(formatPlainAmount(row.interestAmount), 80.dp, TextAlign.End, color = CrInkMuted)
                                    if (showInsuranceCol) {
                                        TableValueCell(formatPlainAmount(row.insuranceAmount), 74.dp, TextAlign.End, color = CrInkMuted)
                                    }
                                    TableValueCell(
                                        text = formatPlainAmount(row.quotaAmount),
                                        width = 88.dp,
                                        align = TextAlign.End,
                                        bold = true,
                                        color = CrInkTitle
                                    )
                                    TableValueCell(
                                        text = formatPlainAmount(row.remainingBalanceAfter),
                                        width = 96.dp,
                                        align = TextAlign.End,
                                        color = if (row.remainingBalanceAfter <= BigDecimal.ZERO) CrEmerald else CrInkMuted
                                    )
                                    Box(
                                        modifier = Modifier.width(84.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ScheduleStatusBadge(row.status)
                                    }
                                }
                                HorizontalDivider(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = CrSoftBorder,
                                    thickness = 0.6.dp
                                )
                            }
                        }
                    }

                    // Fila de totales al pie de la tabla
                    if (visibleRows.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CrIceBg)
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TableValueCell("TOT.", 42.dp, TextAlign.Center, bold = true, color = CrCobalt)
                            TableValueCell("${visibleRows.size} cuotas", 92.dp, TextAlign.Start, bold = true, color = CrCobalt)
                            TableValueCell(formatPlainAmount(sumCapital), 84.dp, TextAlign.End, bold = true, color = CrInkTitle)
                            TableValueCell(formatPlainAmount(sumInterest), 80.dp, TextAlign.End, bold = true, color = CrInkTitle)
                            if (showInsuranceCol) {
                                TableValueCell(formatPlainAmount(sumInsurance), 74.dp, TextAlign.End, bold = true, color = CrInkTitle)
                            }
                            TableValueCell(formatPlainAmount(sumQuota), 88.dp, TextAlign.End, bold = true, color = CrCobalt)
                            TableValueCell("—", 96.dp, TextAlign.End, bold = true, color = CrInkMuted)
                            TableValueCell("", 84.dp, TextAlign.Center)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (loan.status != "PAID_OFF" && loan.remainingBalance > BigDecimal.ZERO) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(CrMidnightDeep, CrCobalt, CrAzure)))
                    .clickable(onClick = onPayNextClick),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(Icons.Rounded.Payments, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Pagar cuota #${(loan.paidInstallments + 1).coerceAtMost(loan.totalInstallments)}",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onDismiss),
                shape = RoundedCornerShape(50),
                color = CrIceBg,
                border = BorderStroke(1.dp, CrIceBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Cerrar cronograma",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrCobalt
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleKpiMiniTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CrSoftSurface,
        border = BorderStroke(1.dp, CrSoftBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, fontSize = 10.sp, color = CrInkMuted, maxLines = 1)
            Text(
                text = value,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun ScheduleFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) CrCobalt else CrSoftSurface,
        border = BorderStroke(1.dp, if (selected) CrCobalt else CrCardBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else CrInkMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TableHeaderCell(text: String, width: Dp, align: TextAlign) {
    Text(
        text = text,
        fontFamily = FinanzaDisplayFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        color = Color.White,
        textAlign = align,
        maxLines = 1,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 3.dp)
    )
}

@Composable
private fun TableValueCell(
    text: String,
    width: Dp,
    align: TextAlign,
    bold: Boolean = false,
    color: Color = CrInkTitle
) {
    Text(
        text = text,
        fontFamily = if (bold) FinanzaDisplayFontFamily else null,
        fontSize = 11.5.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        color = color,
        textAlign = align,
        maxLines = 1,
        style = TextStyle(fontFeatureSettings = "tnum"),
        modifier = Modifier
            .width(width)
            .padding(horizontal = 3.dp)
    )
}

@Composable
private fun ScheduleStatusBadge(status: ScheduleRowStatus) {
    val (label, bg, border, fg) = when (status) {
        ScheduleRowStatus.PAID -> Quadruple("Pagada", CrEmeraldBg, CrEmeraldBorder, CrEmerald)
        ScheduleRowStatus.OVERDUE -> Quadruple("Vencida", CrRoseBg, CrRoseBorder, CrRose)
        ScheduleRowStatus.NEXT -> Quadruple("Próxima", CrIceBg, CrIceBorder, CrCobalt)
        ScheduleRowStatus.PENDING -> Quadruple("Pendiente", CrSoftSurface, CrCardBorder, CrInkMuted)
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

private fun formatPlainAmount(value: BigDecimal): String =
    String.format(java.util.Locale.US, "%,.2f", value.setScale(2, RoundingMode.HALF_UP))
