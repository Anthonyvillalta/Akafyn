package com.finanza.common.audit

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant

@Entity
@Table(name = "registros_auditoria")
class AuditLogEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id")
    val userId: Long? = null,

    @Column(name = "nombre_entidad", nullable = false, length = 60)
    val entityName: String,

    @Column(name = "entidad_id", nullable = false)
    val entityId: Long,

    @Column(name = "accion", nullable = false, length = 40)
    val action: String,

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "valores_anteriores", columnDefinition = "JSON")
    val oldValues: String? = null,

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "valores_nuevos", columnDefinition = "JSON")
    val newValues: String? = null,

    @Column(name = "direccion_ip", length = 45)
    val ipAddress: String? = null,

    @Column(name = "agente_usuario", length = 255)
    val userAgent: String? = null,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now()
)
