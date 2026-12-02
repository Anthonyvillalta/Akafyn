package com.finanza.auth.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "tokens_actualizacion")
class RefreshTokenEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "dispositivo_id")
    val deviceId: Long? = null,

    @Column(name = "hash_token", nullable = false, unique = true, columnDefinition = "CHAR(64)")
    val tokenHash: String,

    @Column(name = "familia_id", nullable = false, columnDefinition = "CHAR(36)")
    val familyId: String,

    @Column(name = "expira_en", nullable = false, columnDefinition = "DATETIME(6)")
    val expiresAt: Instant,

    @Column(name = "revocado_en", columnDefinition = "DATETIME(6)")
    var revokedAt: Instant? = null,

    @Column(name = "motivo_revocacion", length = 80)
    var revocationReason: String? = null,

    @Column(name = "reemplazado_por_hash", columnDefinition = "CHAR(64)")
    var replacedByHash: String? = null,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now()
)
