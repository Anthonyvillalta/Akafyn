package com.finanza.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.finanza.core.common.AppResult
import com.finanza.core.datastore.AppThemeMode
import com.finanza.core.designsystem.components.BottomNavSection
import com.finanza.core.designsystem.components.FinanzaBottomBar
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.AuthSession
import com.finanza.domain.model.AuthUser
import com.finanza.domain.model.UserSessionDevice
import com.finanza.domain.repository.AuthRepository
import com.finanza.domain.usecase.auth.ForgotPasswordUseCase
import com.finanza.domain.usecase.auth.LoginUseCase
import com.finanza.domain.usecase.auth.RegisterUseCase
import com.finanza.domain.usecase.auth.ResetPasswordUseCase
import com.finanza.domain.usecase.auth.VerifyResetCodeUseCase
import com.finanza.presentation.auth.AuthViewModel
import com.finanza.presentation.auth.LoginScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FinanzaUiSmokeTests {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun finanzaBottomBar_rendersFourSectionsAndQuickRegisterFab() {
        var selectedSection: BottomNavSection? = null
        var quickRegisterClicked = false

        composeRule.setContent {
            FinanzaTheme(darkTheme = false) {
                FinanzaBottomBar(
                    currentRoute = BottomNavSection.HOME.route,
                    onNavigate = { selectedSection = it },
                    onQuickRegisterClick = { quickRegisterClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Inicio").assertIsDisplayed()
        composeRule.onNodeWithText("Movimientos").assertIsDisplayed()
        composeRule.onNodeWithText("Productos").assertIsDisplayed()
        composeRule.onNodeWithText("Más").assertIsDisplayed()

        composeRule.onNodeWithText("Productos").performClick()
        assertEquals(BottomNavSection.PRODUCTS, selectedSection)

        composeRule.onNodeWithContentDescription("Registrar movimiento rápido").performClick()
        assertTrue(quickRegisterClicked)
    }

    @Test
    fun loginScreen_validatesEmailLocallyAndSubmitsCredentials() {
        var authenticated = false
        var goToRegister = false
        val fakeRepo = object : AuthRepository {
            override suspend fun login(email: String, password: String): AppResult<AuthSession> =
                AppResult.Success(
                    AuthSession(
                        accessToken = "jwt",
                        refreshToken = "rt",
                        expiresInSeconds = 900,
                        user = AuthUser(1L, email, "Anthony", "PEN", "America/Lima", AppThemeMode.DARK)
                    )
                )

            override suspend fun register(email: String, password: String, fullName: String, phone: String?, defaultCurrency: String): AppResult<AuthSession> =
                throw UnsupportedOperationException()

            override suspend fun logout(): AppResult<Unit> = AppResult.Success(Unit)
            override suspend fun logoutAll(): AppResult<Unit> = AppResult.Success(Unit)
            override suspend fun forgotPassword(email: String): AppResult<Unit> = AppResult.Success(Unit)
            override suspend fun verifyResetCode(email: String, code: String): AppResult<Unit> = AppResult.Success(Unit)
            override suspend fun resetPassword(email: String, code: String, newPassword: String): AppResult<Unit> = AppResult.Success(Unit)
            override suspend fun getActiveSessions(): AppResult<List<UserSessionDevice>> = AppResult.Success(emptyList())
            override suspend fun revokeSession(deviceId: Long): AppResult<Unit> = AppResult.Success(Unit)
        }

        val vm = AuthViewModel(
            loginUseCase = LoginUseCase(fakeRepo),
            registerUseCase = RegisterUseCase(fakeRepo),
            forgotPasswordUseCase = ForgotPasswordUseCase(fakeRepo),
            verifyResetCodeUseCase = VerifyResetCodeUseCase(fakeRepo),
            resetPasswordUseCase = ResetPasswordUseCase(fakeRepo)
        )

        composeRule.setContent {
            FinanzaTheme(darkTheme = false) {
                LoginScreen(
                    onAuthenticated = { authenticated = true },
                    onNavigateToRegister = { goToRegister = true },
                    onNavigateToForgotPassword = {},
                    onShowMessage = {},
                    viewModel = vm
                )
            }
        }

        composeRule.onNodeWithText("Bienvenido de vuelta").assertIsDisplayed()
        composeRule.onNodeWithText("Correo electrónico").performTextInput("usuario@finanza.pe")
        composeRule.onNodeWithText("Contraseña").performTextInput("FinanzaPass1")
        composeRule.onNodeWithText("Iniciar sesión").performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) { authenticated }
        assertTrue(authenticated)

        composeRule.onNodeWithText("Crear cuenta en FINANZA").performClick()
        assertTrue(goToRegister)
    }
}
