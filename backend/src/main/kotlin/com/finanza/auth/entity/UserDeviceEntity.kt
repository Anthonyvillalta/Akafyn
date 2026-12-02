package com.finanza.auth.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "dispositivos_usuario")
class UserDeviceEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "identificador_dispositivo", nullable = false, length = 128)
    val deviceIdentifier: String,

    @Column(name = "nombre_dispositivo", nullable = false, length = 120)
    var deviceName: String,

    @Column(name = "plataforma", nullable = false, length = 30)
    var platform: String = "ANDROID",

    @Column(name = "version_app", length = 30)
    var appVersion: String? = null,

    @Column(name = "ultima_direccion_ip", length = 45)
    var lastIpAddress: String? = null,

    @Column(name = "ultima_actividad_en", nullable = false, columnDefinition = "DATETIME(6)")
    var lastSeenAt: Instant = Instant.now(),

    @Column(name = "confiable", nullable = false)
    var trusted: Boolean = true,

    @Column(name = "revocado_en", columnDefinition = "DATETIME(6)")
    var revokedAt: Instant? = null,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
)
