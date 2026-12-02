package com.finanza.security

import com.finanza.user.entity.UserEntity
import com.finanza.user.entity.UserStatus
import com.finanza.user.repository.UserRepository
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class CustomUserDetailsService(
    private val userRepository: UserRepository
) : UserDetailsService {

    override fun loadUserByUsername(username: String): UserDetails {
        val user = userRepository.findByEmailIgnoreCase(username.trim())
            ?: throw UsernameNotFoundException("Usuario no encontrado")
        return toPrincipal(user, null)
    }

    fun loadById(userId: Long, deviceId: Long? = null): AuthenticatedUser? {
        val user = userRepository.findById(userId).orElse(null) ?: return null
        return toPrincipal(user, deviceId)
    }

    fun toPrincipal(user: UserEntity, deviceId: Long?): AuthenticatedUser {
        val now = Instant.now()
        val isLocked = user.status == UserStatus.LOCKED ||
            (user.lockedUntil != null && user.lockedUntil!!.isAfter(now))
        return AuthenticatedUser(
            userId = requireNotNull(user.id),
            email = user.email,
            fullName = user.fullName,
            defaultCurrency = user.defaultCurrency,
            timezone = user.timezone,
            deviceId = deviceId,
            passwordHash = user.passwordHash,
            active = user.status != UserStatus.DISABLED,
            accountNonLocked = !isLocked
        )
    }
}
