package com.finanza.auth.repository

import com.finanza.auth.entity.PasswordResetCodeEntity
import com.finanza.auth.entity.RefreshTokenEntity
import com.finanza.auth.entity.UserDeviceEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface UserDeviceRepository : JpaRepository<UserDeviceEntity, Long> {
    fun findByUserIdAndDeviceIdentifier(userId: Long, deviceIdentifier: String): UserDeviceEntity?
    fun findByUserIdAndRevokedAtIsNullOrderByLastSeenAtDesc(userId: Long): List<UserDeviceEntity>
    fun findByIdAndUserId(id: Long, userId: Long): UserDeviceEntity?
}

interface RefreshTokenRepository : JpaRepository<RefreshTokenEntity, Long> {
    fun findByTokenHash(tokenHash: String): RefreshTokenEntity?

    @Modifying
    @Query(
        "UPDATE RefreshTokenEntity r SET r.revokedAt = :now, r.revocationReason = :reason " +
            "WHERE r.familyId = :familyId AND r.revokedAt IS NULL"
    )
    fun revokeFamily(familyId: String, now: Instant, reason: String): Int

    @Modifying
    @Query(
        "UPDATE RefreshTokenEntity r SET r.revokedAt = :now, r.revocationReason = :reason " +
            "WHERE r.userId = :userId AND r.revokedAt IS NULL"
    )
    fun revokeAllForUser(userId: Long, now: Instant, reason: String): Int

    @Modifying
    @Query(
        "UPDATE RefreshTokenEntity r SET r.revokedAt = :now, r.revocationReason = :reason " +
            "WHERE r.userId = :userId AND r.deviceId = :deviceId AND r.revokedAt IS NULL"
    )
    fun revokeAllForDevice(userId: Long, deviceId: Long, now: Instant, reason: String): Int

    @Modifying
    @Query(
        "DELETE FROM RefreshTokenEntity r " +
            "WHERE r.expiresAt < :cutoff OR (r.revokedAt IS NOT NULL AND r.revokedAt < :cutoff)"
    )
    fun deleteExpiredOrRevokedBefore(cutoff: Instant): Int
}

interface PasswordResetCodeRepository : JpaRepository<PasswordResetCodeEntity, Long> {
    fun findTopByUserIdAndUsedAtIsNullAndRevokedAtIsNullOrderByCreatedAtDesc(userId: Long): PasswordResetCodeEntity?

    @Modifying
    @Query(
        "UPDATE PasswordResetCodeEntity p SET p.revokedAt = :now " +
            "WHERE p.userId = :userId AND p.usedAt IS NULL AND p.revokedAt IS NULL"
    )
    fun revokeActiveCodesForUser(userId: Long, now: Instant): Int

    @Modifying
    @Query(
        "DELETE FROM PasswordResetCodeEntity p " +
            "WHERE p.expiresAt < :cutoff OR (p.usedAt IS NOT NULL AND p.usedAt < :cutoff) " +
            "OR (p.revokedAt IS NOT NULL AND p.revokedAt < :cutoff)"
    )
    fun deleteExpiredOrFinishedBefore(cutoff: Instant): Int
}
