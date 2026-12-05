package com.finanza.controller

import com.finanza.account.controller.AccountController
import com.finanza.account.service.AccountService
import com.finanza.auth.repository.UserDeviceRepository
import com.finanza.budget.controller.BudgetController
import com.finanza.budget.service.BudgetService
import com.finanza.common.exception.GlobalExceptionHandler
import com.finanza.common.idempotency.IdempotencyService
import com.finanza.recurring.service.RecurringAutoExecutionService
import com.finanza.config.CorsConfig
import com.finanza.config.FinanzaProperties
import com.finanza.config.JacksonConfig
import com.finanza.config.SecurityConfig
import com.finanza.security.CustomUserDetailsService
import com.finanza.security.FinanzaSecurityHandlers
import com.finanza.security.JwtAuthenticationFilter
import com.finanza.security.JwtService
import com.finanza.security.RateLimitingFilter
import com.finanza.transaction.controller.TransactionController
import com.finanza.transaction.service.TransactionService
import com.finanza.transfer.controller.TransferController
import com.finanza.transfer.service.TransferService
import com.finanza.user.repository.UserRepository
import com.ninjasquad.springmockk.MockkBean
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@WebMvcTest(controllers = [AccountController::class, TransactionController::class, TransferController::class, BudgetController::class])
@ActiveProfiles("test")
@Import(
    SecurityConfig::class,
    CorsConfig::class,
    JacksonConfig::class,
    GlobalExceptionHandler::class,
    JwtService::class,
    JwtAuthenticationFilter::class,
    RateLimitingFilter::class,
    FinanzaSecurityHandlers::class,
    CustomUserDetailsService::class
)
@EnableConfigurationProperties(FinanzaProperties::class)
class FinancialControllersValidationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean private lateinit var accountService: AccountService
    @MockkBean private lateinit var transactionService: TransactionService
    @MockkBean private lateinit var transferService: TransferService
    @MockkBean private lateinit var budgetService: BudgetService
    @MockkBean private lateinit var idempotencyService: IdempotencyService
    @MockkBean private lateinit var recurringAutoExecutionService: RecurringAutoExecutionService
    @MockkBean private lateinit var userRepository: UserRepository
    @MockkBean private lateinit var userDeviceRepository: UserDeviceRepository

    @Test
    fun `all financial endpoints should deny unauthenticated requests`() {
        mockMvc.perform(get("/api/v1/accounts")).andExpect(status().isUnauthorized)
        mockMvc.perform(get("/api/v1/transactions")).andExpect(status().isUnauthorized)
        mockMvc.perform(get("/api/v1/transfers")).andExpect(status().isUnauthorized)
        mockMvc.perform(get("/api/v1/budgets")).andExpect(status().isUnauthorized)
    }

    @Test
    @WithMockUser
    fun `create transaction and account should enforce Jakarta Validation constraints`() {
        mockMvc.perform(
            post("/api/v1/transactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"EXPENSE","accountId":1,"categoryId":7,"amount":0,"description":"X"}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.error.fieldErrors.amount").exists())
            .andExpect(jsonPath("$.error.fieldErrors.description").exists())

        mockMvc.perform(
            post("/api/v1/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"A","accountType":"BANK","initialBalance":-5,"colorHex":"bad"}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error.fieldErrors.name").exists())
            .andExpect(jsonPath("$.error.fieldErrors.initialBalance").exists())
            .andExpect(jsonPath("$.error.fieldErrors.colorHex").exists())
    }
}
