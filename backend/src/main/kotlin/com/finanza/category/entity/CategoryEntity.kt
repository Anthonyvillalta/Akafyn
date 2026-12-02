package com.finanza.category.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

enum class FlowType {
    INCOME,
    EXPENSE
}

@Entity
@Table(name = "categorias")
class CategoryEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "usuario_id")
    val userId: Long? = null,

    @Column(name = "nombre", nullable = false, length = 80)
    var name: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_flujo", nullable = false, length = 20)
    val flowType: FlowType,

    @Column(name = "nombre_icono", nullable = false, length = 50)
    var iconName: String = "category",

    @Column(name = "color_hex", nullable = false, columnDefinition = "CHAR(7)")
    var colorHex: String = "#FF6B00",

    @Column(name = "es_sistema", nullable = false)
    val isSystem: Boolean = false,

    @Column(name = "activo", nullable = false)
    var active: Boolean = true,

    @Column(name = "creado_en", nullable = false, columnDefinition = "DATETIME(6)")
    val createdAt: Instant = Instant.now(),

    @Column(name = "actualizado_en", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: Instant = Instant.now()
)
