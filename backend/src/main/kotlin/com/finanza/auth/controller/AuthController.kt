package com.finanza.auth.controller

import com.finanza.auth.dto.AuthResponse
import com.finanza.auth.dto.ForgotPasswordRequest
import com.finanza.auth.dto.LoginRequest
import com.finanza.auth.dto.LogoutRequest
import com.finanza.auth.dto.RefreshTokenRequest
import com.finanza.auth.dto.RegisterRequest
import com.finanza.auth.dto.ResetPasswordRequest
import com.finanza.auth.dto.UserSessionDto
import com.finanza.auth.dto.VerifyResetCodeRequest
import com.finanza.auth.service.AuthService
import com.finanza.auth.service.PasswordResetService
import com.finanza.common.response.ApiResponse
import com.finanza.security.SecurityUtils
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Registro, login JWT, rotación de sesiones, dispositivos y recuperación")
class AuthController(
    private val authService: AuthService,
    private val passwordResetService: PasswordResetService
) {

    @PostMapping("/register")
    @Operation(summary = "Registrar nuevo usuario")
    fun register(
        @Valid @RequestBody request: RegisterRequest,
        @RequestHeader(value = "X-Device-Id", required = false) headerDeviceId: String?,
        httpRequest: HttpServletRequest
    ): ResponseEntity<ApiResponse<AuthResponse>> {
        val enriched = if (request.deviceId.isNullOrBlank() && !headerDeviceId.isNullOrBlank()) {
            request.copy(deviceId = headerDeviceId)
        } else {
            request
        }
        val response = authService.register(enriched, extractIp(httpRequest), httpRequest.getHeader("User-Agent"))
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(response, "Usuario registrado correctamente"))
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión y emitir Access + Refresh Token")
    fun login(
        @Valid @RequestBody request: LoginRequest,
        @RequestHeader(value = "X-Device-Id", required = false) headerDeviceId: String?,
        httpRequest: HttpServletRequest
    ): ApiResponse<AuthResponse> {
        val enriched = if (request.deviceId.isNullOrBlank() && !headerDeviceId.isNullOrBlank()) {
            request.copy(deviceId = headerDeviceId)
        } else {
            request
        }
        val response = authService.login(enriched, extractIp(httpRequest), httpRequest.getHeader("User-Agent"))
        return ApiResponse.ok(response, "Inicio de sesión exitoso")
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotar Refresh Token y obtener nuevo Access Token")
    fun refresh(
        @Valid @RequestBody request: RefreshTokenRequest,
        httpRequest: HttpServletRequest
    ): ApiResponse<AuthResponse> {
        val response = authService.refresh(request, extractIp(httpRequest), httpRequest.getHeader("User-Agent"))
        return ApiResponse.ok(response, "Sesión renovada correctamente")
    }

    @PostMapping("/logout")
    @Operation(summary = "Cerrar sesión actual")
    fun logout(
        @RequestBody(required = false) request: LogoutRequest?,
        httpRequest: HttpServletRequest
    ): ApiResponse<Unit> {
        authService.logout(
            userId = SecurityUtils.currentUserId(),
            refreshToken = request?.refreshToken,
            deviceId = SecurityUtils.currentDeviceId(),
            ipAddress = extractIp(httpRequest),
            userAgent = httpRequest.getHeader("User-Agent")
        )
        return ApiResponse.okMessage("Sesión cerrada correctamente")
    }

    @PostMapping("/logout-all")
    @Operation(summary = "Cerrar todas las sesiones activas del usuario")
    fun logoutAll(httpRequest: HttpServletRequest): ApiResponse<Unit> {
        authService.logoutAll(
            userId = SecurityUtils.currentUserId(),
            ipAddress = extractIp(httpRequest),
            userAgent = httpRequest.getHeader("User-Agent")
        )
        return ApiResponse.okMessage("Todas las sesiones han sido cerradas")
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Solicitar código de recuperación de contraseña por correo")
    fun forgotPassword(
        @Valid @RequestBody request: ForgotPasswordRequest,
        httpRequest: HttpServletRequest
    ): ApiResponse<Unit> {
        passwordResetService.requestPasswordReset(
            email = request.email,
            ipAddress = extractIp(httpRequest),
            userAgent = httpRequest.getHeader("User-Agent")
        )
        return ApiResponse.okMessage(
            "Si el correo está registrado, recibirás un código de verificación en los próximos minutos"
        )
    }

    @PostMapping("/verify-reset-code")
    @Operation(summary = "Validar código de recuperación sin consumirlo")
    fun verifyResetCode(@Valid @RequestBody request: VerifyResetCodeRequest): ApiResponse<Unit> {
        passwordResetService.verifyCode(request.email, request.code)
        return ApiResponse.okMessage("Código verificado correctamente")
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Restablecer contraseña mediante código OTP")
    fun resetPassword(
        @Valid @RequestBody request: ResetPasswordRequest,
        httpRequest: HttpServletRequest
    ): ApiResponse<Unit> {
        passwordResetService.resetPassword(
            email = request.email,
            code = request.code,
            newPassword = request.newPassword,
            ipAddress = extractIp(httpRequest),
            userAgent = httpRequest.getHeader("User-Agent")
        )
        return ApiResponse.okMessage("Contraseña restablecida correctamente")
    }

    @GetMapping("/sessions")
    @Operation(summary = "Listar dispositivos y sesiones activas")
    fun listSessions(): ApiResponse<List<UserSessionDto>> {
        val sessions = authService.listSessions(
            userId = SecurityUtils.currentUserId(),
            currentDeviceId = SecurityUtils.currentDeviceId()
        )
        return ApiResponse.ok(sessions, "Sesiones activas obtenidas")
    }

    @DeleteMapping("/sessions/{deviceId}")
    @Operation(summary = "Revocar la sesión de un dispositivo específico")
    fun revokeSession(
        @PathVariable deviceId: Long,
        httpRequest: HttpServletRequest
    ): ApiResponse<Unit> {
        authService.revokeSession(
            userId = SecurityUtils.currentUserId(),
            deviceId = deviceId,
            ipAddress = extractIp(httpRequest),
            userAgent = httpRequest.getHeader("User-Agent")
        )
        return ApiResponse.okMessage("Sesión del dispositivo revocada")
    }

    private fun extractIp(request: HttpServletRequest): String? {
        val forwarded = request.getHeader("X-Forwarded-For")
        return if (!forwarded.isNullOrBlank()) {
            forwarded.split(",").first().trim()
        } else {
            request.remoteAddr
        }
    }
}
