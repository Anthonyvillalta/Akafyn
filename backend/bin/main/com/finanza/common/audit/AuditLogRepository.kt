package com.finanza.common.audit

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository

interface AuditLogRepository : JpaRepository<AuditLogEntity, Long> {
    fun findByUserIdOrderByCreatedAtDesc(userId: Long, pageable: Pageable): Page<AuditLogEntity>
    fun findByEntityNameAndEntityIdOrderByCreatedAtDesc(entityName: String, entityId: Long): List<AuditLogEntity>
}
