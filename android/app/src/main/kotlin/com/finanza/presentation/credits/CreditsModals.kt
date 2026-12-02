package com.finanza.presentation.credits

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finanza.core.common.CurrencyFormatter
import com.finanza.core.common.DateTimeUtils
import com.finanza.core.common.ValidationUtils
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.domain.model.Account
import com.finanza.domain.model.CardPurchaseSimulation
import com.finanza.domain.model.Category
import com.finanza.domain.model.CreditCardItem
import com.finanza.domain.model.LoanItem
import com.finanza.domain.model.PaymentMethod
import com.finanza.presentation.dashboard.parseSafeColor
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreateLoanSheetContent(
    initialLoan: LoanItem? = null,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (LoanFormSubmission) -> Unit
) {
    val isEditing = initialLoan != null
    val initialPreset = remember(initialLoan) {
        if (initialLoan == null) loanLenderPresets.first()
        else loanLenderPresets.firstOrNull { it.name.equals(initialLoan.lenderName, ignoreCase = true) }
            ?: loanLenderPresets.last()
    }
    val initialProductPreset = remember(initialLoan) {
        val raw = initialLoan?.productType
        when {
            raw.isNullOrBlank() -> loanProductTypePresets.first()
            loanProductTypePresets.any { it.equals(raw, ignoreCase = true) } ->
                loanProductTypePresets.first { it.equals(raw, ignoreCase = true) }
            else -> "Otro"
        }
    }

    var selectedPreset by remember(initialLoan) { mutableStateOf(initialPreset) }
    var lenderName by remember(initialLoan) { mutableStateOf(initialLoan?.lenderName ?: loanLenderPresets.first().name) }
    var selectedProductPreset by remember(initialLoan) { mutableStateOf(initialProductPreset) }
    var productType by remember(initialLoan) { mutableStateOf(initialLoan?.productType ?: loanProductTypePresets.first()) }
    var loanName by remember(initialLoan) { mutableStateOf(initialLoan?.name ?: "Préstamo ${loanLenderPresets.first().name}") }
    var contractNumber by remember(initialLoan) { mutableStateOf(initialLoan?.contractNumber.orEmpty()) }
    var currency by remember(initialLoan) { mutableStateOf(initialLoan?.currency ?: "PEN") }
    var principal by remember(initialLoan) {
        mutableStateOf(initialLoan?.principalAmount?.let { formatEditableMoney(it) }.orEmpty())
    }
    var financedAmount by remember(initialLoan) {
        mutableStateOf(initialLoan?.financedAmount?.let { formatEditableMoney(it) }.orEmpty())
    }
    var insuranceAmount by remember(initialLoan) {
        mutableStateOf(initialLoan?.insuranceAmount?.let { formatEditableMoney(it) }.orEmpty())
    }
    var totalInstallments by remember(initialLoan) {
        mutableStateOf(initialLoan?.totalInstallments?.toString() ?: "12")
    }
    var paidInstallments by remember(initialLoan) {
        mutableStateOf(initialLoan?.paidInstallments?.toString() ?: "0")
    }
    var disbursementDate by remember(initialLoan) {
        mutableStateOf(initialLoan?.disbursementDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() })
    }
    var nextPaymentDate by remember(initialLoan) {
        mutableStateOf(
            initialLoan?.nextPaymentDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: LocalDate.now().plusMonths(1)
        )
    }
    var monthlyInstallment by remember(initialLoan) {
        mutableStateOf(initialLoan?.monthlyInstallment?.let { formatEditableMoney(it) }.orEmpty())
    }
    var remainingBalanceOverride by remember(initialLoan) {
        mutableStateOf(initialLoan?.remainingBalance?.let { formatEditableMoney(it) }.orEmpty())
    }
    var tea by remember(initialLoan) {
        mutableStateOf(initialLoan?.tea?.let { formatEditableMoney(it) }.orEmpty())
    }
    var tem by remember(initialLoan) {
        mutableStateOf(initialLoan?.tem?.let { formatEditableMoney(it) }.orEmpty())
    }
    var temManuallyEdited by remember(initialLoan) { mutableStateOf(initialLoan?.tem != null) }
    var tcea by remember(initialLoan) {
        mutableStateOf(initialLoan?.tcea?.let { formatEditableMoney(it) }.orEmpty())
    }
    var notes by remember(initialLoan) { mutableStateOf(initialLoan?.notes.orEmpty()) }

    var pickingDisbursementDate by remember { mutableStateOf(false) }
    var pickingNextDueDate by remember { mutableStateOf(false) }

    val totalCount = totalInstallments.toIntOrNull() ?: 0
    val paidCount = paidInstallments.toIntOrNull() ?: 0
    val pendingCount = (totalCount - paidCount).coerceAtLeast(0)

    val previewQuota = remember(principal, financedAmount, totalInstallments, tea, monthlyInstallment) {
        if (monthlyInstallment.isNotBlank()) return@remember null
        val base = ValidationUtils.parsePositiveAmount(financedAmount)
            ?: ValidationUtils.parsePositiveAmount(principal)
            ?: return@remember null
        val n = totalInstallments.toIntOrNull()?.takeIf { it in 1..360 } ?: return@remember null
        val t = tea.replace(",", ".").toBigDecimalOrNull() ?: BigDecimal.ZERO
        estimateQuotaLocally(base, n, t)
    }

    if (pickingDisbursementDate) {
        val initialMillis = (disbursementDate ?: LocalDate.now())
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { pickingDisbursementDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            disbursementDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        pickingDisbursementDate = false
                    }
                ) {
                    Text("Aceptar", color = CrCobalt, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingDisbursementDate = false }) {
                    Text("Cancelar", color = CrInkMuted)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (pickingNextDueDate) {
        val initialMillis = nextPaymentDate
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { pickingNextDueDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            nextPaymentDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        pickingNextDueDate = false
                    }
                ) {
                    Text("Aceptar", color = CrCobalt, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingNextDueDate = false }) {
                    Text("Cancelar", color = CrInkMuted)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    SheetBaseColumn(
        eyebrow = if (isEditing) "EDITAR PRÉSTAMO" else "NUEVO PRÉSTAMO",
        title = if (isEditing) "Actualizar detalles" else "Registrar préstamo",
        icon = Icons.Rounded.AccountBalance,
        isSubmitting = isSubmitting,
        onDismiss = onDismiss
    ) {
        // 1. Entidad financiera
        FormSectionHeading("ENTIDAD Y PRODUCTO")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            loanLenderPresets.forEach { preset ->
                val active = selectedPreset.name == preset.name
                val presetColor = parseSafeColor(preset.colorHex, CrCobalt)
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            val prevDefault = "Préstamo ${selectedPreset.name}"
                            selectedPreset = preset
                            lenderName = if (preset.name == "Otro") "" else preset.name
                            if (!isEditing && (loanName.isBlank() || loanName == prevDefault)) {
                                loanName = if (preset.name == "Otro") "" else "Préstamo ${preset.name}"
                            }
                        },
                    shape = RoundedCornerShape(50),
                    color = if (active) presetColor else CrSoftSurface,
                    border = BorderStroke(1.dp, if (active) presetColor else CrCardBorder)
                ) {
                    Text(
                        text = preset.name,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else CrInkTitle,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        if (selectedPreset.name == "Otro") {
            Spacer(modifier = Modifier.height(10.dp))
            CrSheetField(
                value = lenderName,
                onValueChange = { lenderName = it },
                label = "Nombre de entidad o financiera",
                placeholder = "Ej. Financiera Efectiva, Cooperativa..."
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("Tipo de producto", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrInkTitle)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            loanProductTypePresets.forEach { prod ->
                val active = selectedProductPreset == prod
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            selectedProductPreset = prod
                            productType = if (prod == "Otro") "" else prod
                            if (!isEditing && prod != "Otro") {
                                loanName = "$prod ${lenderName.ifBlank { selectedPreset.name }}".trim()
                            }
                        },
                    shape = RoundedCornerShape(50),
                    color = if (active) CrCobalt else CrSoftSurface,
                    border = BorderStroke(1.dp, if (active) CrCobalt else CrCardBorder)
                ) {
                    Text(
                        text = prod,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else CrInkTitle,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (selectedProductPreset == "Otro") {
            Spacer(modifier = Modifier.height(10.dp))
            CrSheetField(
                value = productType,
                onValueChange = { productType = it },
                label = "Especifica el producto",
                placeholder = "Ej. Crédito Consumo, Reprogramado..."
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CrSheetField(
                value = loanName,
                onValueChange = { loanName = it },
                label = "Nombre del préstamo",
                placeholder = "Ej. Crédito Refinanciado",
                modifier = Modifier.weight(1.25f)
            )
            CrSheetField(
                value = contractNumber,
                onValueChange = { contractNumber = it.take(40) },
                label = "N.º operación",
                placeholder = "236053625053",
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
        }

        // 2. Montos y desgravamen
        Spacer(modifier = Modifier.height(16.dp))
        FormSectionHeading("MONTOS Y SEGURO")
        CurrencyToggleRow(currency = currency, onSelect = { currency = it })

        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CrSheetField(
                value = principal,
                onValueChange = { principal = filterDecimal(it) },
                label = "Monto desembolsado ($currency)",
                placeholder = "4251.25",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f)
            )
            CrSheetField(
                value = financedAmount,
                onValueChange = { financedAmount = filterDecimal(it) },
                label = "Monto financiado (opc.)",
                placeholder = "5041.03",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        CrSheetField(
            value = insuranceAmount,
            onValueChange = { insuranceAmount = filterDecimal(it) },
            label = "Seguro desgravamen ($currency · opcional)",
            placeholder = "Ej. 196.97",
            keyboardType = KeyboardType.Decimal
        )

        // 3. Fechas y cuotas
        Spacer(modifier = Modifier.height(16.dp))
        FormSectionHeading("FECHAS Y SITUACIÓN ACTUAL")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DatePickerFieldChip(
                label = "Fecha desembolso",
                value = disbursementDate?.let { formatSlashDate(it) } ?: "Seleccionar",
                hasValue = disbursementDate != null,
                onClick = { pickingDisbursementDate = true },
                modifier = Modifier.weight(1f)
            )
            DatePickerFieldChip(
                label = "Próximo vencimiento",
                value = formatSlashDate(nextPaymentDate),
                hasValue = true,
                onClick = { pickingNextDueDate = true },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CrSheetField(
                value = totalInstallments,
                onValueChange = { totalInstallments = it.filter(Char::isDigit).take(3) },
                label = "N.º de cuotas",
                placeholder = "30",
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
            CrSheetField(
                value = paidInstallments,
                onValueChange = { paidInstallments = it.filter(Char::isDigit).take(3) },
                label = "Cuotas pagadas",
                placeholder = "1",
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
        }

        if (totalCount > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Cuotas pendientes: $pendingCount · Día de pago mensual: ${nextPaymentDate.dayOfMonth}",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = CrCobalt,
                modifier = Modifier.padding(start = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CrSheetField(
                value = monthlyInstallment,
                onValueChange = { monthlyInstallment = filterDecimal(it) },
                label = "Valor cuota ($currency)",
                placeholder = "300.04",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f)
            )
            CrSheetField(
                value = remainingBalanceOverride,
                onValueChange = { remainingBalanceOverride = filterDecimal(it) },
                label = "Saldo pendiente (opc.)",
                placeholder = "8700.84",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f)
            )
        }

        // 4. Tasas: TEA, TEM, TCEA
        Spacer(modifier = Modifier.height(16.dp))
        FormSectionHeading("TASAS DE INTERÉS (OPCIONAL)")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CrSheetField(
                value = tea,
                onValueChange = { raw ->
                    val cleaned = filterDecimal(raw)
                    tea = cleaned
                    if (!temManuallyEdited) {
                        val teaVal = cleaned.toBigDecimalOrNull()
                        tem = if (teaVal != null && teaVal > BigDecimal.ZERO) {
                            deriveTemLocally(teaVal).toPlainString()
                        } else {
                            ""
                        }
                    }
                },
                label = "TEA (%)",
                placeholder = "59.73",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f)
            )
            CrSheetField(
                value = tem,
                onValueChange = { raw ->
                    temManuallyEdited = raw.isNotBlank()
                    tem = filterDecimal(raw)
                },
                label = "TEM (%)",
                placeholder = "3.98",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f)
            )
            CrSheetField(
                value = tcea,
                onValueChange = { tcea = filterDecimal(it) },
                label = "TCEA (%)",
                placeholder = "64.71",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f)
            )
        }

        if (previewQuota != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CrIceBg,
                border = BorderStroke(1.dp, CrIceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Si dejas 'Valor cuota' vacío, se calculará: ${CurrencyFormatter.format(previewQuota, currency)} / mes",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = CrCobalt,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        CrSheetField(
            value = notes,
            onValueChange = { notes = it },
            label = "Notas adicionales (opcional)",
            placeholder = "Ej. Cuenta asociada, condiciones de refinanciamiento"
        )

        Spacer(modifier = Modifier.height(20.dp))
        CrPrimaryPillButton(
            text = if (isEditing) "Guardar cambios" else "Guardar préstamo",
            loading = isSubmitting,
            enabled = !isSubmitting,
            onClick = {
                onSave(
                    LoanFormSubmission(
                        editingLoanId = initialLoan?.id,
                        lenderName = lenderName,
                        name = loanName,
                        productType = productType.ifBlank { null },
                        contractNumber = contractNumber.ifBlank { null },
                        disbursementDate = disbursementDate?.toString(),
                        currency = currency,
                        rawPrincipal = principal,
                        rawFinancedAmount = financedAmount.ifBlank { null },
                        rawInsuranceAmount = insuranceAmount.ifBlank { null },
                        rawTotalInstallments = totalInstallments,
                        rawPaidInstallments = paidInstallments,
                        rawMonthlyInstallment = monthlyInstallment.ifBlank { null },
                        rawRemainingBalanceOverride = remainingBalanceOverride.ifBlank { null },
                        rawTea = tea.ifBlank { null },
                        rawTem = tem.ifBlank { null },
                        rawTcea = tcea.ifBlank { null },
                        rawPaymentDay = nextPaymentDate.dayOfMonth.toString(),
                        nextPaymentDate = nextPaymentDate.toString(),
                        colorHex = selectedPreset.colorHex,
                        notes = notes.ifBlank { null }
                    )
                )
            }
        )
    }
}

@Composable
internal fun PayLoanSheetContent(
    loan: LoanItem,
    accounts: List<Account>,
    paymentMethods: List<PaymentMethod>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (accountId: Long?, amount: String?, paymentType: String, paymentMethodId: Short?, notes: String?) -> Unit
) {
    var paymentType by remember { mutableStateOf("INSTALLMENT") }
    var amount by remember {
        mutableStateOf(loan.monthlyInstallment.min(loan.remainingBalance).setScale(2, RoundingMode.HALF_UP).toPlainString())
    }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var selectedMethodId by remember { mutableStateOf(paymentMethods.firstOrNull()?.id) }
    var notes by remember { mutableStateOf("") }

    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }
    val parsedAmount = ValidationUtils.parsePositiveAmount(amount)
    val insufficient = selectedAccount != null &&
        parsedAmount != null &&
        selectedAccount.currency == loan.currency &&
        !selectedAccount.allowNegative &&
        parsedAmount > selectedAccount.currentBalance

    SheetBaseColumn(
        eyebrow = "PAGAR PRÉSTAMO · ${loan.lenderName.uppercase()}",
        title = loan.name,
        icon = Icons.Rounded.Payments,
        isSubmitting = isSubmitting,
        onDismiss = onDismiss
    ) {
        Text("Tipo de pago", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrInkTitle)
        Spacer(modifier = Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            ModeChip(
                label = "Cuota #${(loan.paidInstallments + 1).coerceAtMost(loan.totalInstallments)}",
                selected = paymentType == "INSTALLMENT",
                onClick = {
                    paymentType = "INSTALLMENT"
                    amount = loan.monthlyInstallment.min(loan.remainingBalance).setScale(2, RoundingMode.HALF_UP).toPlainString()
                },
                modifier = Modifier.weight(1f)
            )
            ModeChip(
                label = "Adelanto",
                selected = paymentType == "EXTRA_AMORTIZATION",
                onClick = { paymentType = "EXTRA_AMORTIZATION" },
                modifier = Modifier.weight(1f)
            )
            ModeChip(
                label = "Liquidar",
                selected = paymentType == "FULL_PAYOFF",
                onClick = {
                    paymentType = "FULL_PAYOFF"
                    amount = loan.remainingBalance.setScale(2, RoundingMode.HALF_UP).toPlainString()
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        CrSheetField(
            value = amount,
            onValueChange = { amount = filterDecimal(it) },
            label = "Monto a pagar (${loan.currency})",
            placeholder = "0.00",
            keyboardType = KeyboardType.Decimal
        )

        Spacer(modifier = Modifier.height(12.dp))
        AccountChipsPicker(
            accounts = accounts,
            selectedAccountId = selectedAccountId,
            onSelect = { selectedAccountId = it }
        )

        AnimatedVisibility(visible = insufficient) {
            WarningPill("Saldo insuficiente en ${selectedAccount?.name.orEmpty()}")
        }

        if (paymentMethods.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            PaymentMethodChipsRow(
                methods = paymentMethods,
                selectedId = selectedMethodId,
                onSelect = { selectedMethodId = it }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        CrSheetField(
            value = notes,
            onValueChange = { notes = it },
            label = "Nota u operación (opcional)",
            placeholder = "Ej. N.º operación"
        )

        Spacer(modifier = Modifier.height(20.dp))
        CrPrimaryPillButton(
            text = if (parsedAmount != null) {
                "Pagar ${CurrencyFormatter.format(parsedAmount, loan.currency)}"
            } else {
                "Confirmar pago"
            },
            loading = isSubmitting,
            enabled = !isSubmitting && !insufficient && selectedAccountId != null && parsedAmount != null,
            onClick = { onConfirm(selectedAccountId, amount, paymentType, selectedMethodId, notes) }
        )
    }
}

@Composable
internal fun LoanDetailSheetContent(
    loan: LoanItem,
    onDismiss: () -> Unit,
    onEditClick: () -> Unit,
    onScheduleClick: () -> Unit,
    onPayClick: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

    SheetBaseColumn(
        eyebrow = loan.lenderName.uppercase(),
        title = loan.name,
        icon = Icons.Rounded.AccountBalance,
        isSubmitting = false,
        onDismiss = onDismiss
    ) {
        // Acción rápida Editar detalles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onEditClick),
                shape = RoundedCornerShape(50),
                color = CrIceBg,
                border = BorderStroke(1.dp, CrIceBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Edit, null, tint = CrCobalt, modifier = Modifier.size(14.dp))
                    Text("Editar detalles", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrCobalt)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 1. Resumen del crédito (estilo ficha bancaria completa)
        FormSectionHeading("RESUMEN DEL CRÉDITO")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = CrSoftSurface,
            border = BorderStroke(1.dp, CrCardBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow("Entidad", loan.lenderName)
                if (!loan.productType.isNullOrBlank()) {
                    HorizontalDivider(color = CrSoftBorder)
                    DetailRow("Producto", loan.productType)
                }
                if (!loan.contractNumber.isNullOrBlank()) {
                    HorizontalDivider(color = CrSoftBorder)
                    DetailRow("Número", loan.contractNumber)
                }
                if (!loan.disbursementDate.isNullOrBlank()) {
                    HorizontalDivider(color = CrSoftBorder)
                    DetailRow("Fecha de desembolso", formatIsoToSlash(loan.disbursementDate))
                }
                HorizontalDivider(color = CrSoftBorder)
                DetailRow("Número de cuotas", "${loan.totalInstallments}")
                if (loan.insuranceAmount != null) {
                    HorizontalDivider(color = CrSoftBorder)
                    DetailRow("Seguro desgravamen", CurrencyFormatter.format(loan.insuranceAmount, loan.currency))
                }
                if (loan.tcea != null) {
                    HorizontalDivider(color = CrSoftBorder)
                    DetailRow("TCEA", "${loan.tcea.setScale(2, RoundingMode.HALF_UP)}%")
                }
                if (loan.tea != null) {
                    HorizontalDivider(color = CrSoftBorder)
                    DetailRow("TEA", "${loan.tea.setScale(2, RoundingMode.HALF_UP)}%")
                }
                if (loan.tem != null) {
                    HorizontalDivider(color = CrSoftBorder)
                    DetailRow("TEM", "${loan.tem.setScale(2, RoundingMode.HALF_UP)}%")
                }
                HorizontalDivider(color = CrSoftBorder)
                DetailRow("Monto desembolsado", CurrencyFormatter.format(loan.principalAmount, loan.currency))
                if (loan.financedAmount != null) {
                    HorizontalDivider(color = CrSoftBorder)
                    DetailRow("Monto financiado", CurrencyFormatter.format(loan.financedAmount, loan.currency))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Situación actual
        FormSectionHeading("SITUACIÓN ACTUAL")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = CrSoftSurface,
            border = BorderStroke(1.dp, CrCardBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow("Cuotas pendientes", "${loan.remainingInstallments} (${loan.paidInstallments} pagadas)")
                HorizontalDivider(color = CrSoftBorder)
                DetailRow("Saldo pendiente", CurrencyFormatter.format(loan.remainingBalance, loan.currency))
                HorizontalDivider(color = CrSoftBorder)
                DetailRow("Valor cuota", CurrencyFormatter.format(loan.monthlyInstallment, loan.currency))
                HorizontalDivider(color = CrSoftBorder)
                DetailRow("Próximo vencimiento", formatIsoToSlash(loan.nextPaymentDate))
                HorizontalDivider(color = CrSoftBorder)
                DetailRow("Total pagado", CurrencyFormatter.format(loan.totalPaid, loan.currency))
            }
        }

        // 3. Botón para abrir la tabla completa de cronograma bancario
        Spacer(modifier = Modifier.height(14.dp))
        FormSectionHeading("PRÓXIMAS CUOTAS (CRONOGRAMA)")
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onScheduleClick),
            shape = RoundedCornerShape(20.dp),
            color = CrIceBg,
            border = BorderStroke(1.dp, CrIceBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(CrMidnightDeep, CrCobalt, CrAzure))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ver cronograma de pagos",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CrInkTitle
                    )
                    Text(
                        text = if (loan.status == "PAID_OFF" || loan.remainingInstallments <= 0) {
                            "Tabla completa de ${loan.totalInstallments} cuotas pagadas"
                        } else {
                            "${loan.totalInstallments} cuotas · ${loan.remainingInstallments} pendientes · Próx. ${formatIsoToSlash(loan.nextPaymentDate)}"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = CrInkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CrCobalt
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Tabla",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (loan.payments.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text("HISTORIAL DE PAGOS (${loan.payments.size})", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = CrInkMuted)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                loan.payments.take(10).forEach { pay ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = CrSoftSurface,
                        border = BorderStroke(1.dp, CrSoftBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pay.installmentNumber?.let { "Cuota #$it" } ?: "Amortización / Liquidación",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CrInkTitle
                                )
                                Text(
                                    text = "${pay.accountName} · ${DateTimeUtils.formatInstant(pay.paidAt)}",
                                    fontSize = 11.sp,
                                    color = CrInkMuted
                                )
                            }
                            Text(
                                text = CurrencyFormatter.format(pay.amount, pay.currency),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CrEmerald,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        if (loan.status != "PAID_OFF" && loan.remainingBalance > BigDecimal.ZERO) {
            CrPrimaryPillButton("Pagar cuota ahora", loading = false, enabled = true, onClick = onPayClick)
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (!confirmDelete) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { confirmDelete = true },
                shape = RoundedCornerShape(50),
                color = CrRoseBg,
                border = BorderStroke(1.dp, CrRoseBorder)
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = CrRose, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Eliminar préstamo", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CrRose)
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ModeChip("Cancelar", selected = false, onClick = { confirmDelete = false }, modifier = Modifier.weight(1f))
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onDelete),
                    shape = RoundedCornerShape(50),
                    color = CrRose
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Sí, eliminar", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
internal fun CreateCreditCardSheetContent(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onCreate: (
        issuer: String,
        name: String,
        last4: String?,
        currency: String,
        limit: String,
        initialUsed: String,
        closingDay: String,
        dueDay: String,
        tea: String?,
        colorHex: String
    ) -> Unit
) {
    var selectedPreset by remember { mutableStateOf(cardIssuerPresets.first()) }
    var issuerName by remember { mutableStateOf(cardIssuerPresets.first().name) }
    var cardName by remember { mutableStateOf(cardIssuerPresets.first().name) }
    var last4 by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("PEN") }
    var creditLimit by remember { mutableStateOf("") }
    var initialUsed by remember { mutableStateOf("0") }
    var closingDay by remember { mutableStateOf("15") }
    var dueDay by remember { mutableStateOf("5") }
    var tea by remember { mutableStateOf("") }

    SheetBaseColumn(
        eyebrow = "NUEVA TARJETA DE CRÉDITO",
        title = "Agregar tarjeta",
        icon = Icons.Rounded.CreditCard,
        isSubmitting = isSubmitting,
        onDismiss = onDismiss
    ) {
        Text("Banco o emisor", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrInkTitle)
        Spacer(modifier = Modifier.height(7.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            cardIssuerPresets.forEach { preset ->
                val active = selectedPreset.name == preset.name
                val presetColor = parseSafeColor(preset.colorHex, CrEmerald)
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            val prev = selectedPreset.name
                            selectedPreset = preset
                            issuerName = if (preset.name == "Otra") "" else preset.name
                            if (cardName.isBlank() || cardName == prev) {
                                cardName = if (preset.name == "Otra") "" else preset.name
                            }
                        },
                    shape = RoundedCornerShape(50),
                    color = if (active) presetColor else CrSoftSurface,
                    border = BorderStroke(1.dp, if (active) presetColor else CrCardBorder)
                ) {
                    Text(
                        text = preset.name,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else CrInkTitle,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        if (selectedPreset.name == "Otra") {
            Spacer(modifier = Modifier.height(10.dp))
            CrSheetField(value = issuerName, onValueChange = { issuerName = it }, label = "Nombre del emisor", placeholder = "Ej. Diners, BanBif")
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CrSheetField(
                value = cardName,
                onValueChange = { cardName = it },
                label = "Alias de la tarjeta",
                placeholder = "Ej. CMR Falabella Visa",
                modifier = Modifier.weight(1.3f)
            )
            CrSheetField(
                value = last4,
                onValueChange = { last4 = it.filter(Char::isDigit).take(4) },
                label = "4 dígitos",
                placeholder = "4821",
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(0.7f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        CurrencyToggleRow(currency = currency, onSelect = { currency = it })

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CrSheetField(
                value = creditLimit,
                onValueChange = { creditLimit = filterDecimal(it) },
                label = "Línea de crédito ($currency)",
                placeholder = "5000",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f)
            )
            CrSheetField(
                value = initialUsed,
                onValueChange = { initialUsed = filterDecimal(it) },
                label = "Deuda actual",
                placeholder = "0",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CrSheetField(
                value = closingDay,
                onValueChange = { closingDay = it.filter(Char::isDigit).take(2) },
                label = "Día de cierre",
                placeholder = "15",
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
            CrSheetField(
                value = dueDay,
                onValueChange = { dueDay = it.filter(Char::isDigit).take(2) },
                label = "Día límite pago",
                placeholder = "5",
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        CrSheetField(
            value = tea,
            onValueChange = { tea = filterDecimal(it) },
            label = "TEA referencial % (opcional, para el simulador)",
            placeholder = "Ej. 45",
            keyboardType = KeyboardType.Decimal
        )

        Spacer(modifier = Modifier.height(20.dp))
        CrPrimaryPillButton(
            text = "Guardar tarjeta",
            loading = isSubmitting,
            enabled = !isSubmitting,
            onClick = {
                onCreate(issuerName, cardName, last4.ifBlank { null }, currency, creditLimit, initialUsed, closingDay, dueDay, tea.ifBlank { null }, selectedPreset.colorHex)
            }
        )
    }
}

@Composable
internal fun SimulateCardPurchaseSheetContent(
    card: CreditCardItem,
    categories: List<Category>,
    isSimulating: Boolean,
    simulation: CardPurchaseSimulation?,
    errorMessage: String?,
    onSimulate: (rawAmount: String, installments: Int, rawTea: String?, categoryId: Long?) -> Unit,
    onProceedToRegister: (CardPurchasePrefill) -> Unit,
    onDismiss: () -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var installments by remember { mutableIntStateOf(6) }
    var noInterest by remember { mutableStateOf(true) }
    var tea by remember { mutableStateOf(card.tea?.setScale(2, RoundingMode.HALF_UP)?.toPlainString().orEmpty()) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }

    SheetBaseColumn(
        eyebrow = "SIMULADOR SIN AFECTAR PRESUPUESTO",
        title = "Simular en ${card.name}",
        icon = Icons.Rounded.AutoAwesome,
        isSubmitting = isSimulating,
        onDismiss = onDismiss
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = CrIceBg,
            border = BorderStroke(1.dp, CrIceBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Info, null, tint = CrCobalt, modifier = Modifier.size(17.dp))
                Text(
                    text = "Esta simulación no guarda nada ni afecta tus presupuestos. Evalúa primero si te conviene comprar.",
                    fontSize = 11.5.sp,
                    color = CrInkTitle,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        CrSheetField(
            value = amount,
            onValueChange = { amount = filterDecimal(it) },
            label = "Monto de la posible compra (${card.currency})",
            placeholder = "Ej. 1200.00",
            keyboardType = KeyboardType.Decimal
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Cuotas", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrInkTitle)
        Spacer(modifier = Modifier.height(7.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(1, 3, 6, 12, 18, 24).forEach { n ->
                val active = installments == n
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { installments = n },
                    shape = RoundedCornerShape(50),
                    color = if (active) CrCobalt else CrSoftSurface,
                    border = BorderStroke(1.dp, if (active) CrCobalt else CrCardBorder)
                ) {
                    Text(
                        text = if (n == 1) "1 cuota" else "$n cuotas",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else CrInkTitle,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        if (installments > 1) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ModeChip("Sin intereses (0%)", selected = noInterest, onClick = { noInterest = true }, modifier = Modifier.weight(1f))
                ModeChip("Con TEA (%)", selected = !noInterest, onClick = { noInterest = false }, modifier = Modifier.weight(1f))
            }
            if (!noInterest) {
                Spacer(modifier = Modifier.height(10.dp))
                CrSheetField(
                    value = tea,
                    onValueChange = { tea = filterDecimal(it) },
                    label = "TEA de la tarjeta (%)",
                    placeholder = "Ej. 45",
                    keyboardType = KeyboardType.Decimal
                )
            }
        }

        if (categories.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text("Categoría para evaluar presupuesto (opcional)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrInkTitle)
            Spacer(modifier = Modifier.height(7.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val active = selectedCategoryId == cat.id
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedCategoryId = if (active) null else cat.id },
                        shape = RoundedCornerShape(50),
                        color = if (active) CrCobalt else CrSoftSurface,
                        border = BorderStroke(1.dp, if (active) CrCobalt else CrCardBorder)
                    ) {
                        Text(
                            text = cat.name,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) Color.White else CrInkTitle,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
            WarningPill(errorMessage.orEmpty())
        }

        Spacer(modifier = Modifier.height(16.dp))
        CrPrimaryPillButton(
            text = "Simular impacto",
            loading = isSimulating,
            enabled = !isSimulating && amount.isNotBlank(),
            onClick = {
                onSimulate(
                    amount,
                    installments,
                    if (installments == 1 || noInterest) "0" else tea.ifBlank { "0" },
                    selectedCategoryId
                )
            }
        )

        // Resultado visual de la simulación
        if (simulation != null) {
            Spacer(modifier = Modifier.height(18.dp))
            SimulationResultSection(
                sim = simulation,
                onRegister = {
                    onProceedToRegister(
                        CardPurchasePrefill(
                            card = card,
                            amount = amount,
                            installments = installments,
                            tea = if (installments == 1 || noInterest) "" else tea,
                            categoryId = selectedCategoryId
                        )
                    )
                },
                onCloseOnly = onDismiss
            )
        }
    }
}

@Composable
private fun SimulationResultSection(
    sim: CardPurchaseSimulation,
    onRegister: () -> Unit,
    onCloseOnly: () -> Unit
) {
    val (vBg, vBorder, vFg, vIcon) = when (sim.verdict) {
        "RECOMMENDED" -> Quadruple(CrEmeraldBg, CrEmeraldBorder, CrEmerald, Icons.Rounded.CheckCircle)
        "CAUTION" -> Quadruple(CrAmberBg, CrAmberBorder, CrAmber, Icons.Rounded.WarningAmber)
        else -> Quadruple(CrRoseBg, CrRoseBorder, CrRose, Icons.Rounded.ErrorOutline)
    }

    // Veredicto
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = vBg,
        border = BorderStroke(1.2.dp, vBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(vIcon, null, tint = vFg, modifier = Modifier.size(20.dp))
                Text(
                    text = sim.headline,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = vFg
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = sim.recommendation,
                fontSize = 12.5.sp,
                color = CrInkTitle,
                fontWeight = FontWeight.Medium
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // 3 KPIs: Cuota mensual · Interés · Total
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CrSoftSurface,
        border = BorderStroke(1.dp, CrCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailRow("Cuota mensual (${sim.installments}x)", CurrencyFormatter.format(sim.monthlyInstallment, sim.currency))
            HorizontalDivider(color = CrSoftBorder)
            DetailRow("Interés total", CurrencyFormatter.format(sim.totalInterest, sim.currency))
            HorizontalDivider(color = CrSoftBorder)
            DetailRow("Total real a pagar", CurrencyFormatter.format(sim.totalToPay, sim.currency))
            HorizontalDivider(color = CrSoftBorder)
            DetailRow(
                "Uso de tarjeta",
                "${sim.currentUtilizationPercentage.setScale(0, RoundingMode.HALF_UP)}% → ${sim.projectedUtilizationPercentage.setScale(0, RoundingMode.HALF_UP)}%"
            )
            HorizontalDivider(color = CrSoftBorder)
            DetailRow(
                "Compromiso mensual total",
                "${CurrencyFormatter.format(sim.currentMonthlyCommitment, sim.baseCurrency)} → ${CurrencyFormatter.format(sim.projectedMonthlyCommitment, sim.baseCurrency)}"
            )
        }
    }

    // Impacto en presupuestos activos
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = "IMPACTO EN TUS PRESUPUESTOS ACTIVOS",
        fontFamily = FinanzaDisplayFontFamily,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.9.sp,
        color = CrCobalt
    )
    Spacer(modifier = Modifier.height(7.dp))

    if (sim.budgetImpacts.isEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = CrSoftSurface,
            border = BorderStroke(1.dp, CrSoftBorder)
        ) {
            Text(
                text = "No tienes presupuestos activos que se vean afectados este mes.",
                fontSize = 12.sp,
                color = CrInkMuted,
                modifier = Modifier.padding(12.dp)
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            sim.budgetImpacts.forEach { imp ->
                val color = when {
                    imp.wouldExceed -> CrRose
                    imp.projectedAlertLevel == "WARNING_80" || imp.projectedAlertLevel == "LIMIT_100" -> CrAmber
                    else -> CrEmerald
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = if (imp.wouldExceed) CrRoseBg.copy(alpha = 0.55f) else CrSoftSurface,
                    border = BorderStroke(1.dp, if (imp.wouldExceed) CrRoseBorder else CrSoftBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = imp.budgetName,
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = CrInkTitle
                            )
                            Text(
                                text = "${imp.currentPercentage.setScale(0, RoundingMode.HALF_UP)}% → ${imp.projectedPercentage.setScale(0, RoundingMode.HALF_UP)}%",
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = color
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        val statusText = if (imp.wouldExceed) {
                            "Excedería el límite por ${CurrencyFormatter.format(imp.projectedSpent.subtract(imp.budgetedAmount), imp.currency)}"
                        } else {
                            "Te quedaría ${CurrencyFormatter.format(imp.projectedRemaining, imp.currency)} disponibles"
                        }
                        Text(text = statusText, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = color)
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    if (!sim.exceedsCreditLimit) {
        CrPrimaryPillButton(
            text = "Confirmar y registrar compra",
            loading = false,
            enabled = true,
            onClick = onRegister
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onCloseOnly),
        shape = RoundedCornerShape(50),
        color = CrSoftSurface,
        border = BorderStroke(1.dp, CrCardBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "Solo cerrar simulación",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = CrInkMuted
            )
        }
    }
}

@Composable
internal fun RegisterCardPurchaseSheetContent(
    prefill: CardPurchasePrefill,
    categories: List<Category>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        categoryId: Long?,
        merchant: String,
        description: String,
        amount: String,
        installments: Int,
        tea: String?,
        notes: String?
    ) -> Unit
) {
    val card = prefill.card
    var merchant by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf(prefill.amount) }
    var installments by remember { mutableIntStateOf(prefill.installments) }
    var noInterest by remember { mutableStateOf(prefill.tea.isBlank()) }
    var tea by remember { mutableStateOf(prefill.tea) }
    var selectedCategoryId by remember { mutableStateOf(prefill.categoryId ?: categories.firstOrNull()?.id) }
    var notes by remember { mutableStateOf("") }

    SheetBaseColumn(
        eyebrow = "COMPRA CON ${card.name.uppercase()}",
        title = "Registrar compra",
        icon = Icons.Rounded.ShoppingBag,
        isSubmitting = isSubmitting,
        onDismiss = onDismiss
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = CrIceBg,
            border = BorderStroke(1.dp, CrIceBorder)
        ) {
            Text(
                text = "Usará tu línea disponible (${CurrencyFormatter.format(card.availableCredit, card.currency)}). Afectará tu gasto y presupuesto al pagar la tarjeta.",
                fontSize = 11.5.sp,
                color = CrInkTitle,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        CrSheetField(value = merchant, onValueChange = { merchant = it }, label = "Comercio / tienda", placeholder = "Ej. Saga Falabella, Plaza Vea")
        Spacer(modifier = Modifier.height(10.dp))
        CrSheetField(value = description, onValueChange = { description = it }, label = "¿Qué compraste?", placeholder = "Ej. Zapatillas, Laptop, Supermercado")
        Spacer(modifier = Modifier.height(10.dp))
        CrSheetField(
            value = amount,
            onValueChange = { amount = filterDecimal(it) },
            label = "Monto total (${card.currency})",
            placeholder = "0.00",
            keyboardType = KeyboardType.Decimal
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Modalidad de cuotas", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrInkTitle)
        Spacer(modifier = Modifier.height(7.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(1, 3, 6, 12, 18, 24).forEach { n ->
                val active = installments == n
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { installments = n },
                    shape = RoundedCornerShape(50),
                    color = if (active) CrCobalt else CrSoftSurface,
                    border = BorderStroke(1.dp, if (active) CrCobalt else CrCardBorder)
                ) {
                    Text(
                        text = if (n == 1) "1 cuota" else "$n cuotas",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else CrInkTitle,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        if (installments > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ModeChip("Sin intereses", selected = noInterest, onClick = { noInterest = true }, modifier = Modifier.weight(1f))
                ModeChip("Con TEA %", selected = !noInterest, onClick = { noInterest = false }, modifier = Modifier.weight(1f))
            }
            if (!noInterest) {
                Spacer(modifier = Modifier.height(10.dp))
                CrSheetField(
                    value = tea,
                    onValueChange = { tea = filterDecimal(it) },
                    label = "TEA (%)",
                    placeholder = "Ej. 45",
                    keyboardType = KeyboardType.Decimal
                )
            }
        }

        if (categories.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text("Categoría", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrInkTitle)
            Spacer(modifier = Modifier.height(7.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val active = selectedCategoryId == cat.id
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedCategoryId = cat.id },
                        shape = RoundedCornerShape(50),
                        color = if (active) CrCobalt else CrSoftSurface,
                        border = BorderStroke(1.dp, if (active) CrCobalt else CrCardBorder)
                    ) {
                        Text(
                            text = cat.name,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) Color.White else CrInkTitle,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        CrSheetField(value = notes, onValueChange = { notes = it }, label = "Notas (opcional)", placeholder = "Ej. Sin intereses campaña")

        Spacer(modifier = Modifier.height(18.dp))
        CrPrimaryPillButton(
            text = "Guardar compra en tarjeta",
            loading = isSubmitting,
            enabled = !isSubmitting,
            onClick = {
                onSubmit(selectedCategoryId, merchant, description, amount, installments, if (installments == 1 || noInterest) null else tea, notes)
            }
        )
    }
}

@Composable
internal fun PayCreditCardSheetContent(
    card: CreditCardItem,
    accounts: List<Account>,
    paymentMethods: List<PaymentMethod>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (accountId: Long?, amount: String, paymentMethodId: Short?, notes: String?) -> Unit
) {
    val defaultDue = if (card.estimatedMonthlyDue > BigDecimal.ZERO) card.estimatedMonthlyDue else card.usedAmount
    var amount by remember { mutableStateOf(defaultDue.setScale(2, RoundingMode.HALF_UP).toPlainString()) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var selectedMethodId by remember { mutableStateOf(paymentMethods.firstOrNull()?.id) }
    var notes by remember { mutableStateOf("") }

    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }
    val parsedAmount = ValidationUtils.parsePositiveAmount(amount)
    val exceedsDebt = parsedAmount != null && parsedAmount > card.usedAmount
    val insufficient = selectedAccount != null &&
        parsedAmount != null &&
        selectedAccount.currency == card.currency &&
        !selectedAccount.allowNegative &&
        parsedAmount > selectedAccount.currentBalance

    SheetBaseColumn(
        eyebrow = "PAGAR TARJETA · ${card.issuerName.uppercase()}",
        title = card.name,
        icon = Icons.Rounded.CreditCard,
        isSubmitting = isSubmitting,
        onDismiss = onDismiss
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = CrEmeraldBg,
            border = BorderStroke(1.dp, CrEmeraldBorder)
        ) {
            Text(
                text = "Al pagar se descontará de tu cuenta, liberará tu línea de crédito y actualizará tu presupuesto del mes.",
                fontSize = 11.5.sp,
                color = CrEmerald,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ModeChip(
                label = "Cuota mes",
                selected = parsedAmount != null && parsedAmount.compareTo(defaultDue) == 0,
                onClick = { amount = defaultDue.setScale(2, RoundingMode.HALF_UP).toPlainString() },
                modifier = Modifier.weight(1f)
            )
            ModeChip(
                label = "Deuda total",
                selected = parsedAmount != null && parsedAmount.compareTo(card.usedAmount) == 0,
                onClick = { amount = card.usedAmount.setScale(2, RoundingMode.HALF_UP).toPlainString() },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        CrSheetField(
            value = amount,
            onValueChange = { amount = filterDecimal(it) },
            label = "Monto a pagar (${card.currency})",
            placeholder = "0.00",
            keyboardType = KeyboardType.Decimal
        )

        Spacer(modifier = Modifier.height(12.dp))
        AccountChipsPicker(
            accounts = accounts,
            selectedAccountId = selectedAccountId,
            onSelect = { selectedAccountId = it }
        )

        AnimatedVisibility(visible = exceedsDebt) {
            WarningPill("El monto supera tu deuda actual (${CurrencyFormatter.format(card.usedAmount, card.currency)})")
        }
        AnimatedVisibility(visible = insufficient) {
            WarningPill("Saldo insuficiente en ${selectedAccount?.name.orEmpty()}")
        }

        if (paymentMethods.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            PaymentMethodChipsRow(paymentMethods, selectedMethodId) { selectedMethodId = it }
        }

        Spacer(modifier = Modifier.height(12.dp))
        CrSheetField(value = notes, onValueChange = { notes = it }, label = "Nota u operación (opcional)", placeholder = "Ej. Pago total ciclo")

        Spacer(modifier = Modifier.height(20.dp))
        CrPrimaryPillButton(
            text = if (parsedAmount != null) {
                "Pagar ${CurrencyFormatter.format(parsedAmount, card.currency)}"
            } else {
                "Confirmar pago"
            },
            loading = isSubmitting,
            enabled = !isSubmitting && !insufficient && !exceedsDebt && selectedAccountId != null && parsedAmount != null,
            onClick = { onConfirm(selectedAccountId, amount, selectedMethodId, notes) }
        )
    }
}

@Composable
internal fun CardHistorySheetContent(
    card: CreditCardItem,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

    SheetBaseColumn(
        eyebrow = card.issuerName.uppercase(),
        title = "Historial · ${card.name}",
        icon = Icons.Rounded.CreditCard,
        isSubmitting = false,
        onDismiss = onDismiss
    ) {
        if (card.purchases.isNotEmpty()) {
            Text("COMPRAS REGISTRADAS (${card.purchases.size})", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = CrInkMuted)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                card.purchases.take(15).forEach { p ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = CrSoftSurface,
                        border = BorderStroke(1.dp, CrSoftBorder)
                    ) {
                        Row(modifier = Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.merchant} · ${p.description}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = CrInkTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${p.purchaseDate} · ${if (p.status == "PAID_OFF") "Pagada" else "Cuota ${p.paidInstallments}/${p.totalInstallments}"}",
                                    fontSize = 11.sp,
                                    color = if (p.status == "PAID_OFF") CrEmerald else CrInkMuted
                                )
                            }
                            Text(
                                text = CurrencyFormatter.format(p.totalAmount, card.currency),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CrInkTitle,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        if (card.payments.isNotEmpty()) {
            Text("PAGOS REALIZADOS (${card.payments.size})", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = CrInkMuted)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                card.payments.take(10).forEach { pay ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = CrEmeraldBg.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, CrEmeraldBorder)
                    ) {
                        Row(modifier = Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Abono desde ${pay.accountName}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = CrInkTitle)
                                Text(DateTimeUtils.formatInstant(pay.paidAt), fontSize = 11.sp, color = CrInkMuted)
                            }
                            Text(
                                text = CurrencyFormatter.format(pay.amount, pay.currency),
                                fontFamily = FinanzaDisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CrEmerald,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        if (card.purchases.isEmpty() && card.payments.isEmpty()) {
            Text("Aún no registras compras ni pagos en esta tarjeta.", fontSize = 13.sp, color = CrInkMuted)
            Spacer(modifier = Modifier.height(14.dp))
        }

        if (!confirmDelete) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { confirmDelete = true },
                shape = RoundedCornerShape(50),
                color = CrRoseBg,
                border = BorderStroke(1.dp, CrRoseBorder)
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = CrRose, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Eliminar tarjeta", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CrRose)
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ModeChip("Cancelar", selected = false, onClick = { confirmDelete = false }, modifier = Modifier.weight(1f))
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onDelete),
                    shape = RoundedCornerShape(50),
                    color = CrRose
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Sí, eliminar", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

// ---- Reusable Sheet Building Blocks ----

@Composable
private fun SheetBaseColumn(
    eyebrow: String,
    title: String,
    icon: ImageVector,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(42.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(CrCardBorder)
        )
        Spacer(modifier = Modifier.height(14.dp))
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
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = eyebrow,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = CrCobalt
                )
                Text(
                    text = title,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 18.sp,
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
                    .clickable(enabled = !isSubmitting, onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, "Cerrar", tint = CrInkMuted, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        content()
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun CrSheetField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = CrInkTitle,
            modifier = Modifier.padding(start = 2.dp, bottom = 5.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, fontSize = 13.sp, color = CrInkSubtle) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = CrInkTitle, fontWeight = FontWeight.Medium),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(15.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = CrSoftSurface,
                focusedBorderColor = CrCobalt,
                unfocusedBorderColor = CrCardBorder,
                cursorColor = CrCobalt,
                focusedTextColor = CrInkTitle,
                unfocusedTextColor = CrInkTitle
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CurrencyToggleRow(currency: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        ModeChip("S/ Soles (PEN)", selected = currency == "PEN", onClick = { onSelect("PEN") }, modifier = Modifier.weight(1f))
        ModeChip("\$ Dólares (USD)", selected = currency == "USD", onClick = { onSelect("USD") }, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(40.dp)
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
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else CrInkTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun AccountChipsPicker(
    accounts: List<Account>,
    selectedAccountId: Long?,
    onSelect: (Long) -> Unit
) {
    Text("Pagar desde", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrInkTitle)
    Spacer(modifier = Modifier.height(7.dp))
    if (accounts.isEmpty()) {
        Text("No tienes cuentas activas registradas.", fontSize = 12.sp, color = CrRose)
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        accounts.forEach { acc ->
            val active = acc.id == selectedAccountId
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelect(acc.id) },
                shape = RoundedCornerShape(16.dp),
                color = if (active) CrIceBg else CrSoftSurface,
                border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) CrCobalt else CrCardBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(acc.name, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = CrInkTitle)
                    Text(
                        text = CurrencyFormatter.format(acc.currentBalance, acc.currency),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CrCobalt,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentMethodChipsRow(
    methods: List<PaymentMethod>,
    selectedId: Short?,
    onSelect: (Short?) -> Unit
) {
    Text("Medio de pago", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrInkTitle)
    Spacer(modifier = Modifier.height(7.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        methods.forEach { pm ->
            val active = pm.id == selectedId
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelect(pm.id) },
                shape = RoundedCornerShape(50),
                color = if (active) CrIceBg else CrSoftSurface,
                border = BorderStroke(1.dp, if (active) CrCobalt else CrCardBorder)
            ) {
                Text(
                    text = pm.name,
                    fontSize = 11.5.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) CrCobalt else CrInkMuted,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun WarningPill(message: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = RoundedCornerShape(14.dp),
        color = CrRoseBg,
        border = BorderStroke(1.dp, CrRoseBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(Icons.Rounded.ErrorOutline, null, tint = CrRose, modifier = Modifier.size(16.dp))
            Text(message, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CrRose)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = CrInkMuted)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = CrInkTitle,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

private fun filterDecimal(raw: String): String {
    val cleaned = raw.replace(",", ".").filter { it.isDigit() || it == '.' }
    val parts = cleaned.split('.')
    return when {
        parts.size <= 1 -> cleaned.take(10)
        else -> "${parts[0].take(8)}.${parts[1].take(2)}"
    }
}

private fun estimateQuotaLocally(principal: BigDecimal, installments: Int, tea: BigDecimal): BigDecimal {
    if (installments <= 1) return principal
    if (tea <= BigDecimal.ZERO) return principal.divide(BigDecimal(installments), 2, RoundingMode.HALF_UP)
    val monthlyRate = (1.0 + tea.toDouble() / 100.0).pow(1.0 / 12.0) - 1.0
    if (monthlyRate <= 0.0) return principal.divide(BigDecimal(installments), 2, RoundingMode.HALF_UP)
    val factor = monthlyRate / (1.0 - (1.0 + monthlyRate).pow(-installments.toDouble()))
    return BigDecimal.valueOf(principal.toDouble() * factor).setScale(2, RoundingMode.HALF_UP)
}

private fun deriveTemLocally(tea: BigDecimal): BigDecimal {
    if (tea <= BigDecimal.ZERO) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
    val temVal = ((1.0 + tea.toDouble() / 100.0).pow(1.0 / 12.0) - 1.0) * 100.0
    return BigDecimal.valueOf(temVal).setScale(2, RoundingMode.HALF_UP)
}

private fun formatEditableMoney(value: BigDecimal): String {
    val scaled = value.setScale(2, RoundingMode.HALF_UP)
    return if (scaled.stripTrailingZeros().scale() <= 0) scaled.toBigInteger().toString() else scaled.toPlainString()
}

private fun formatSlashDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

private fun formatIsoToSlash(iso: String): String =
    runCatching { formatSlashDate(LocalDate.parse(iso)) }.getOrDefault(iso)

@Composable
private fun FormSectionHeading(title: String) {
    Text(
        text = title,
        fontFamily = FinanzaDisplayFontFamily,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.0.sp,
        color = CrCobalt,
        modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
    )
}

@Composable
private fun DatePickerFieldChip(
    label: String,
    value: String,
    hasValue: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = CrInkTitle,
            modifier = Modifier.padding(start = 2.dp, bottom = 5.dp)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(15.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(15.dp),
            color = CrSoftSurface,
            border = BorderStroke(1.dp, CrCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = CrCobalt,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = value,
                    fontSize = 13.sp,
                    fontWeight = if (hasValue) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (hasValue) CrInkTitle else CrInkSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
