package com.finanza.common.maintenance

import com.finanza.auth.repository.PasswordResetCodeRepository
import com.finanza.auth.repository.RefreshTokenRepository
import com.finanza.common.idempotency.IdempotencyRepository
import com.finanza.notification.repository.NotificationRepository
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant

data class HousekeepingSummary(
    val deletedIdempotencyKeys: Int,
    val deletedRefreshTokens: Int,
    val deletedPasswordResetCodes: Int,
    val deletedReadNotifications: Int
) {
    val totalDeleted: Int
        get() = deletedIdempotencyKeys + deletedRefreshTokens + deletedPasswordResetCodes + deletedReadNotifications
}

/**
 * Servicio de mantenimiento preventivo (housekeeping) que depura registros expirados o históricos
 * no críticos para mantener livianas las tablas en TiDB Cloud Serverless / MySQL.
 */
@Service
class DatabaseHousekeepingService(
    private val idempotencyRepository: IdempotencyRepository,
    private val refreshTokenRepository: RefreshTokenRepository,
    private val passwordResetCodeRepository: PasswordResetCodeRepository,
    private val notificationRepository: NotificationRepository
) {

    private val log = LoggerFactory.getLogger(DatabaseHousekeepingService::class.java)

    companion object {
        private val REFRESH_TOKEN_RETENTION: Duration = Duration.ofDays(30)
        private val RESET_CODE_RETENTION: Duration = Duration.ofDays(7)
        private val READ_NOTIFICATION_RETENTION: Duration = Duration.ofDays(90)
    }

    @Transactional
    fun runCleanup(now: Instant = Instant.now()): HousekeepingSummary {
        val expiredIdempotency = idempotencyRepository.deleteExpired(now)
        val oldRefreshTokens = refreshTokenRepository.deleteExpiredOrRevokedBefore(now.minus(REFRESH_TOKEN_RETENTION))
        val oldResetCodes = passwordResetCodeRepository.deleteExpiredOrFinishedBefore(now.minus(RESET_CODE_RETENTION))
        val oldReadNotifications = notificationRepository.deleteReadBefore(now.minus(READ_NOTIFICATION_RETENTION))

        val summary = HousekeepingSummary(
            deletedIdempotencyKeys = expiredIdempotency,
            deletedRefreshTokens = oldRefreshTokens,
            deletedPasswordResetCodes = oldResetCodes,
            deletedReadNotifications = oldReadNotifications
        )
        if (summary.totalDeleted > 0) {
            log.info(
                "Housekeeping diario completado: idempotency={}, refreshTokens={}, resetCodes={}, readNotifications={}",
                summary.deletedIdempotencyKeys,
                summary.deletedRefreshTokens,
                summary.deletedPasswordResetCodes,
                summary.deletedReadNotifications
            )
        }
        return summary
    }
}

@Component
class DatabaseHousekeepingScheduler(
    private val housekeepingService: DatabaseHousekeepingService
) {

    private val log = LoggerFactory.getLogger(DatabaseHousekeepingScheduler::class.java)

    @Scheduled(cron = "0 15 3 * * *", zone = "America/Lima")
    fun runDailyHousekeeping() {
        runCatching {
            housekeepingService.runCleanup()
        }.onFailure { ex ->
            log.warn("Error durante la limpieza diaria de base de datos: {}", ex.message)
        }
    }
}
