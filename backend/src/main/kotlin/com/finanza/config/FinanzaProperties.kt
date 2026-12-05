package com.finanza.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Propiedades tipadas de configuración del ecosistema FINANZA (`finanza.*`).
 */
@ConfigurationProperties(prefix = "finanza")
data class FinanzaProperties(
    val security: SecurityProps = SecurityProps(),
    val mail: MailProps = MailProps(),
    val storage: StorageProps = StorageProps(),
    val defaults: DefaultsProps = DefaultsProps()
) {
    data class SecurityProps(
        val jwt: JwtProps = JwtProps(),
        val cors: CorsProps = CorsProps(),
        val rateLimit: RateLimitProps = RateLimitProps()
    )

    data class JwtProps(
        val secret: String = "",
        val issuer: String = "finanza-api",
        val accessExpirationSeconds: Long = 900,
        val refreshExpirationSeconds: Long = 2_592_000
    )

    data class CorsProps(
        val allowedOrigins: List<String> = listOf("http://localhost:8080", "http://10.0.2.2:8080")
    )

    data class RateLimitProps(
        val authRequestsPerMinute: Long = 20,
        val passwordResetRequestsPerMinute: Long = 5,
        val exportRequestsPerMinute: Long = 12
    )

    data class MailProps(
        val enabled: Boolean = false,
        val from: String = "FINANZA <noreply@finanza.pe>"
    )

    data class StorageProps(
        val receiptsDir: String = "./storage/receipts"
    )

    data class DefaultsProps(
        val currency: String = "PEN",
        val timezone: String = "America/Lima"
    )
}
