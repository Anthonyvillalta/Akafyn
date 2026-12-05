package com.finanza.notification.controller

import com.finanza.common.response.ApiResponse
import com.finanza.common.response.PageResponse
import com.finanza.notification.dto.AlertCheckResultDto
import com.finanza.notification.dto.NotificationDto
import com.finanza.notification.dto.NotificationPreferenceDto
import com.finanza.notification.dto.UnreadCountDto
import com.finanza.notification.dto.UpdateNotificationPreferencesRequest
import com.finanza.notification.service.AlertEvaluationService
import com.finanza.notification.service.NotificationService
import com.finanza.recurring.service.RecurringAutoExecutionService
import com.finanza.security.SecurityUtils
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "Bandeja de alertas financieras y preferencias")
class NotificationController(
    private val notificationService: NotificationService,
    private val alertEvaluationService: AlertEvaluationService,
    private val recurringAutoExecutionService: RecurringAutoExecutionService
) {

    @GetMapping
    @Operation(summary = "Listar notificaciones del usuario")
    fun listNotifications(
        @RequestParam(defaultValue = "false") unreadOnly: Boolean,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ApiResponse<PageResponse<NotificationDto>> = ApiResponse.ok(
        notificationService.listNotifications(SecurityUtils.currentUserId(), unreadOnly, page, size),
        "Notificaciones obtenidas"
    )

    @GetMapping("/unread-count")
    @Operation(summary = "Consultar cantidad de notificaciones sin leer")
    fun getUnreadCount(): ApiResponse<UnreadCountDto> =
        ApiResponse.ok(notificationService.countUnread(SecurityUtils.currentUserId()), "Contador obtenido")

    @PatchMapping("/{id}/read")
    @Operation(summary = "Marcar una notificación como leída")
    fun markAsRead(@PathVariable id: Long): ApiResponse<NotificationDto> =
        ApiResponse.ok(notificationService.markAsRead(SecurityUtils.currentUserId(), id), "Notificación leída")

    @PatchMapping("/read-all")
    @Operation(summary = "Marcar todas las notificaciones como leídas")
    fun markAllAsRead(): ApiResponse<Map<String, Int>> {
        val count = notificationService.markAllAsRead(SecurityUtils.currentUserId())
        return ApiResponse.ok(mapOf("updatedCount" to count), "Notificaciones marcadas como leídas")
    }

    @GetMapping("/preferences")
    @Operation(summary = "Consultar preferencias de notificación")
    fun getPreferences(): ApiResponse<NotificationPreferenceDto> =
        ApiResponse.ok(notificationService.getPreferences(SecurityUtils.currentUserId()), "Preferencias obtenidas")

    @PutMapping("/preferences")
    @Operation(summary = "Actualizar preferencias de notificación")
    fun updatePreferences(
        @Valid @RequestBody request: UpdateNotificationPreferencesRequest
    ): ApiResponse<NotificationPreferenceDto> = ApiResponse.ok(
        notificationService.updatePreferences(SecurityUtils.currentUserId(), request),
        "Preferencias actualizadas correctamente"
    )

    @PostMapping("/check-alerts")
    @Operation(summary = "Evaluar pagos próximos y saldo negativo para el usuario actual")
    fun checkAlertsNow(): ApiResponse<AlertCheckResultDto> {
        val userId = SecurityUtils.currentUserId()
        recurringAutoExecutionService.processDueForUser(userId)
        return ApiResponse.ok(
            alertEvaluationService.evaluateForUser(userId),
            "Alertas verificadas correctamente"
        )
    }
}
