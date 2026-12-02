package com.finanza.domain.usecase

import com.finanza.core.common.AppResult
import com.finanza.core.datastore.AppThemeMode
import com.finanza.domain.model.AuthSession
import com.finanza.domain.model.AuthUser
import com.finanza.domain.repository.AuthRepository
import com.finanza.domain.usecase.auth.ForgotPasswordUseCase
import com.finanza.domain.usecase.auth.LoginUseCase
import com.finanza.domain.usecase.auth.RegisterUseCase
import com.finanza.domain.usecase.auth.ResetPasswordUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthUseCasesTest {

    private val authRepository: AuthRepository = mockk()
    private val loginUseCase = LoginUseCase(authRepository)
    private val registerUseCase = RegisterUseCase(authRepository)
    private val forgotPasswordUseCase = ForgotPasswordUseCase(authRepository)
    private val resetPasswordUseCase = ResetPasswordUseCase(authRepository)

    @Test
    fun `loginUseCase should validate email locally before calling repository`() = runTest {
        val result = loginUseCase("invalid-email", "Finanza1")
        assertTrue(result is AppResult.Error)
        assertTrue((result as AppResult.Error).fieldErrors.containsKey("email"))
        coVerify(exactly = 0) { authRepository.login(any(), any()) }
    }

    @Test
    fun `registerUseCase should delegate normalized data when valid`() = runTest {
        val session = AuthSession(
            accessToken = "at",
            refreshToken = "rt",
            expiresInSeconds = 900,
            user = AuthUser(1L, "ana@finanza.pe", "Ana Torres", "PEN", "America/Lima", AppThemeMode.DARK)
        )
        coEvery { authRepository.register("ana@finanza.pe", "Finanza123", "Ana Torres", null, "PEN") } returns
            AppResult.Success(session)

        val result = registerUseCase("  ana@finanza.pe ", "Finanza123", " Ana Torres ", "", "PEN")
        assertTrue(result is AppResult.Success)
        assertEquals("ana@finanza.pe", (result as AppResult.Success).data.user.email)
    }

    @Test
    fun `resetPasswordUseCase should reject invalid OTP or weak password`() = runTest {
        val otpErr = resetPasswordUseCase("ana@finanza.pe", "12a456", "Finanza123")
        assertTrue(otpErr is AppResult.Error)
        assertTrue((otpErr as AppResult.Error).fieldErrors.containsKey("code"))

        val pwdErr = resetPasswordUseCase("ana@finanza.pe", "123456", "weak")
        assertTrue(pwdErr is AppResult.Error)
        assertTrue((pwdErr as AppResult.Error).fieldErrors.containsKey("newPassword"))

        coEvery { authRepository.forgotPassword("ana@finanza.pe") } returns AppResult.Success(Unit)
        assertTrue(forgotPasswordUseCase("ana@finanza.pe") is AppResult.Success)
    }
}
