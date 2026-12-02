package com.finanza.common.idempotency

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "claves_idempotencia")
class IdempotencyEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id", nullable = false)
    val userId: Long,

    @Column(name = "clave_idempotencia", nullable = false, length = 100)
    val idempotencyKey: String,

    @Column(name = "ruta_endpoint", nullable = false, length = 120)
    val endpoint: String,

    @Column(name = "hash_solicitud", nullable = false, columnDefinition = "CHAR(64)")
    val requestHash: String,

    @Column(name = "estado_respuesta", nullable = false)
    val responseStatus: Int,

    @Column(name = "cuerpo_respuesta", nullable = false, columnDefinition = "MEDIUMTEXT")
    val responseBody: String,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "expira_en", nullable = false, columnDefinition = "DATETIME(6)")
    val expiresAt: Instant
)
