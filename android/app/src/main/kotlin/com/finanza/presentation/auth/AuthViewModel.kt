package com.finanza.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.ValidationUtils
import com.finanza.domain.usecase.auth.ForgotPasswordUseCase
import com.finanza.domain.usecase.auth.LoginUseCase
import com.finanza.domain.usecase.auth.RegisterUseCase
import com.finanza.domain.usecase.auth.ResetPasswordUseCase
import com.finanza.domain.usecase.auth.VerifyResetCodeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val fullName: String = "",
    val phone: String = "",
    val selectedCurrency: String = "PEN",
    val otpCode: String = "",
    val newPassword: String = "",
    val isCodeVerified: Boolean = false,
    val isLoading: Boolean = false,
    val generalError: String? = null,
    val fieldErrors: Map<String, String> = emptyMap()
)

sealed interface AuthEffect {
    data object Authenticated : AuthEffect
    data class ResetCodeSent(val email: String) : AuthEffect
    data class ShowMessage(val message: String) : AuthEffect
    data object PasswordResetSuccess : AuthEffect
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
    private val forgotPasswordUseCase: ForgotPasswordUseCase,
    private val verifyResetCodeUseCase: VerifyResetCodeUseCase,
    private val resetPasswordUseCase: ResetPasswordUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<AuthEffect>()
    val effects: SharedFlow<AuthEffect> = _effects.asSharedFlow()

    fun onEmailChanged(value: String) {
        _uiState.update { state ->
            val err = if (value.isNotBlank()) ValidationUtils.validateEmail(value) else null
            val updatedFields = state.fieldErrors.toMutableMap().apply {
                if (err == null) remove("email") else put("email", err)
            }
            state.copy(email = value, generalError = null, fieldErrors = updatedFields)
        }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { state ->
            val updatedFields = state.fieldErrors.toMutableMap().apply { remove("password") }
            state.copy(password = value, generalError = null, fieldErrors = updatedFields)
        }
    }

    fun onFullNameChanged(value: String) {
        _uiState.update { state ->
            val err = if (value.isNotBlank()) ValidationUtils.validateFullName(value) else null
            val updatedFields = state.fieldErrors.toMutableMap().apply {
                if (err == null) remove("fullName") else put("fullName", err)
            }
            state.copy(fullName = value, generalError = null, fieldErrors = updatedFields)
        }
    }

    fun onPhoneChanged(value: String) {
        _uiState.update { it.copy(phone = value, generalError = null) }
    }

    fun onCurrencyChanged(currency: String) {
        _uiState.update { it.copy(selectedCurrency = currency) }
    }

    fun onOtpCodeChanged(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(6)
        _uiState.update { state ->
            val updatedFields = state.fieldErrors.toMutableMap().apply { remove("code") }
            state.copy(otpCode = digitsOnly, generalError = null, fieldErrors = updatedFields)
        }
    }

    fun onNewPasswordChanged(value: String) {
        _uiState.update { state ->
            val err = if (value.isNotBlank()) ValidationUtils.validatePassword(value) else null
            val updatedFields = state.fieldErrors.toMutableMap().apply {
                if (err == null) remove("newPassword") else put("newPassword", err)
            }
            state.copy(newPassword = value, generalError = null, fieldErrors = updatedFields)
        }
    }

    fun clearErrors() {
        _uiState.update { it.copy(generalError = null, fieldErrors = emptyMap()) }
    }

    fun setResetEmail(email: String) {
        _uiState.update { it.copy(email = email, otpCode = "", newPassword = "", isCodeVerified = false, generalError = null, fieldErrors = emptyMap()) }
    }

    fun login() {
        val state = _uiState.value
        if (state.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null, fieldErrors = emptyMap()) }
            when (val res = loginUseCase(state.email, state.password)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, password = "") }
                    _effects.emit(AuthEffect.Authenticated)
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = if (res.fieldErrors.isEmpty()) res.message else null,
                            fieldErrors = res.fieldErrors
                        )
                    }
                }
            }
        }
    }

    fun register() {
        val state = _uiState.value
        if (state.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null, fieldErrors = emptyMap()) }
            val res = registerUseCase(
                email = state.email,
                password = state.password,
                fullName = state.fullName,
                phone = state.phone,
                defaultCurrency = state.selectedCurrency
            )
            when (res) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, password = "") }
                    _effects.emit(AuthEffect.Authenticated)
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = if (res.fieldErrors.isEmpty()) res.message else null,
                            fieldErrors = res.fieldErrors
                        )
                    }
                }
            }
        }
    }

    fun requestResetCode() {
        val state = _uiState.value
        if (state.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null, fieldErrors = emptyMap()) }
            when (val res = forgotPasswordUseCase(state.email)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _effects.emit(AuthEffect.ResetCodeSent(state.email.trim()))
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = if (res.fieldErrors.isEmpty()) res.message else null,
                            fieldErrors = res.fieldErrors
                        )
                    }
                }
            }
        }
    }

    fun verifyOtpAndProceed() {
        val state = _uiState.value
        if (state.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null, fieldErrors = emptyMap()) }
            when (val res = verifyResetCodeUseCase(state.email, state.otpCode)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, isCodeVerified = true) }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = if (res.fieldErrors.isEmpty()) res.message else null,
                            fieldErrors = res.fieldErrors
                        )
                    }
                }
            }
        }
    }

    fun confirmResetPassword() {
        val state = _uiState.value
        if (state.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null, fieldErrors = emptyMap()) }
            when (val res = resetPasswordUseCase(state.email, state.otpCode, state.newPassword)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, password = "", newPassword = "", otpCode = "") }
                    _effects.emit(AuthEffect.ShowMessage("Contraseña restablecida. Inicia sesión."))
                    _effects.emit(AuthEffect.PasswordResetSuccess)
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = if (res.fieldErrors.isEmpty()) res.message else null,
                            fieldErrors = res.fieldErrors
                        )
                    }
                }
            }
        }
    }
}
