package com.finanza.security

import com.finanza.common.exception.InvalidTokenException
import com.finanza.config.FinanzaProperties
import io.jsonwebtoken.Claims
import io.jsonwebtoken.JwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.stereotype.Service
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.util.Date
import java.util.UUID
import javax.crypto.SecretKey

data class ParsedAccessToken(
    val userId: Long,
    val email: String,
    val deviceId: Long?,
    val tokenId: String,
    val expiresAt: Instant
)

/**
 * Emisión y verificación criptográfica de Access Tokens JWT usando JJWT 0.12.x (HMAC-SHA256).
 */
@Service
class JwtService(
    private val properties: FinanzaProperties
) {

    private val signingKey: SecretKey by lazy {
        val raw = properties.security.jwt.secret
        require(raw.toByteArray(StandardCharsets.UTF_8).size >= 32) {
            "JWT secret must be at least 32 bytes (256 bits) for HMAC-SHA256"
        }
        Keys.hmacShaKeyFor(raw.toByteArray(StandardCharsets.UTF_8))
    }

    fun generateAccessToken(userId: Long, email: String, deviceId: Long?): String {
        val now = Instant.now()
        val expiresAt = now.plusSeconds(properties.security.jwt.accessExpirationSeconds)

        val builder = Jwts.builder()
            .id(UUID.randomUUID().toString())
            .issuer(properties.security.jwt.issuer)
            .subject(userId.toString())
            .claim("email", email)
            .claim("type", "access")
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiresAt))

        if (deviceId != null) {
            builder.claim("deviceId", deviceId)
        }

        return builder.signWith(signingKey, Jwts.SIG.HS256).compact()
    }

    fun parseAccessToken(token: String): ParsedAccessToken {
        try {
            val claims: Claims = Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(properties.security.jwt.issuer)
                .build()
                .parseSignedClaims(token)
                .payload

            val tokenType = claims["type"] as? String
            if (tokenType != "access") {
                throw InvalidTokenException("Tipo de token inválido")
            }

            val userId = claims.subject?.toLongOrNull()
                ?: throw InvalidTokenException("Sujeto de token inválido")
            val email = claims["email"] as? String
                ?: throw InvalidTokenException("Token sin correo asociado")
            val deviceId = (claims["deviceId"] as? Number)?.toLong()
            val tokenId = claims.id ?: ""
            val exp = claims.expiration?.toInstant()
                ?: throw InvalidTokenException("Token sin fecha de expiración")

            return ParsedAccessToken(
                userId = userId,
                email = email,
                deviceId = deviceId,
                tokenId = tokenId,
                expiresAt = exp
            )
        } catch (ex: InvalidTokenException) {
            throw ex
        } catch (_: JwtException) {
            throw InvalidTokenException("Access token inválido o expirado")
        } catch (_: IllegalArgumentException) {
            throw InvalidTokenException("Access token malformado")
        }
    }

    fun accessExpirationSeconds(): Long = properties.security.jwt.accessExpirationSeconds
}
