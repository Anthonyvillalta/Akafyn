package com.finanza.category.service

import com.finanza.category.dto.CategoryDto
import com.finanza.category.dto.CreateCategoryRequest
import com.finanza.category.dto.UpdateCategoryRequest
import com.finanza.category.entity.CategoryEntity
import com.finanza.category.entity.FlowType
import com.finanza.category.repository.CategoryRepository
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.DuplicateResourceException
import com.finanza.common.exception.ForbiddenResourceException
import com.finanza.common.exception.ResourceNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class CategoryService(
    private val categoryRepository: CategoryRepository,
    private val auditService: AuditService
) {

    @Transactional(readOnly = true)
    fun listCategories(userId: Long, flowType: FlowType?, includeInactive: Boolean): List<CategoryDto> =
        categoryRepository.findAvailableForUser(userId, flowType, onlyActive = !includeInactive)
            .map { it.toDto() }

    @Transactional
    fun createCategory(userId: Long, request: CreateCategoryRequest): CategoryDto {
        val cleanName = request.name.trim()
        if (categoryRepository.existsInScope(userId, request.flowType, cleanName)) {
            throw DuplicateResourceException(
                "Ya existe una categoría '$cleanName' para ${request.flowType.name}",
                fieldErrors = mapOf("name" to "Categoría duplicada")
            )
        }

        val now = Instant.now()
        val saved = categoryRepository.save(
            CategoryEntity(
                userId = userId,
                name = cleanName,
                flowType = request.flowType,
                iconName = request.iconName.trim().ifBlank { "category" },
                colorHex = request.colorHex.uppercase(),
                isSystem = false,
                active = true,
                createdAt = now,
                updatedAt = now
            )
        )

        auditService.record(
            userId = userId,
            entityName = "CATEGORY",
            entityId = requireNotNull(saved.id),
            action = "CATEGORY_CREATED",
            newValues = mapOf("name" to saved.name, "flowType" to saved.flowType.name)
        )

        return saved.toDto()
    }

    @Transactional
    fun updateCategory(userId: Long, categoryId: Long, request: UpdateCategoryRequest): CategoryDto {
        val category = categoryRepository.findAccessibleById(categoryId, userId)
            ?: throw ResourceNotFoundException("Categoría no encontrada")

        if (category.isSystem || category.userId != userId) {
            throw ForbiddenResourceException("No puedes modificar categorías predeterminadas del sistema")
        }

        val cleanName = request.name.trim()
        if (!cleanName.equals(category.name, ignoreCase = true) &&
            categoryRepository.existsInScope(userId, category.flowType, cleanName)
        ) {
            throw DuplicateResourceException("Ya existe una categoría con el nombre '$cleanName'")
        }

        category.name = cleanName
        category.iconName = request.iconName.trim().ifBlank { category.iconName }
        category.colorHex = request.colorHex.uppercase()
        category.active = request.active
        category.updatedAt = Instant.now()

        val saved = categoryRepository.save(category)
        auditService.record(
            userId = userId,
            entityName = "CATEGORY",
            entityId = categoryId,
            action = "CATEGORY_UPDATED",
            newValues = mapOf("name" to saved.name, "active" to saved.active)
        )
        return saved.toDto()
    }

    @Transactional
    fun deactivateCategory(userId: Long, categoryId: Long) {
        val category = categoryRepository.findAccessibleById(categoryId, userId)
            ?: throw ResourceNotFoundException("Categoría no encontrada")

        if (category.isSystem || category.userId != userId) {
            throw BusinessRuleException("Las categorías predeterminadas del sistema no se pueden eliminar")
        }

        category.active = false
        category.updatedAt = Instant.now()
        categoryRepository.save(category)
        auditService.record(
            userId = userId,
            entityName = "CATEGORY",
            entityId = categoryId,
            action = "CATEGORY_DEACTIVATED"
        )
    }

    @Transactional(readOnly = true)
    fun requireAccessibleForFlow(userId: Long, categoryId: Long, expectedFlowType: FlowType): CategoryEntity {
        val category = categoryRepository.findAccessibleById(categoryId, userId)
            ?: throw ResourceNotFoundException("Categoría no encontrada")
        if (!category.active) {
            throw BusinessRuleException("La categoría '${category.name}' está desactivada")
        }
        if (category.flowType != expectedFlowType) {
            throw BusinessRuleException(
                "La categoría '${category.name}' pertenece a ${category.flowType.name} y no aplica para ${expectedFlowType.name}"
            )
        }
        return category
    }

    private fun CategoryEntity.toDto(): CategoryDto = CategoryDto(
        id = requireNotNull(id),
        name = name,
        flowType = flowType,
        iconName = iconName,
        colorHex = colorHex,
        isSystem = isSystem,
        active = active
    )
}
