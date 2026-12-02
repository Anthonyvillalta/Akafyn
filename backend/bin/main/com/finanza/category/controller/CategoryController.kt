package com.finanza.category.controller

import com.finanza.category.dto.CategoryDto
import com.finanza.category.dto.CreateCategoryRequest
import com.finanza.category.dto.UpdateCategoryRequest
import com.finanza.category.entity.FlowType
import com.finanza.category.service.CategoryService
import com.finanza.common.response.ApiResponse
import com.finanza.security.SecurityUtils
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/categories")
@Tag(name = "Categories", description = "Administración de categorías de ingresos y gastos")
class CategoryController(
    private val categoryService: CategoryService
) {

    @GetMapping
    @Operation(summary = "Listar categorías disponibles (sistema + personalizadas)")
    fun listCategories(
        @RequestParam(required = false) flowType: FlowType?,
        @RequestParam(defaultValue = "false") includeInactive: Boolean
    ): ApiResponse<List<CategoryDto>> = ApiResponse.ok(
        categoryService.listCategories(SecurityUtils.currentUserId(), flowType, includeInactive),
        "Categorías obtenidas"
    )

    @PostMapping
    @Operation(summary = "Crear categoría personalizada")
    fun createCategory(
        @Valid @RequestBody request: CreateCategoryRequest
    ): ResponseEntity<ApiResponse<CategoryDto>> {
        val created = categoryService.createCategory(SecurityUtils.currentUserId(), request)
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(created, "Categoría creada correctamente"))
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar categoría personalizada")
    fun updateCategory(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateCategoryRequest
    ): ApiResponse<CategoryDto> = ApiResponse.ok(
        categoryService.updateCategory(SecurityUtils.currentUserId(), id, request),
        "Categoría actualizada correctamente"
    )

    @DeleteMapping("/{id}")
    @Operation(summary = "Desactivar categoría personalizada")
    fun deleteCategory(@PathVariable id: Long): ApiResponse<Unit> {
        categoryService.deactivateCategory(SecurityUtils.currentUserId(), id)
        return ApiResponse.okMessage("Categoría desactivada correctamente")
    }
}
