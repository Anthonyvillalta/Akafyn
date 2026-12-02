package com.finanza.domain.usecase.auth

import com.finanza.core.common.AppResult
import com.finanza.core.common.ValidationUtils
import com.finanza.domain.model.AuthSession
import com.finanza.domain.repository.AuthRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): AppResult<AuthSession> {
        ValidationUtils.validateEmail(email)?.let { return AppResult.Error(it, fieldErrors = mapOf("email" to it)) }
        ValidationUtils.validateNonEmptyPassword(password)?.let { return AppResult.Error(it, fieldErrors = mapOf("password" to it)) }
        return authRepository.login(email.trim(), password)
    }
}

class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        email: String,
        password: String,
        fullName: String,
        phone: String?,
        defaultCurrency: String = "PEN"
    ): AppResult<AuthSession> {
        ValidationUtils.validateFullName(fullName)?.let { return AppResult.Error(it, fieldErrors = mapOf("fullName" to it)) }
        ValidationUtils.validateEmail(email)?.let { return AppResult.Error(it, fieldErrors = mapOf("email" to it)) }
        ValidationUtils.validatePassword(password)?.let { return AppResult.Error(it, fieldErrors = mapOf("password" to it)) }
        return authRepository.register(email.trim(), password, fullName.trim(), phone?.trim()?.ifBlank { null }, defaultCurrency)
    }
}

class LogoutUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(allDevices: Boolean = false): AppResult<Unit> =
        if (allDevices) authRepository.logoutAll() else authRepository.logout()
}

class ForgotPasswordUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(email: String): AppResult<Unit> {
        ValidationUtils.validateEmail(email)?.let { return AppResult.Error(it, fieldErrors = mapOf("email" to it)) }
        return authRepository.forgotPassword(email.trim())
    }
}

class VerifyResetCodeUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(email: String, code: String): AppResult<Unit> {
        ValidationUtils.validateEmail(email)?.let { return AppResult.Error(it, fieldErrors = mapOf("email" to it)) }
        ValidationUtils.validateOtpCode(code)?.let { return AppResult.Error(it, fieldErrors = mapOf("code" to it)) }
        return authRepository.verifyResetCode(email.trim(), code.trim())
    }
}

class ResetPasswordUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(email: String, code: String, newPassword: String): AppResult<Unit> {
        ValidationUtils.validateEmail(email)?.let { return AppResult.Error(it, fieldErrors = mapOf("email" to it)) }
        ValidationUtils.validateOtpCode(code)?.let { return AppResult.Error(it, fieldErrors = mapOf("code" to it)) }
        ValidationUtils.validatePassword(newPassword)?.let { return AppResult.Error(it, fieldErrors = mapOf("newPassword" to it)) }
        return authRepository.resetPassword(email.trim(), code.trim(), newPassword)
    }
}
