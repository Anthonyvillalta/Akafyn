package com.finanza.account.service

import com.finanza.account.dto.AccountDto
import com.finanza.account.dto.AccountsSummaryDto
import com.finanza.account.dto.CreateAccountRequest
import com.finanza.account.dto.UpdateAccountRequest
import com.finanza.account.entity.AccountEntity
import com.finanza.account.entity.AccountStatus
import com.finanza.account.repository.AccountRepository
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.DuplicateResourceException
import com.finanza.common.exception.InsufficientBalanceException
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.util.MoneyUtils
import com.finanza.currency.service.ExchangeRateService
import com.finanza.notification.entity.NotificationType
import com.finanza.notification.service.NotificationService
import com.finanza.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Service
class AccountService(
    private val accountRepository: AccountRepository,
    private val userRepository: UserRepository,
    private val exchangeRateService: ExchangeRateService,
    private val auditService: AuditService,
    private val notificationService: NotificationService? = null
) {

    @Transactional(readOnly = true)
    fun listAccounts(userId: Long, includeInactive: Boolean): AccountsSummaryDto {
        val user = userRepository.findById(userId).orElseThrow {
            ResourceNotFoundException("Usuario no encontrado")
        }
        val entities = if (includeInactive) {
            accountRepository.findByUserIdOrderByStatusAscNameAsc(userId)
        } else {
            accountRepository.findByUserIdAndStatusOrderByNameAsc(userId, AccountStatus.ACTIVE)
        }

        val activeOnly = entities.filter { it.status == AccountStatus.ACTIVE }
        var totalBase = MoneyUtils.ZERO
        for (acc in activeOnly) {
            val rate = exchangeRateService.resolveRate(acc.currency, user.defaultCurrency)
            totalBase = totalBase.add(MoneyUtils.convert(acc.currentBalance, rate))
        }

        return AccountsSummaryDto(
            baseCurrency = user.defaultCurrency,
            totalBalanceInBaseCurrency = MoneyUtils.normalizeMoney(totalBase),
            accounts = entities.map { it.toDto() }
        )
    }

    @Transactional(readOnly = true)
    fun getAccount(userId: Long, accountId: Long): AccountDto {
        val account = accountRepository.findByIdAndUserId(accountId, userId)
            ?: throw ResourceNotFoundException("Cuenta financiera no encontrada")
        return account.toDto()
    }

    @Transactional
    fun createAccount(userId: Long, request: CreateAccountRequest, ipAddress: String?, userAgent: String?): AccountDto {
        val cleanName = request.name.trim()
        if (accountRepository.existsByUserIdAndNameIgnoreCase(userId, cleanName)) {
            throw DuplicateResourceException(
                "Ya tienes una cuenta registrada con el nombre '$cleanName'",
                fieldErrors = mapOf("name" to "Nombre de cuenta duplicado")
            )
        }

        val currency = MoneyUtils.normalizeCurrency(request.currency)
        val initial = MoneyUtils.normalizeMoney(request.initialBalance)
        if (!request.allowNegative && initial < BigDecimal.ZERO) {
            throw BusinessRuleException("El saldo inicial no puede ser negativo")
        }

        val now = Instant.now()
        val saved = accountRepository.save(
            AccountEntity(
                userId = userId,
                name = cleanName,
                accountType = request.accountType,
                institutionName = request.institutionName?.trim()?.ifBlank { null },
                currency = currency,
                initialBalance = initial,
                currentBalance = initial,
                allowNegative = request.allowNegative,
                colorHex = request.colorHex.uppercase(),
                iconName = request.iconName.trim().ifBlank { "account_balance_wallet" },
                status = AccountStatus.ACTIVE,
                createdAt = now,
                updatedAt = now
            )
        )

        val accountId = requireNotNull(saved.id)
        auditService.record(
            userId = userId,
            entityName = "ACCOUNT",
            entityId = accountId,
            action = "ACCOUNT_CREATED",
            newValues = mapOf(
                "name" to saved.name,
                "accountType" to saved.accountType.name,
                "currency" to saved.currency,
                "initialBalance" to saved.initialBalance.toPlainString()
            ),
            ipAddress = ipAddress,
            userAgent = userAgent
        )

        return saved.toDto()
    }

    @Transactional
    fun updateAccount(
        userId: Long,
        accountId: Long,
        request: UpdateAccountRequest,
        ipAddress: String?,
        userAgent: String?
    ): AccountDto {
        val account = accountRepository.findByIdAndUserIdForUpdate(accountId, userId)
            ?: throw ResourceNotFoundException("Cuenta financiera no encontrada")

        val cleanName = request.name.trim()
        if (accountRepository.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, cleanName, accountId)) {
            throw DuplicateResourceException(
                "Ya existe otra cuenta con el nombre '$cleanName'",
                fieldErrors = mapOf("name" to "Nombre de cuenta duplicado")
            )
        }

        if (!request.allowNegative && account.currentBalance < BigDecimal.ZERO) {
            throw BusinessRuleException("No puedes desactivar saldo negativo mientras la cuenta tenga saldo menor a cero")
        }

        val oldSnapshot = mapOf("name" to account.name, "accountType" to account.accountType.name)

        account.name = cleanName
        account.accountType = request.accountType
        account.institutionName = request.institutionName?.trim()?.ifBlank { null }
        account.allowNegative = request.allowNegative
        account.colorHex = request.colorHex.uppercase()
        account.iconName = request.iconName.trim().ifBlank { account.iconName }
        account.updatedAt = Instant.now()

        val saved = accountRepository.save(account)

        auditService.record(
            userId = userId,
            entityName = "ACCOUNT",
            entityId = accountId,
            action = "ACCOUNT_UPDATED",
            oldValues = oldSnapshot,
            newValues = mapOf("name" to saved.name, "accountType" to saved.accountType.name),
            ipAddress = ipAddress,
            userAgent = userAgent
        )

        return saved.toDto()
    }

    @Transactional
    fun deactivateAccount(userId: Long, accountId: Long, ipAddress: String?, userAgent: String?): AccountDto {
        val account = accountRepository.findByIdAndUserIdForUpdate(accountId, userId)
            ?: throw ResourceNotFoundException("Cuenta financiera no encontrada")
        if (account.status == AccountStatus.INACTIVE) {
            return account.toDto()
        }
        account.status = AccountStatus.INACTIVE
        account.updatedAt = Instant.now()
        val saved = accountRepository.save(account)

        auditService.record(
            userId = userId,
            entityName = "ACCOUNT",
            entityId = accountId,
            action = "ACCOUNT_DEACTIVATED",
            ipAddress = ipAddress,
            userAgent = userAgent
        )
        return saved.toDto()
    }

    @Transactional
    fun activateAccount(userId: Long, accountId: Long, ipAddress: String?, userAgent: String?): AccountDto {
        val account = accountRepository.findByIdAndUserIdForUpdate(accountId, userId)
            ?: throw ResourceNotFoundException("Cuenta financiera no encontrada")
        account.status = AccountStatus.ACTIVE
        account.updatedAt = Instant.now()
        val saved = accountRepository.save(account)

        auditService.record(
            userId = userId,
            entityName = "ACCOUNT",
            entityId = accountId,
            action = "ACCOUNT_ACTIVATED",
            ipAddress = ipAddress,
            userAgent = userAgent
        )
        return saved.toDto()
    }

    /**
     * Bloquea la cuenta con `PESSIMISTIC_WRITE` y aplica `deltaSigned` validando regla de saldo negativo.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    fun lockAndApplyBalanceDelta(
        userId: Long,
        accountId: Long,
        deltaSigned: BigDecimal,
        requireActive: Boolean = true
    ): AccountEntity {
        val account = accountRepository.findByIdAndUserIdForUpdate(accountId, userId)
            ?: throw ResourceNotFoundException("La cuenta financiera no existe o no pertenece al usuario")

        if (requireActive && account.status != AccountStatus.ACTIVE) {
            throw BusinessRuleException("La cuenta '${account.name}' se encuentra desactivada")
        }

        val updatedBalance = MoneyUtils.normalizeMoney(account.currentBalance.add(deltaSigned))
        if (!account.allowNegative && updatedBalance < BigDecimal.ZERO) {
            throw InsufficientBalanceException(
                "Saldo insuficiente en '${account.name}'. Disponible: ${account.currency} ${account.currentBalance.toPlainString()}"
            )
        }

        account.currentBalance = updatedBalance
        account.updatedAt = Instant.now()
        val saved = accountRepository.save(account)

        if (updatedBalance < BigDecimal.ZERO) {
            val limaZone = ZoneId.of("America/Lima")
            val startOfDay = LocalDate.now(limaZone).atStartOfDay(limaZone).toInstant()
            notificationService?.dispatchOnceSince(
                userId = userId,
                type = NotificationType.NEGATIVE_BALANCE,
                title = "Saldo en negativo: ${saved.name}",
                body = "Tu cuenta ${saved.name} quedó en saldo negativo (${saved.currency} ${updatedBalance.setScale(2, RoundingMode.HALF_UP).toPlainString()}).",
                referenceEntity = "ACCOUNT_NEGATIVE",
                referenceId = saved.id,
                since = startOfDay
            )
        }
        return saved
    }

    fun AccountEntity.toDto(): AccountDto = AccountDto(
        id = requireNotNull(id),
        name = name,
        accountType = accountType,
        institutionName = institutionName,
        currency = currency,
        initialBalance = initialBalance,
        currentBalance = currentBalance,
        allowNegative = allowNegative,
        colorHex = colorHex,
        iconName = iconName,
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
