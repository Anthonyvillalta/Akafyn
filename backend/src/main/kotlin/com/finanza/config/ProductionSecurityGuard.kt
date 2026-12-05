package com.finanza.config

import jakarta.annotation.PostConstruct
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets

/**
 * Guardia de arranque para producción (`prod`): impide levantar la API si `JWT_SECRET` es débil
 * o mantiene el secreto de ejemplo de desarrollo.
 */
@Component
@Profile("prod")
class ProductionSecurityGuard(
    private val properties: FinanzaProperties
) {

    private val log = LoggerFactory.getLogger(ProductionSecurityGuard::class.java)

    @PostConstruct
    fun validateProductionSecrets() {
        validateJwtSecret(properties.security.jwt.secret)
        log.info("Validación de seguridad de producción superada (JWT_SECRET robusto confirmado)")
    }

    internal fun validateJwtSecret(secret: String) {
        val trimmed = secret.trim()
        val byteLen = trimmed.toByteArray(StandardCharsets.UTF_8).size
        if (trimmed.isBlank() || byteLen < 32) {
            throw IllegalStateException(
                "Configuración insegura en producción: JWT_SECRET debe tener al menos 32 bytes."
            )
        }
        if (trimmed.contains("ChangeInProduction", ignoreCase = true) ||
            trimmed.contains("FinanzaDevSecretKey", ignoreCase = true)
        ) {
            throw IllegalStateException(
                "Configuración insegura en producción: JWT_SECRET no puede usar el valor de desarrollo."
            )
        }
    }
}
