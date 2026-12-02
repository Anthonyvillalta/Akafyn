package com.finanza.domain.usecase

import com.finanza.core.common.AppResult
import com.finanza.domain.model.Account
import com.finanza.domain.model.SavingsGoal
import com.finanza.domain.model.TransactionItem
import com.finanza.domain.model.TransferItem
import com.finanza.domain.repository.CategoryRepository
import com.finanza.domain.repository.SavingsRepository
import com.finanza.domain.repository.TransactionRepository
import com.finanza.domain.repository.TransferRepository
import com.finanza.domain.usecase.financial.CreateTransactionUseCase
import com.finanza.domain.usecase.financial.ManageSavingsUseCase
import com.finanza.domain.usecase.financial.ManageTransfersUseCase
import com.finanza.domain.usecase.financial.VoidTransactionUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class FinancialUseCasesTest {

    private val transactionRepository: TransactionRepository = mockk()
    private val transferRepository: TransferRepository = mockk()
    private val categoryRepository: CategoryRepository = mockk()
    private val savingsRepository: SavingsRepository = mockk()

    private val createTransactionUseCase = CreateTransactionUseCase(transactionRepository)
    private val voidTransactionUseCase = VoidTransactionUseCase(transactionRepository)
    private val manageTransfersUseCase = ManageTransfersUseCase(transferRepository, categoryRepository)
    private val manageSavingsUseCase = ManageSavingsUseCase(savingsRepository)

    @Test
    fun `createTransactionUseCase should validate missing account, category, invalid amount and short description`() = runTest {
        val noAccount = createTransactionUseCase("EXPENSE", null, 1L, null, "25.50", "Almuerzo", null, null, null)
        assertTrue(noAccount is AppResult.Error)

        val noCategory = createTransactionUseCase("EXPENSE", 1L, null, null, "25.50", "Almuerzo", null, null, null)
        assertTrue(noCategory is AppResult.Error)

        val badAmount = createTransactionUseCase("EXPENSE", 1L, 2L, null, "0.00", "Almuerzo", null, null, null)
        assertTrue(badAmount is AppResult.Error)

        val shortDesc = createTransactionUseCase("EXPENSE", 1L, 2L, null, "25.50", "A", null, null, null)
        assertTrue(shortDesc is AppResult.Error)

        coVerify(exactly = 0) { transactionRepository.createTransaction(any(), any(), any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `createTransactionUseCase should parse decimal comma and delegate when valid`() = runTest {
        val sampleTx = TransactionItem(
            id = 10L,
            referenceCode = "TX-10",
            typeCode = "EXPENSE",
            typeName = "Gasto",
            balanceSign = -1,
            accountId = 1L,
            accountName = "BCP Ahorros",
            categoryId = 2L,
            categoryName = "Alimentación",
            categoryColorHex = "#FF6B00",
            paymentMethodId = 1,
            paymentMethodName = "Yape",
            transferId = null,
            amount = BigDecimal("48.50"),
            currency = "PEN",
            baseAmount = BigDecimal("48.50"),
            description = "Almuerzo ejecutivo",
            sourceOrMerchant = "Restaurante Lima",
            notes = null,
            hasReceipt = false,
            transactionDate = "2026-11-17T13:00:00Z",
            status = "CONFIRMED",
            voidReason = null
        )
        coEvery {
            transactionRepository.createTransaction(
                kind = "EXPENSE",
                accountId = 1L,
                categoryId = 2L,
                paymentMethodId = 1,
                amount = BigDecimal("48.50"),
                description = "Almuerzo ejecutivo",
                sourceOrMerchant = "Restaurante Lima",
                notes = null,
                transactionDateIso = null
            )
        } returns AppResult.Success(sampleTx)

        val result = createTransactionUseCase(
            kind = "EXPENSE",
            accountId = 1L,
            categoryId = 2L,
            paymentMethodId = 1,
            rawAmount = " 48,50 ",
            description = "  Almuerzo ejecutivo ",
            sourceOrMerchant = " Restaurante Lima ",
            notes = " ",
            receiptUri = null
        )
        assertTrue(result is AppResult.Success)
        assertEquals(BigDecimal("48.50"), (result as AppResult.Success).data.amount)
    }

    @Test
    fun `manageTransfersUseCase should reject self-transfer before network call`() = runTest {
        val result = manageTransfersUseCase.execute(
            sourceAccountId = 5L,
            destinationAccountId = 5L,
            rawAmount = "100.00",
            rawExchangeRate = null,
            description = "Prueba"
        )
        assertTrue(result is AppResult.Error)
        assertEquals("No puedes transferir hacia la misma cuenta", (result as AppResult.Error).message)
        coVerify(exactly = 0) { transferRepository.executeTransfer(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `manageTransfersUseCase should reject invalid exchange rate and allow valid cross-currency transfer`() = runTest {
        val badRate = manageTransfersUseCase.execute(1L, 2L, "100", "abc", null)
        assertTrue(badRate is AppResult.Error)

        val expectedTransfer = TransferItem(
            id = 99L,
            transferGroupId = "GRP-99",
            sourceAccountId = 1L,
            sourceAccountName = "BCP Soles",
            destinationAccountId = 2L,
            destinationAccountName = "BBVA Dólares",
            sourceAmount = BigDecimal("375.00"),
            sourceCurrency = "PEN",
            destinationAmount = BigDecimal("100.00"),
            destinationCurrency = "USD",
            exchangeRate = BigDecimal("0.2667"),
            description = "Cambio a dólares",
            transferDate = "2026-11-17T14:00:00Z",
            status = "COMPLETED"
        )
        coEvery {
            transferRepository.executeTransfer(1L, 2L, BigDecimal("375.00"), BigDecimal("0.2667"), "Cambio a dólares")
        } returns AppResult.Success(expectedTransfer)

        val ok = manageTransfersUseCase.execute(1L, 2L, "375.00", "0.2667", "Cambio a dólares")
        assertTrue(ok is AppResult.Success)
        assertEquals("USD", (ok as AppResult.Success).data.destinationCurrency)
    }

    @Test
    fun `manageSavingsUseCase and voidTransactionUseCase should enforce positive amounts and void reason`() = runTest {
        val badContribution = manageSavingsUseCase.contribute(1L, 1L, "-20", null)
        assertTrue(badContribution is AppResult.Error)

        val badVoid = voidTransactionUseCase(10L, "ab")
        assertTrue(badVoid is AppResult.Error)

        val updatedGoal = SavingsGoal(
            id = 1L,
            name = "Fondo emergencia",
            linkedAccountId = 1L,
            linkedAccountName = "BCP Ahorros",
            targetAmount = BigDecimal("5000.00"),
            currentAmount = BigDecimal("1500.00"),
            remainingAmount = BigDecimal("3500.00"),
            progressPercentage = BigDecimal("30.00"),
            currency = "PEN",
            targetDate = "2027-06-01",
            colorHex = "#10B981",
            status = "ACTIVE"
        )
        coEvery { savingsRepository.contribute(1L, 1L, BigDecimal("500"), null) } returns AppResult.Success(updatedGoal)

        val ok = manageSavingsUseCase.contribute(1L, 1L, "500", "  ")
        assertTrue(ok is AppResult.Success)
        assertEquals(BigDecimal("1500.00"), (ok as AppResult.Success).data.currentAmount)
    }
}
