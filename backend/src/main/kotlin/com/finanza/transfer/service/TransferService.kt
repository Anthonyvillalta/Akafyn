package com.finanza.transfer.service

import com.finanza.account.entity.AccountEntity
import com.finanza.account.entity.AccountStatus
import com.finanza.account.repository.AccountRepository
import com.finanza.account.service.AccountService
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.ErrorCode
import com.finanza.common.exception.InsufficientBalanceException
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.response.PageResponse
import com.finanza.common.util.MoneyUtils
import com.finanza.currency.service.ExchangeRateService
import com.finanza.transaction.entity.TransactionEntity
import com.finanza.transaction.entity.TransactionStatus
import com.finanza.transaction.entity.TransactionTypeCode
import com.finanza.transaction.repository.TransactionRepository
import com.finanza.transaction.repository.TransactionTypeRepository
import com.finanza.transfer.dto.CreateTransferRequest
import com.finanza.transfer.dto.TransferDto
import com.finanza.transfer.entity.TransferEntity
import com.finanza.transfer.entity.TransferStatus
import com.finanza.transfer.repository.TransferRepository
import com.finanza.user.repository.UserRepository
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class TransferService(
    private val transferRepository: TransferRepository,
    private val accountRepository: AccountRepository,
    private val accountService: AccountService,
    private val transactionRepository: TransactionRepository,
    private val transactionTypeRepository: TransactionTypeRepository,
    private val userRepository: UserRepository,
    private val exchangeRateService: ExchangeRateService,
    private val auditService: AuditService
) {

    @Transactional(readOnly = true)
    fun listTransfers(userId: Long, page: Int, size: Int): PageResponse<TransferDto> {
        val pageable = PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 100))
        val accounts = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        val pageData = transferRepository.findByUserIdOrderByTransferDateDesc(userId, pageable)
        return PageResponse.from(pageData) { t ->
            t.toDto(
                sourceName = accounts[t.sourceAccountId]?.name ?: "Cuenta Origen",
                destName = accounts[t.destinationAccountId]?.name ?: "Cuenta Destino"
            )
        }
    }

    @Transactional(readOnly = true)
    fun getTransfer(userId: Long, transferId: Long): TransferDto {
        val t = transferRepository.findByIdAndUserId(transferId, userId)
            ?: throw ResourceNotFoundException("Transferencia no encontrada")
        val src = accountRepository.findByIdAndUserId(t.sourceAccountId, userId)
        val dst = accountRepository.findByIdAndUserId(t.destinationAccountId, userId)
        return t.toDto(src?.name ?: "Cuenta Origen", dst?.name ?: "Cuenta Destino")
    }

    @Transactional
    fun executeTransfer(
        userId: Long,
        request: CreateTransferRequest,
        ipAddress: String?,
        userAgent: String?
    ): TransferDto {
        if (request.sourceAccountId == request.destinationAccountId) {
            throw BusinessRuleException(
                "No puedes transferir dinero hacia la misma cuenta",
                errorCode = ErrorCode.SAME_ACCOUNT_TRANSFER,
                fieldErrors = mapOf("destinationAccountId" to "Debe ser distinta a la cuenta origen")
            )
        }

        val sourceAmount = MoneyUtils.requirePositive(request.amount, "amount")
        val user = userRepository.findById(userId).orElseThrow {
            ResourceNotFoundException("Usuario no encontrado")
        }

        // Adquisición determinista de bloqueos en orden ascendente por ID para evitar deadlocks.
        val (sourceAccount, destAccount) = lockPair(userId, request.sourceAccountId, request.destinationAccountId)

        if (sourceAccount.status != AccountStatus.ACTIVE || destAccount.status != AccountStatus.ACTIVE) {
            throw BusinessRuleException("Ambas cuentas deben estar activas para realizar transferencias")
        }

        val projectedSourceBalance = MoneyUtils.normalizeMoney(sourceAccount.currentBalance.subtract(sourceAmount))
        if (!sourceAccount.allowNegative && projectedSourceBalance < BigDecimal.ZERO) {
            throw InsufficientBalanceException(
                "Saldo insuficiente en '${sourceAccount.name}'. Disponible: ${sourceAccount.currency} ${sourceAccount.currentBalance.toPlainString()}"
            )
        }

        val rate = if (sourceAccount.currency == destAccount.currency) {
            BigDecimal.ONE.setScale(MoneyUtils.RATE_SCALE, MoneyUtils.ROUNDING)
        } else {
            exchangeRateService.resolveRate(sourceAccount.currency, destAccount.currency, request.exchangeRate)
        }
        val destAmount = MoneyUtils.convert(sourceAmount, rate)

        val now = Instant.now()
        val transferDate = request.transferDate ?: now
        val groupId = UUID.randomUUID().toString()
        val cleanDesc = request.description?.trim()?.ifBlank { null }
            ?: "Transferencia: ${sourceAccount.name} -> ${destAccount.name}"

        sourceAccount.currentBalance = projectedSourceBalance
        sourceAccount.updatedAt = now
        destAccount.currentBalance = MoneyUtils.normalizeMoney(destAccount.currentBalance.add(destAmount))
        destAccount.updatedAt = now
        accountRepository.save(sourceAccount)
        accountRepository.save(destAccount)

        val savedTransfer = transferRepository.save(
            TransferEntity(
                userId = userId,
                sourceAccountId = requireNotNull(sourceAccount.id),
                destinationAccountId = requireNotNull(destAccount.id),
                transferGroupId = groupId,
                sourceAmount = sourceAmount,
                sourceCurrency = sourceAccount.currency,
                destinationAmount = destAmount,
                destinationCurrency = destAccount.currency,
                exchangeRate = rate,
                description = cleanDesc.take(200),
                transferDate = transferDate,
                status = TransferStatus.CONFIRMED,
                createdAt = now,
                updatedAt = now
            )
        )

        val transferId = requireNotNull(savedTransfer.id)
        val outType = requireNotNull(transactionTypeRepository.findByCode(TransactionTypeCode.TRANSFER_OUT))
        val inType = requireNotNull(transactionTypeRepository.findByCode(TransactionTypeCode.TRANSFER_IN))

        val srcToBase = exchangeRateService.resolveRate(sourceAccount.currency, user.defaultCurrency)
        val dstToBase = exchangeRateService.resolveRate(destAccount.currency, user.defaultCurrency)

        transactionRepository.save(
            TransactionEntity(
                userId = userId,
                accountId = requireNotNull(sourceAccount.id),
                categoryId = null,
                transactionTypeId = outType.id,
                transferId = transferId,
                referenceCode = UUID.randomUUID().toString(),
                amount = sourceAmount,
                currency = sourceAccount.currency,
                exchangeRateToBase = srcToBase,
                baseAmount = MoneyUtils.convert(sourceAmount, srcToBase),
                description = "Transferencia enviada a ${destAccount.name}".take(200),
                notes = cleanDesc,
                transactionDate = transferDate,
                status = TransactionStatus.CONFIRMED,
                createdBy = userId,
                createdAt = now,
                updatedAt = now
            )
        )

        transactionRepository.save(
            TransactionEntity(
                userId = userId,
                accountId = requireNotNull(destAccount.id),
                categoryId = null,
                transactionTypeId = inType.id,
                transferId = transferId,
                referenceCode = UUID.randomUUID().toString(),
                amount = destAmount,
                currency = destAccount.currency,
                exchangeRateToBase = dstToBase,
                baseAmount = MoneyUtils.convert(destAmount, dstToBase),
                description = "Transferencia recibida de ${sourceAccount.name}".take(200),
                notes = cleanDesc,
                transactionDate = transferDate,
                status = TransactionStatus.CONFIRMED,
                createdBy = userId,
                createdAt = now,
                updatedAt = now
            )
        )

        auditService.record(
            userId = userId,
            entityName = "TRANSFER",
            entityId = transferId,
            action = "TRANSFER_CONFIRMED",
            newValues = mapOf(
                "transferGroupId" to groupId,
                "sourceAccountId" to sourceAccount.id,
                "destinationAccountId" to destAccount.id,
                "sourceAmount" to sourceAmount.toPlainString(),
                "destinationAmount" to destAmount.toPlainString(),
                "exchangeRate" to rate.toPlainString()
            ),
            ipAddress = ipAddress,
            userAgent = userAgent
        )

        return savedTransfer.toDto(sourceAccount.name, destAccount.name)
    }

    @Transactional
    fun voidTransfer(
        userId: Long,
        transferId: Long,
        reason: String,
        ipAddress: String?,
        userAgent: String?
    ): TransferDto {
        val transfer = transferRepository.findByIdAndUserId(transferId, userId)
            ?: throw ResourceNotFoundException("Transferencia no encontrada")
        if (transfer.status == TransferStatus.VOIDED) {
            throw BusinessRuleException("La transferencia ya fue anulada")
        }

        val (sourceAccount, destAccount) = lockPair(userId, transfer.sourceAccountId, transfer.destinationAccountId)
        val now = Instant.now()
        val cleanReason = reason.trim()

        // Reversa en destino (-) y origen (+)
        accountService.lockAndApplyBalanceDelta(
            userId = userId,
            accountId = requireNotNull(destAccount.id),
            deltaSigned = transfer.destinationAmount.negate(),
            requireActive = false
        )
        accountService.lockAndApplyBalanceDelta(
            userId = userId,
            accountId = requireNotNull(sourceAccount.id),
            deltaSigned = transfer.sourceAmount,
            requireActive = false
        )

        transfer.status = TransferStatus.VOIDED
        transfer.voidedAt = now
        transfer.voidReason = cleanReason
        transfer.updatedAt = now
        transferRepository.save(transfer)

        val revCredit = requireNotNull(transactionTypeRepository.findByCode(TransactionTypeCode.REVERSAL_CREDIT))
        val revDebit = requireNotNull(transactionTypeRepository.findByCode(TransactionTypeCode.REVERSAL_DEBIT))

        val legs = transactionRepository.findByTransferIdAndUserId(transferId, userId)
        for (leg in legs) {
            leg.status = TransactionStatus.VOIDED
            leg.voidedAt = now
            leg.voidReason = cleanReason
            leg.updatedBy = userId
            leg.updatedAt = now
            transactionRepository.save(leg)

            val isOutLeg = leg.accountId == transfer.sourceAccountId
            val revType = if (isOutLeg) revCredit else revDebit
            transactionRepository.save(
                TransactionEntity(
                    userId = userId,
                    accountId = leg.accountId,
                    transactionTypeId = revType.id,
                    transferId = transferId,
                    originalTransactionId = leg.id,
                    referenceCode = UUID.randomUUID().toString(),
                    amount = leg.amount,
                    currency = leg.currency,
                    exchangeRateToBase = leg.exchangeRateToBase,
                    baseAmount = leg.baseAmount,
                    description = "Anulación transferencia: ${leg.description}".take(200),
                    notes = "Motivo: $cleanReason",
                    transactionDate = now,
                    status = TransactionStatus.CONFIRMED,
                    createdBy = userId,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }

        auditService.record(
            userId = userId,
            entityName = "TRANSFER",
            entityId = transferId,
            action = "TRANSFER_VOIDED",
            newValues = mapOf("reason" to cleanReason),
            ipAddress = ipAddress,
            userAgent = userAgent
        )

        return transfer.toDto(sourceAccount.name, destAccount.name)
    }

    private fun lockPair(userId: Long, sourceId: Long, destId: Long): Pair<AccountEntity, AccountEntity> {
        val firstId = minOf(sourceId, destId)
        val secondId = maxOf(sourceId, destId)
        val first = accountRepository.findByIdAndUserIdForUpdate(firstId, userId)
            ?: throw ResourceNotFoundException("Una de las cuentas no existe o no pertenece al usuario")
        val second = accountRepository.findByIdAndUserIdForUpdate(secondId, userId)
            ?: throw ResourceNotFoundException("Una de las cuentas no existe o no pertenece al usuario")
        return if (sourceId == firstId) first to second else second to first
    }

    private fun TransferEntity.toDto(sourceName: String, destName: String): TransferDto = TransferDto(
        id = requireNotNull(id),
        transferGroupId = transferGroupId,
        sourceAccountId = sourceAccountId,
        sourceAccountName = sourceName,
        destinationAccountId = destinationAccountId,
        destinationAccountName = destName,
        sourceAmount = sourceAmount,
        sourceCurrency = sourceCurrency,
        destinationAmount = destinationAmount,
        destinationCurrency = destinationCurrency,
        exchangeRate = exchangeRate,
        description = description,
        transferDate = transferDate,
        status = status,
        voidedAt = voidedAt,
        voidReason = voidReason,
        createdAt = createdAt
    )
}
