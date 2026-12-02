package com.finanza.user.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

enum class UserStatus {
    ACTIVE,
    LOCKED,
    DISABLED
}

enum class ThemePreference {
    DARK,
    LIGHT
}

@Entity
@Table(name = "usuarios")
class UserEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "correo_electronico", nullable = false, unique = true, length = 180)
    var email: String,

    @Column(name = "hash_contrasena", nullable = false, length = 120)
    var passwordHash: String,

    @Column(name = "nombre_completo", nullable = false, length = 120)
    var fullName: String,

    @Column(name = "telefono", length = 30)
    var phone: String? = null,

    @Column(name = "url_avatar", length = 500)
    var avatarUrl: String? = null,

    @Column(name = "moneda_predeterminada", nullable = false, columnDefinition = "CHAR(3)")
    var defaultCurrency: String = "PEN",

    @Column(name = "zona_horaria", nullable = false, length = 60)
    var timezone: String = "America/Lima",

    @Enumerated(EnumType.STRING)
    @Column(name = "preferencia_tema", nullable = false, length = 10)
    var themePreference: ThemePreference = ThemePreference.DARK,

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    var status: UserStatus = UserStatus.ACTIVE,

    @Column(name = "intentos_fallidos_acceso", nullable = false)
    var failedLoginAttempts: Int = 0,

    @Column(name = "bloqueado_hasta", columnDefinition = "DATETIME(6)")
    var lockedUntil: Instant? = null,

    @Column(name = "ultimo_acceso_en", columnDefinition = "DATETIME(6)")
    var lastLoginAt: Instant? = null,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
)
