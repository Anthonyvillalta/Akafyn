package com.finanza.auth.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "codigos_recuperacion")
class PasswordResetCodeEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "hash_codigo", nullable = false, columnDefinition = "CHAR(64)")
    val codeHash: String,

    @Column(name = "expira_en", nullable = false, columnDefinition = "DATETIME(6)")
    val expiresAt: Instant,

    @Column(name = "intentos", nullable = false)
    var attempts: Int = 0,

    @Column(name = "usado_en", columnDefinition = "DATETIME(6)")
    var usedAt: Instant? = null,

    @Column(name = "revocado_en", columnDefinition = "DATETIME(6)")
    var revokedAt: Instant? = null,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now()
)
