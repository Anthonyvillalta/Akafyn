package com.finanza.category.dto

import com.finanza.category.entity.FlowType
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class CategoryDto(
    val id: Long,
    val name: String,
    val flowType: FlowType,
    val iconName: String,
    val colorHex: String,
    val isSystem: Boolean,
    val active: Boolean
)

data class CreateCategoryRequest(
    @field:NotBlank(message = "El nombre de la categoría es obligatorio")
    @field:Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres")
    val name: String,

    @field:NotNull(message = "El tipo de flujo (INCOME/EXPENSE) es obligatorio")
    val flowType: FlowType,

    @field:Size(max = 50)
    val iconName: String = "category",

    @field:Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color HEX inválido")
    val colorHex: String = "#FF6B00"
)

data class UpdateCategoryRequest(
    @field:NotBlank(message = "El nombre de la categoría es obligatorio")
    @field:Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres")
    val name: String,

    @field:Size(max = 50)
    val iconName: String = "category",

    @field:Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color HEX inválido")
    val colorHex: String = "#FF6B00",

    val active: Boolean = true
)
