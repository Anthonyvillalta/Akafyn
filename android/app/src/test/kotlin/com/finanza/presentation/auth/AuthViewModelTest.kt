package com.finanza.presentation.auth

import app.cash.turbine.test
import com.finanza.core.common.AppResult
import com.finanza.core.datastore.AppThemeMode
import com.finanza.domain.model.AuthSession
import com.finanza.domain.model.AuthUser
import com.finanza.domain.repository.AuthRepository
import com.finanza.domain.usecase.auth.ForgotPasswordUseCase
import com.finanza.domain.usecase.auth.LoginUseCase
import com.finanza.domain.usecase.auth.RegisterUseCase
import com.finanza.domain.usecase.auth.ResetPasswordUseCase
import com.finanza.domain.usecase.auth.VerifyResetCodeUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val authRepository: AuthRepository = mockk()
    private lateinit var viewModel: AuthViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = AuthViewModel(
            loginUseCase = LoginUseCase(authRepository),
            registerUseCase = RegisterUseCase(authRepository),
            forgotPasswordUseCase = ForgotPasswordUseCase(authRepository),
            verifyResetCodeUseCase = VerifyResetCodeUseCase(authRepository),
            resetPasswordUseCase = ResetPasswordUseCase(authRepository)
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `login success should emit Authenticated effect and clear password`() = runTest {
        val session = AuthSession(
            accessToken = "at",
            refreshToken = "rt",
            expiresInSeconds = 900,
            user = AuthUser(1L, "ana@finanza.pe", "Ana", "PEN", "America/Lima", AppThemeMode.DARK)
        )
        coEvery { authRepository.login("ana@finanza.pe", "Finanza123") } returns AppResult.Success(session)

        viewModel.onEmailChanged("ana@finanza.pe")
        viewModel.onPasswordChanged("Finanza123")

        viewModel.effects.test {
            viewModel.login()
            advanceUntilIdle()
            assertEquals(AuthEffect.Authenticated, awaitItem())
        }
        assertEquals("", viewModel.uiState.value.password)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `login error should expose message in uiState`() = runTest {
        coEvery { authRepository.login("ana@finanza.pe", "WrongPass1") } returns
            AppResult.Error("Correo o contraseña incorrectos", errorCode = "INVALID_CREDENTIALS")

        viewModel.onEmailChanged("ana@finanza.pe")
        viewModel.onPasswordChanged("WrongPass1")
        viewModel.login()
        advanceUntilIdle()

        assertEquals("Correo o contraseña incorrectos", viewModel.uiState.value.generalError)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `reset password flow should verify OTP and emit PasswordResetSuccess`() = runTest {
        coEvery { authRepository.verifyResetCode("ana@finanza.pe", "654321") } returns AppResult.Success(Unit)
        coEvery { authRepository.resetPassword("ana@finanza.pe", "654321", "NewPass123") } returns AppResult.Success(Unit)

        viewModel.setResetEmail("ana@finanza.pe")
        viewModel.onOtpCodeChanged("654321")
        viewModel.verifyOtpAndProceed()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isCodeVerified)

        viewModel.onNewPasswordChanged("NewPass123")
        viewModel.effects.test {
            viewModel.confirmResetPassword()
            advanceUntilIdle()
            assertTrue(awaitItem() is AuthEffect.ShowMessage)
            assertEquals(AuthEffect.PasswordResetSuccess, awaitItem())
        }
    }
}
