package com.finanza.notification.repository

import com.finanza.notification.entity.NotificationEntity
import com.finanza.notification.entity.NotificationPreferenceEntity
import com.finanza.notification.entity.NotificationType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface NotificationPreferenceRepository : JpaRepository<NotificationPreferenceEntity, Long> {
    fun findByUserId(userId: Long): NotificationPreferenceEntity?
}

interface NotificationRepository : JpaRepository<NotificationEntity, Long> {
    fun findByUserIdOrderByCreatedAtDesc(userId: Long, pageable: Pageable): Page<NotificationEntity>
    fun findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId: Long, pageable: Pageable): Page<NotificationEntity>
    fun countByUserIdAndIsReadFalse(userId: Long): Long
    fun findByIdAndUserId(id: Long, userId: Long): NotificationEntity?
    fun existsByUserIdAndNotificationTypeAndReferenceEntityAndReferenceIdAndCreatedAtGreaterThanEqual(
        userId: Long,
        notificationType: NotificationType,
        referenceEntity: String?,
        referenceId: Long?,
        createdAt: Instant
    ): Boolean

    @Modifying
    @Query("UPDATE NotificationEntity n SET n.isRead = true, n.readAt = :now WHERE n.userId = :userId AND n.isRead = false")
    fun markAllAsRead(userId: Long, now: Instant): Int

    @Modifying
    @Query("DELETE FROM NotificationEntity n WHERE n.isRead = true AND n.createdAt < :cutoff")
    fun deleteReadBefore(cutoff: Instant): Int
}
