package com.finanza.notification.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

enum class NotificationType {
    BUDGET_50,
    BUDGET_80,
    BUDGET_100,
    BUDGET_EXCEEDED,
    SAVINGS_MILESTONE,
    SAVINGS_COMPLETED,
    RECURRING_UPCOMING,
    RECURRING_EXECUTED,
    RECURRING_FAILED,
    PAYMENT_UPCOMING,
    NEGATIVE_BALANCE,
    FINANCIAL_SUMMARY,
    SECURITY_ALERT,
    SYSTEM
}

@Entity
@Table(name = "preferencias_notificacion")
class NotificationPreferenceEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false, unique = true)
    val userId: Long,

    @Column(name = "alertas_presupuesto_activas", nullable = false)
    var budgetAlertsEnabled: Boolean = true,

    @Column(name = "alertas_ahorro_activas", nullable = false)
    var savingsAlertsEnabled: Boolean = true,

    @Column(name = "alertas_saldo_negativo_activas", nullable = false)
    var negativeBalanceAlertsEnabled: Boolean = true,

    @Column(name = "recordatorios_recurrentes_activos", nullable = false)
    var recurringRemindersEnabled: Boolean = true,

    @Column(name = "alertas_creditos_activas", nullable = false)
    var creditPaymentAlertsEnabled: Boolean = true,

    @Column(name = "resumen_semanal_activo", nullable = false)
    var weeklySummaryEnabled: Boolean = true,

    @Column(name = "resumen_mensual_activo", nullable = false)
    var monthlySummaryEnabled: Boolean = true,

    @Column(name = "notificaciones_correo_activas", nullable = false)
    var emailNotificationsEnabled: Boolean = true,

    @Column(name = "notificaciones_push_activas", nullable = false)
    var pushNotificationsEnabled: Boolean = true,

    @Column(name = "dias_aviso_recurrente", nullable = false)
    var recurringReminderDaysBefore: Int = 1,

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
)

@Entity
@Table(name = "notificaciones")
class NotificationEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_notificacion", nullable = false, length = 40)
    val notificationType: NotificationType,

    @Column(name = "titulo", nullable = false, length = 140)
    val title: String,

    @Column(name = "cuerpo", nullable = false, columnDefinition = "TEXT")
    val body: String,

    @Column(name = "entidad_referencia", length = 50)
    val referenceEntity: String? = null,

    @Column(name = "referencia_id")
    val referenceId: Long? = null,

    @Column(name = "leida", nullable = false)
    var isRead: Boolean = false,

    @Column(name = "leida_en", columnDefinition = "DATETIME(6)")
    var readAt: Instant? = null,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now()
)
