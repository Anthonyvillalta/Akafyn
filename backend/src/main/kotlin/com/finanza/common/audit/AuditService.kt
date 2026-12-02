package com.finanza.common.audit

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

/**
 * Servicio centralizado de auditoría de operaciones financieras y de seguridad.
 * Nunca serializa contraseñas, tokens ni secretos en `audit_logs`.
 */
@Service
class AuditService(
    private val auditLogRepository: AuditLogRepository,
    private val objectMapper: ObjectMapper
) {

    @Transactional(propagation = Propagation.MANDATORY)
    fun record(
        userId: Long?,
        entityName: String,
        entityId: Long,
        action: String,
        oldValues: Any? = null,
        newValues: Any? = null,
        ipAddress: String? = null,
        userAgent: String? = null
    ) {
        val entity = AuditLogEntity(
            userId = userId,
            entityName = entityName,
            entityId = entityId,
            action = action,
            oldValues = oldValues?.let { objectMapper.writeValueAsString(it) },
            newValues = newValues?.let { objectMapper.writeValueAsString(it) },
            ipAddress = ipAddress?.take(45),
            userAgent = userAgent?.take(255)
        )
        auditLogRepository.save(entity)
    }
}
