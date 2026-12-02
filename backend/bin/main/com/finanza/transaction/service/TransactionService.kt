package com.finanza.transaction.service

import com.finanza.account.entity.AccountEntity
import com.finanza.account.repository.AccountRepository
import com.finanza.account.service.AccountService
import com.finanza.budget.service.BudgetService
import com.finanza.category.entity.CategoryEntity
import com.finanza.category.entity.FlowType
import com.finanza.category.repository.CategoryRepository
import com.finanza.category.service.CategoryService
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.response.PageResponse
import com.finanza.common.util.MoneyUtils
import com.finanza.currency.service.ExchangeRateService
import com.finanza.transaction.dto.CreateTransactionRequest
import com.finanza.transaction.dto.EntryKind
import com.finanza.transaction.dto.TransactionDto
import com.finanza.transaction.dto.UpdateTransactionRequest
import com.finanza.transaction.entity.PaymentMethodEntity
import com.finanza.transaction.entity.TransactionEntity
import com.finanza.transaction.entity.TransactionStatus
import com.finanza.transaction.entity.TransactionTypeCode
import com.finanza.transaction.entity.TransactionTypeEntity
import com.finanza.transaction.repository.PaymentMethodRepository
import com.finanza.transaction.repository.TransactionFilterCriteria
import com.finanza.transaction.repository.TransactionRepository
import com.finanza.transaction.repository.TransactionSpecifications
import com.finanza.transaction.repository.TransactionTypeRepository
import com.finanza.user.repository.UserRepository
import org.springframework.core.io.Resource
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.multipart.MultipartFile
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class TransactionService(
    private val transactionRepository: TransactionRepository,
    private val transactionTypeRepository: TransactionTypeRepository,
    private val paymentMethodRepository: PaymentMethodRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val userRepository: UserRepository,
    private val accountService: AccountService,
    private val categoryService: CategoryService,
    private val exchangeRateService: ExchangeRateService,
    private val budgetService: BudgetService,
    private val receiptStorageService: ReceiptStorageService,
    private val auditService: AuditService
) {

    @Transactional(readOnly = true)
    fun listTransactions(
        userId: Long,
        accountId: Long?,
        categoryId: Long?,
        typeCodes: List<TransactionTypeCode>?,
        paymentMethodId: Short?,
        status: TransactionStatus?,
        from: Instant?,
        to: Instant?,
        search: String?,
        page: Int,
        size: Int,
        sortBy: String,
        sortDir: String
    ): PageResponse<TransactionDto> {
        val typeIds = typeCodes?.mapNotNull { transactionTypeRepository.findByCode(it)?.id }
        if (!typeCodes.isNullOrEmpty() && typeIds.isNullOrEmpty()) {
            return PageResponse(emptyList(), page, size, 0, 0, hasNext = false, hasPrevious = false)
        }

        val safeSortColumn = when (sortBy) {
            "amount" -> "amount"
            "createdAt" -> "createdAt"
            else -> "transactionDate"
        }
        val direction = if (sortDir.equals("ASC", ignoreCase = true)) Sort.Direction.ASC else Sort.Direction.DESC
        val pageable = PageRequest.of(
            page.coerceAtLeast(0),
            size.coerceIn(1, 100),
            Sort.by(direction, safeSortColumn).and(Sort.by(direction, "id"))
        )

        val spec = TransactionSpecifications.withFilter(
            TransactionFilterCriteria(
                userId = userId,
                accountId = accountId,
                categoryId = categoryId,
                transactionTypeIds = typeIds,
                paymentMethodId = paymentMethodId,
                status = status,
                from = from,
                to = to,
                search = search
            )
        )

        val pageResult = transactionRepository.findAll(spec, pageable)
        return enrichPage(userId, pageResult)
    }

    @Transactional(readOnly = true)
    fun getTransaction(userId: Long, transactionId: Long): TransactionDto {
        val entity = transactionRepository.findByIdAndUserId(transactionId, userId)
            ?: throw ResourceNotFoundException("Movimiento financiero no encontrado")
        return enrichSingle(userId, entity)
    }

    @Transactional
    fun createIncomeOrExpense(
        userId: Long,
        request: CreateTransactionRequest,
        ipAddress: String?,
        userAgent: String?
    ): TransactionDto {
        val user = userRepository.findById(userId).orElseThrow {
            ResourceNotFoundException("Usuario no encontrado")
        }
        val amount = MoneyUtils.requirePositive(request.amount, "amount")
        val typeCode = when (request.kind) {
            EntryKind.INCOME -> TransactionTypeCode.INCOME
            EntryKind.EXPENSE -> TransactionTypeCode.EXPENSE
        }
        val flowType = when (request.kind) {
            EntryKind.INCOME -> FlowType.INCOME
            EntryKind.EXPENSE -> FlowType.EXPENSE
        }
        val txType = requireNotNull(transactionTypeRepository.findByCode(typeCode))

        val category = categoryService.requireAccessibleForFlow(userId, request.categoryId, flowType)
        val paymentMethod = validatePaymentMethod(request.paymentMethodId)

        val delta = if (txType.balanceSign.toInt() > 0) amount else amount.negate()
        val account = accountService.lockAndApplyBalanceDelta(userId, request.accountId, delta)

        val rateToBase = exchangeRateService.resolveRate(account.currency, user.defaultCurrency)
        val baseAmount = MoneyUtils.convert(amount, rateToBase)
        val now = Instant.now()
        val txDate = request.transactionDate ?: now

        val saved = transactionRepository.save(
            TransactionEntity(
                userId = userId,
                accountId = requireNotNull(account.id),
                categoryId = requireNotNull(category.id),
                transactionTypeId = txType.id,
                paymentMethodId = paymentMethod?.id,
                referenceCode = UUID.randomUUID().toString(),
                amount = amount,
                currency = account.currency,
                exchangeRateToBase = rateToBase,
                baseAmount = baseAmount,
                description = request.description.trim(),
                sourceOrMerchant = request.sourceOrMerchant?.trim()?.ifBlank { null },
                notes = request.notes?.trim()?.ifBlank { null },
                transactionDate = txDate,
                status = TransactionStatus.CONFIRMED,
                createdBy = userId,
                createdAt = now,
                updatedAt = now
            )
        )

        val savedId = requireNotNull(saved.id)
        auditService.record(
            userId = userId,
            entityName = "TRANSACTION",
            entityId = savedId,
            action = "${typeCode.name}_CREATED",
            newValues = mapOf(
                "accountId" to account.id,
                "amount" to saved.amount.toPlainString(),
                "currency" to saved.currency,
                "categoryId" to saved.categoryId
            ),
            ipAddress = ipAddress,
            userAgent = userAgent
        )

        if (typeCode == TransactionTypeCode.EXPENSE) {
            budgetService.evaluateBudgetsAfterExpense(userId, saved.categoryId, saved.transactionDate)
        }

        return toDto(saved, txType, account, category, paymentMethod)
    }

    @Transactional
    fun updateTransaction(
        userId: Long,
        transactionId: Long,
        request: UpdateTransactionRequest,
        ipAddress: String?,
        userAgent: String?
    ): TransactionDto {
        val existing = transactionRepository.findByIdAndUserId(transactionId, userId)
            ?: throw ResourceNotFoundException("Movimiento financiero no encontrado")

        if (existing.status != TransactionStatus.CONFIRMED) {
            throw BusinessRuleException("No se puede editar una operación anulada")
        }

        val txType = transactionTypeRepository.findById(existing.transactionTypeId).orElseThrow()
        if (txType.code != TransactionTypeCode.INCOME && txType.code != TransactionTypeCode.EXPENSE) {
            throw BusinessRuleException("Solo se pueden editar directamente ingresos y gastos")
        }

        val expectedFlow = if (txType.code == TransactionTypeCode.INCOME) FlowType.INCOME else FlowType.EXPENSE
        val category = categoryService.requireAccessibleForFlow(userId, request.categoryId, expectedFlow)
        val paymentMethod = validatePaymentMethod(request.paymentMethodId)
        val newAmount = MoneyUtils.requirePositive(request.amount, "amount")
        val sign = BigDecimal.valueOf(txType.balanceSign.toLong())

        val oldAccountId = existing.accountId
        val newAccountId = request.accountId
        val oldDeltaRevert = existing.amount.multiply(sign).negate()
        val newDeltaApply = newAmount.multiply(sign)

        // Bloqueo ordenado por accountId ascendente cuando hay cambio de cuenta para prevenir deadlocks.
        val targetAccount: AccountEntity = if (oldAccountId == newAccountId) {
            val netDelta = newDeltaApply.add(oldDeltaRevert)
            accountService.lockAndApplyBalanceDelta(userId, oldAccountId, netDelta)
        } else {
            if (oldAccountId < newAccountId) {
                accountService.lockAndApplyBalanceDelta(userId, oldAccountId, oldDeltaRevert, requireActive = false)
                accountService.lockAndApplyBalanceDelta(userId, newAccountId, newDeltaApply, requireActive = true)
            } else {
                val updatedNew = accountService.lockAndApplyBalanceDelta(userId, newAccountId, newDeltaApply, requireActive = true)
                accountService.lockAndApplyBalanceDelta(userId, oldAccountId, oldDeltaRevert, requireActive = false)
                updatedNew
            }
        }

        val user = userRepository.findById(userId).orElseThrow()
        val rateToBase = exchangeRateService.resolveRate(targetAccount.currency, user.defaultCurrency)
        val baseAmount = MoneyUtils.convert(newAmount, rateToBase)
        val oldSnapshot = mapOf(
            "accountId" to existing.accountId,
            "amount" to existing.amount.toPlainString(),
            "categoryId" to existing.categoryId
        )

        existing.accountId = requireNotNull(targetAccount.id)
        existing.categoryId = requireNotNull(category.id)
        existing.paymentMethodId = paymentMethod?.id
        existing.amount = newAmount
        existing.currency = targetAccount.currency
        existing.exchangeRateToBase = rateToBase
        existing.baseAmount = baseAmount
        existing.description = request.description.trim()
        existing.sourceOrMerchant = request.sourceOrMerchant?.trim()?.ifBlank { null }
        existing.notes = request.notes?.trim()?.ifBlank { null }
        if (request.transactionDate != null) {
            existing.transactionDate = request.transactionDate
        }
        existing.updatedBy = userId
        existing.updatedAt = Instant.now()

        val saved = transactionRepository.save(existing)

        auditService.record(
            userId = userId,
            entityName = "TRANSACTION",
            entityId = transactionId,
            action = "TRANSACTION_UPDATED",
            oldValues = oldSnapshot,
            newValues = mapOf(
                "accountId" to saved.accountId,
                "amount" to saved.amount.toPlainString(),
                "categoryId" to saved.categoryId
            ),
            ipAddress = ipAddress,
            userAgent = userAgent
        )

        if (txType.code == TransactionTypeCode.EXPENSE) {
            budgetService.evaluateBudgetsAfterExpense(userId, saved.categoryId, saved.transactionDate)
        }

        return toDto(saved, txType, targetAccount, category, paymentMethod)
    }

    @Transactional
    fun voidTransaction(
        userId: Long,
        transactionId: Long,
        reason: String,
        ipAddress: String?,
        userAgent: String?
    ): TransactionDto {
        val original = transactionRepository.findByIdAndUserId(transactionId, userId)
            ?: throw ResourceNotFoundException("Movimiento financiero no encontrado")

        if (original.status == TransactionStatus.VOIDED) {
            throw BusinessRuleException("Este movimiento ya fue anulado anteriormente")
        }

        val originalType = transactionTypeRepository.findById(original.transactionTypeId).orElseThrow()
        when (originalType.code) {
            TransactionTypeCode.TRANSFER_OUT, TransactionTypeCode.TRANSFER_IN ->
                throw BusinessRuleException("Las transferencias deben anularse desde /api/v1/transfers/{id}/void")
            TransactionTypeCode.SAVINGS_CONTRIBUTION, TransactionTypeCode.SAVINGS_WITHDRAWAL ->
                throw BusinessRuleException("Los movimientos de objetivos de ahorro deben revertirse mediante retiro o aporte en el objetivo")
            TransactionTypeCode.REVERSAL_CREDIT, TransactionTypeCode.REVERSAL_DEBIT ->
                throw BusinessRuleException("No se puede anular un asiento de reversión")
            TransactionTypeCode.INCOME, TransactionTypeCode.EXPENSE -> Unit
        }

        val reverseDelta = if (originalType.balanceSign.toInt() > 0) original.amount.negate() else original.amount
        val account = accountService.lockAndApplyBalanceDelta(
            userId = userId,
            accountId = original.accountId,
            deltaSigned = reverseDelta,
            requireActive = false
        )

        val now = Instant.now()
        val cleanReason = reason.trim()
        original.status = TransactionStatus.VOIDED
        original.voidedAt = now
        original.voidReason = cleanReason
        original.updatedBy = userId
        original.updatedAt = now
        transactionRepository.save(original)

        val reversalCode = if (originalType.balanceSign.toInt() > 0) {
            TransactionTypeCode.REVERSAL_DEBIT
        } else {
            TransactionTypeCode.REVERSAL_CREDIT
        }
        val reversalType = requireNotNull(transactionTypeRepository.findByCode(reversalCode))

        transactionRepository.save(
            TransactionEntity(
                userId = userId,
                accountId = original.accountId,
                categoryId = original.categoryId,
                transactionTypeId = reversalType.id,
                paymentMethodId = original.paymentMethodId,
                originalTransactionId = original.id,
                referenceCode = UUID.randomUUID().toString(),
                amount = original.amount,
                currency = original.currency,
                exchangeRateToBase = original.exchangeRateToBase,
                baseAmount = original.baseAmount,
                description = "Anulación: ${original.description}".take(200),
                notes = "Motivo: $cleanReason",
                transactionDate = now,
                status = TransactionStatus.CONFIRMED,
                createdBy = userId,
                createdAt = now,
                updatedAt = now
            )
        )

        auditService.record(
            userId = userId,
            entityName = "TRANSACTION",
            entityId = transactionId,
            action = "TRANSACTION_VOIDED",
            oldValues = mapOf("status" to "CONFIRMED"),
            newValues = mapOf("status" to "VOIDED", "reason" to cleanReason),
            ipAddress = ipAddress,
            userAgent = userAgent
        )

        val category = original.categoryId?.let { categoryRepository.findById(it).orElse(null) }
        val pm = original.paymentMethodId?.let { paymentMethodRepository.findById(it).orElse(null) }
        return toDto(original, originalType, account, category, pm)
    }

    @Transactional
    fun attachReceipt(userId: Long, transactionId: Long, file: MultipartFile): TransactionDto {
        val tx = transactionRepository.findByIdAndUserId(transactionId, userId)
            ?: throw ResourceNotFoundException("Movimiento financiero no encontrado")
        val stored = receiptStorageService.store(userId, transactionId, file)
        tx.receiptUrl = stored.relativePath
        tx.receiptMimeType = stored.mimeType
        tx.updatedBy = userId
        tx.updatedAt = Instant.now()
        val saved = transactionRepository.save(tx)
        auditService.record(
            userId = userId,
            entityName = "TRANSACTION",
            entityId = transactionId,
            action = "RECEIPT_ATTACHED"
        )
        return enrichSingle(userId, saved)
    }

    @Transactional(readOnly = true)
    fun loadReceipt(userId: Long, transactionId: Long): Pair<Resource, String> {
        val tx = transactionRepository.findByIdAndUserId(transactionId, userId)
            ?: throw ResourceNotFoundException("Movimiento financiero no encontrado")
        val path = tx.receiptUrl ?: throw ResourceNotFoundException("Este movimiento no tiene comprobante adjunto")
        val mime = tx.receiptMimeType ?: "application/octet-stream"
        return receiptStorageService.load(path) to mime
    }

    fun enrichPage(userId: Long, page: org.springframework.data.domain.Page<TransactionEntity>): PageResponse<TransactionDto> {
        if (page.isEmpty) {
            return PageResponse.from(page) { throw IllegalStateException() }
        }
        val types = transactionTypeRepository.findAll().associateBy { it.id }
        val accounts = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        val categories = categoryRepository.findAvailableForUser(userId, null, onlyActive = false).associateBy { it.id }
        val methods = paymentMethodRepository.findAll().associateBy { it.id }

        return PageResponse.from(page) { tx ->
            toDto(
                tx = tx,
                txType = types[tx.transactionTypeId],
                account = accounts[tx.accountId],
                category = tx.categoryId?.let { categories[it] },
                paymentMethod = tx.paymentMethodId?.let { methods[it] }
            )
        }
    }

    fun enrichSingle(userId: Long, tx: TransactionEntity): TransactionDto {
        val txType = transactionTypeRepository.findById(tx.transactionTypeId).orElse(null)
        val account = accountRepository.findByIdAndUserId(tx.accountId, userId)
        val category = tx.categoryId?.let { categoryRepository.findById(it).orElse(null) }
        val method = tx.paymentMethodId?.let { paymentMethodRepository.findById(it).orElse(null) }
        return toDto(tx, txType, account, category, method)
    }

    private fun validatePaymentMethod(paymentMethodId: Short?): PaymentMethodEntity? {
        if (paymentMethodId == null) return null
        val pm = paymentMethodRepository.findById(paymentMethodId).orElseThrow {
            ResourceNotFoundException("Método de pago no encontrado")
        }
        if (!pm.active) {
            throw BusinessRuleException("El método de pago seleccionado no está activo")
        }
        return pm
    }

    private fun toDto(
        tx: TransactionEntity,
        txType: TransactionTypeEntity?,
        account: AccountEntity?,
        category: CategoryEntity?,
        paymentMethod: PaymentMethodEntity?
    ): TransactionDto = TransactionDto(
        id = requireNotNull(tx.id),
        referenceCode = tx.referenceCode,
        typeCode = txType?.code ?: TransactionTypeCode.EXPENSE,
        typeName = txType?.name ?: "Movimiento",
        balanceSign = txType?.balanceSign?.toInt() ?: -1,
        accountId = tx.accountId,
        accountName = account?.name ?: "Cuenta",
        categoryId = tx.categoryId,
        categoryName = category?.name,
        categoryColorHex = category?.colorHex,
        categoryIconName = category?.iconName,
        paymentMethodId = tx.paymentMethodId,
        paymentMethodName = paymentMethod?.name,
        transferId = tx.transferId,
        originalTransactionId = tx.originalTransactionId,
        amount = tx.amount,
        currency = tx.currency,
        exchangeRateToBase = tx.exchangeRateToBase,
        baseAmount = tx.baseAmount,
        description = tx.description,
        sourceOrMerchant = tx.sourceOrMerchant,
        notes = tx.notes,
        hasReceipt = !tx.receiptUrl.isNullOrBlank(),
        transactionDate = tx.transactionDate,
        status = tx.status,
        voidedAt = tx.voidedAt,
        voidReason = tx.voidReason,
        createdAt = tx.createdAt
    )
}
