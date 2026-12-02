package com.finanza.user.controller

import com.finanza.common.response.ApiResponse
import com.finanza.security.SecurityUtils
import com.finanza.user.dto.ChangePasswordRequest
import com.finanza.user.dto.UpdateProfileRequest
import com.finanza.user.dto.UserProfileDto
import com.finanza.user.service.UserService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Perfil y configuración personal del usuario autenticado")
class UserController(
    private val userService: UserService
) {

    @GetMapping("/me")
    @Operation(summary = "Consultar perfil del usuario autenticado")
    fun getProfile(): ApiResponse<UserProfileDto> =
        ApiResponse.ok(userService.getProfile(SecurityUtils.currentUserId()), "Perfil obtenido")

    @PutMapping("/me")
    @Operation(summary = "Actualizar perfil y preferencias del usuario")
    fun updateProfile(
        @Valid @RequestBody request: UpdateProfileRequest,
        httpRequest: HttpServletRequest
    ): ApiResponse<UserProfileDto> {
        val updated = userService.updateProfile(
            userId = SecurityUtils.currentUserId(),
            request = request,
            ipAddress = extractIp(httpRequest),
            userAgent = httpRequest.getHeader("User-Agent")
        )
        return ApiResponse.ok(updated, "Perfil actualizado correctamente")
    }

    @PutMapping("/me/password")
    @Operation(summary = "Cambiar contraseña verificando la actual")
    fun changePassword(
        @Valid @RequestBody request: ChangePasswordRequest,
        httpRequest: HttpServletRequest
    ): ApiResponse<Unit> {
        userService.changePassword(
            userId = SecurityUtils.currentUserId(),
            request = request,
            ipAddress = extractIp(httpRequest),
            userAgent = httpRequest.getHeader("User-Agent")
        )
        return ApiResponse.okMessage("Contraseña actualizada correctamente. Por seguridad, inicia sesión nuevamente.")
    }

    private fun extractIp(request: HttpServletRequest): String? {
        val forwarded = request.getHeader("X-Forwarded-For")
        return if (!forwarded.isNullOrBlank()) forwarded.split(",").first().trim() else request.remoteAddr
    }
}
