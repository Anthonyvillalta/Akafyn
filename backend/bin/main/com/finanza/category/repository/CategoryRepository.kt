package com.finanza.category.repository

import com.finanza.category.entity.CategoryEntity
import com.finanza.category.entity.FlowType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface CategoryRepository : JpaRepository<CategoryEntity, Long> {

    @Query(
        "SELECT c FROM CategoryEntity c " +
            "WHERE (c.userId IS NULL OR c.userId = :userId) " +
            "AND (:flowType IS NULL OR c.flowType = :flowType) " +
            "AND (:onlyActive = false OR c.active = true) " +
            "ORDER BY c.isSystem DESC, c.name ASC"
    )
    fun findAvailableForUser(userId: Long, flowType: FlowType?, onlyActive: Boolean = true): List<CategoryEntity>

    @Query("SELECT c FROM CategoryEntity c WHERE c.id = :id AND (c.userId IS NULL OR c.userId = :userId)")
    fun findAccessibleById(id: Long, userId: Long): CategoryEntity?

    fun findByIdAndUserId(id: Long, userId: Long): CategoryEntity?

    @Query(
        "SELECT COUNT(c) > 0 FROM CategoryEntity c " +
            "WHERE (c.userId IS NULL OR c.userId = :userId) AND c.flowType = :flowType AND LOWER(c.name) = LOWER(:name)"
    )
    fun existsInScope(userId: Long, flowType: FlowType, name: String): Boolean
}
