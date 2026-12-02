package com.finanza.notification.service

import com.finanza.account.entity.AccountStatus
import com.finanza.account.repository.AccountRepository
import com.finanza.credit.entity.CreditCardStatus
import com.finanza.credit.entity.LoanStatus
import com.finanza.credit.repository.CreditCardRepository
import com.finanza.credit.repository.LoanRepository
import com.finanza.notification.dto.AlertCheckResultDto
import com.finanza.notification.entity.NotificationPreferenceEntity
import com.finanza.notification.entity.NotificationType
import com.finanza.notification.repository.NotificationPreferenceRepository
import com.finanza.recurring.repository.RecurringTransactionRepository
import com.finanza.recurring.service.RecurringTransactionService
import com.finanza.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Motor central de evaluación de alertas inteligentes (pagos próximos de operaciones programadas,
 * préstamos, tarjetas de crédito y cuentas en saldo negativo), con deduplicación diaria por entidad.
 */
@Service
class AlertEvaluationService(
    private val notificationService: NotificationService,
    private val preferenceRepository: NotificationPreferenceRepository,
    private val recurringRepository: RecurringTransactionRepository,
    private val recurringService: RecurringTransactionService,
    private val loanRepository: LoanRepository,
    private val creditCardRepository: CreditCardRepository,
    private val accountRepository: AccountRepository,
    private val userRepository: UserRepository
) {

    private val limaZone: ZoneId = ZoneId.of("America/Lima")
    private val slashFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    @Transactional
    fun evaluateAllUsers(today: LocalDate = LocalDate.now(limaZone)): Int {
        var totalGenerated = 0
        for (user in userRepository.findAll()) {
            val userId = user.id ?: continue
            totalGenerated += evaluateForUser(userId, today).generatedCount
        }
        return totalGenerated
    }

    @Transactional
    fun evaluateForUser(
        userId: Long,
        today: LocalDate = LocalDate.now(limaZone)
    ): AlertCheckResultDto {
        val prefs = preferenceRepository.findByUserId(userId)
            ?: preferenceRepository.save(NotificationPreferenceEntity(userId = userId))

        val startOfDay = today.atStartOfDay(limaZone).toInstant()
        val daysBefore = prefs.recurringReminderDaysBefore.coerceIn(0, 30)
        var generated = 0

        // 1. Recordatorios de operaciones programadas (recurrentes / quincenales / cada 15 días / puntuales)
        if (prefs.recurringRemindersEnabled) {
            val activeRecurrences = recurringRepository
                .findByUserIdOrderByActiveDescNextExecutionDateAsc(userId)
                .filter { it.active }

            for (item in activeRecurrences) {
                val diffDays = ChronoUnit.DAYS.between(today, item.nextExecutionDate).toInt()
                if (!shouldNotifyForLeadDays(diffDays, daysBefore)) continue

                val amount = recurringService.resolveAmountForDate(item, item.nextExecutionDate)
                    .setScale(2, RoundingMode.HALF_UP)
                val slotLabel = recurringService.resolveSlotLabel(item, item.nextExecutionDate)
                val slotSuffix = if (slotLabel != null) " ($slotLabel)" else ""
                val timingText = formatTimingLabel(diffDays, item.nextExecutionDate)

                val created = notificationService.dispatchOnceSince(
                    userId = userId,
                    type = NotificationType.RECURRING_UPCOMING,
                    title = "Pago programado próximo: ${item.title}$slotSuffix",
                    body = "$timingText · ${item.currency} ${amount.toPlainString()}.",
                    referenceEntity = "RECURRING_TRANSACTION",
                    referenceId = item.id,
                    since = startOfDay
                )
                if (created != null) generated++
            }
        }

        // 2. Recordatorios de cuotas de préstamos y vencimientos de tarjetas de crédito
        if (prefs.creditPaymentAlertsEnabled) {
            val activeLoans = loanRepository
                .findByUserIdAndStatusOrderByNextPaymentDateAsc(userId, LoanStatus.ACTIVE)
                .filter { it.remainingBalance > BigDecimal.ZERO }

            for (loan in activeLoans) {
                val diffDays = ChronoUnit.DAYS.between(today, loan.nextPaymentDate).toInt()
                if (!shouldNotifyForLeadDays(diffDays, daysBefore)) continue

                val quota = loan.monthlyInstallment.min(loan.remainingBalance).setScale(2, RoundingMode.HALF_UP)
                val timingText = formatTimingLabel(diffDays, loan.nextPaymentDate)
                val nextNum = (loan.paidInstallments + 1).coerceAtMost(loan.totalInstallments)

                val created = notificationService.dispatchOnceSince(
                    userId = userId,
                    type = NotificationType.PAYMENT_UPCOMING,
                    title = "Cuota #$nextNum próxima: ${loan.name}",
                    body = "$timingText · ${loan.currency} ${quota.toPlainString()} en ${loan.lenderName}.",
                    referenceEntity = "LOAN",
                    referenceId = loan.id,
                    since = startOfDay
                )
                if (created != null) generated++
            }

            val activeCards = creditCardRepository
                .findByUserIdAndStatusOrderByNameAsc(userId, CreditCardStatus.ACTIVE)
                .filter { it.usedAmount > BigDecimal.ZERO }

            for (card in activeCards) {
                val dueDate = resolveNextCardDueDate(today, card.paymentDueDay)
                val diffDays = ChronoUnit.DAYS.between(today, dueDate).toInt()
                if (!shouldNotifyForLeadDays(diffDays, daysBefore)) continue

                val timingText = formatTimingLabel(diffDays, dueDate)
                val usedFormatted = card.usedAmount.setScale(2, RoundingMode.HALF_UP)

                val created = notificationService.dispatchOnceSince(
                    userId = userId,
                    type = NotificationType.PAYMENT_UPCOMING,
                    title = "Vencimiento de tarjeta: ${card.name}",
                    body = "$timingText · Deuda actual ${card.currency} ${usedFormatted.toPlainString()} (${card.issuerName}).",
                    referenceEntity = "CREDIT_CARD",
                    referenceId = card.id,
                    since = startOfDay
                )
                if (created != null) generated++
            }
        }

        // 3. Alertas de cuentas o balance general en negativo
        if (prefs.negativeBalanceAlertsEnabled) {
            val activeAccounts = accountRepository.findByUserIdAndStatusOrderByNameAsc(userId, AccountStatus.ACTIVE)
            for (acc in activeAccounts) {
                if (acc.currentBalance < BigDecimal.ZERO) {
                    val bal = acc.currentBalance.setScale(2, RoundingMode.HALF_UP)
                    val created = notificationService.dispatchOnceSince(
                        userId = userId,
                        type = NotificationType.NEGATIVE_BALANCE,
                        title = "Saldo en negativo: ${acc.name}",
                        body = "Tu cuenta ${acc.name} presenta un saldo negativo de ${acc.currency} ${bal.toPlainString()}.",
                        referenceEntity = "ACCOUNT_NEGATIVE",
                        referenceId = acc.id,
                        since = startOfDay
                    )
                    if (created != null) generated++
                }
            }

            if (activeAccounts.isNotEmpty()) {
                val sameCurrencyGroups = activeAccounts.groupBy { it.currency }
                for ((currency, accs) in sameCurrencyGroups) {
                    val sum = accs.fold(BigDecimal.ZERO) { a, b -> a.add(b.currentBalance) }
                    if (sum < BigDecimal.ZERO && accs.size > 1) {
                        val bal = sum.setScale(2, RoundingMode.HALF_UP)
                        val created = notificationService.dispatchOnceSince(
                            userId = userId,
                            type = NotificationType.NEGATIVE_BALANCE,
                            title = "Balance total en negativo ($currency)",
                            body = "El saldo combinado de tus cuentas en $currency está en negativo ($currency ${bal.toPlainString()}).",
                            referenceEntity = "NET_BALANCE_NEGATIVE_$currency",
                            referenceId = userId,
                            since = startOfDay
                        )
                        if (created != null) generated++
                    }
                }
            }
        }

        val unreadPage = notificationService.listNotifications(userId, unreadOnly = true, page = 0, size = 20)
        return AlertCheckResultDto(
            generatedCount = generated,
            unreadCount = unreadPage.totalElements,
            unreadNotifications = unreadPage.content
        )
    }

    internal fun shouldNotifyForLeadDays(diffDays: Int, configuredDaysBefore: Int): Boolean {
        val lead = configuredDaysBefore.coerceIn(0, 30)
        return when {
            diffDays < 0 -> true // Pago vencido / atrasado
            diffDays == lead -> true // Exactamente la anticipación configurada (0=hoy, 1=mañana, 7=1 semana, etc.)
            diffDays == 0 -> true // Recordatorio urgente el mismo día del vencimiento
            lead >= 2 && diffDays == 1 -> true // Aviso urgente 1 día antes si configuró anticipación mayor (ej. 7 días)
            else -> false
        }
    }

    private fun resolveNextCardDueDate(today: LocalDate, paymentDueDay: Int): LocalDate {
        val ym = YearMonth.from(today)
        val thisMonth = ym.atDay(paymentDueDay.coerceIn(1, ym.lengthOfMonth()))
        return if (thisMonth.isBefore(today)) {
            val nextYm = ym.plusMonths(1)
            nextYm.atDay(paymentDueDay.coerceIn(1, nextYm.lengthOfMonth()))
        } else {
            thisMonth
        }
    }

    private fun formatTimingLabel(diffDays: Int, targetDate: LocalDate): String {
        val dateText = targetDate.format(slashFormatter)
        return when {
            diffDays < -1 -> "Vencido hace ${-diffDays} días ($dateText)"
            diffDays == -1 -> "Venció ayer ($dateText)"
            diffDays == 0 -> "Vence hoy ($dateText)"
            diffDays == 1 -> "Vence mañana ($dateText)"
            diffDays == 7 -> "Vence en 1 semana ($dateText)"
            else -> "Vence en $diffDays días ($dateText)"
        }
    }
}
